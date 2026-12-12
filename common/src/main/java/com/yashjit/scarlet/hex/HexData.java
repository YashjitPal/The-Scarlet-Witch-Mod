package com.yashjit.scarlet.hex;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.yashjit.scarlet.Scarlet;
import com.yashjit.scarlet.hex.town.HexTown;
import com.yashjit.scarlet.hex.town.HomeRemnant;
import com.yashjit.scarlet.hex.town.TownMemory;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.LongStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The Hexes standing in one dimension, saved with it, whatever their towns still have to put back in chunks that
 * weren't loaded when they fell, and the towns fallen Hexes left behind, for their casters' next Hexes to raise again.
 * Also the homes fallen Hexes have left standing for now, glitching before they go.
 */
public final class HexData extends SavedData implements HexTown.Leftovers {

    private static final Codec<HexData> CURRENT = RecordCodecBuilder.create(i -> i.group(
            Hex.CODEC.listOf().fieldOf("hexes").forGetter(data -> List.copyOf(data.hexes.values())),
            HexTown.BLOCKS_CODEC.optionalFieldOf("pending", new Long2ObjectOpenHashMap<>()).forGetter(HexData::pendingToSave),
            HexTown.Kept.CODEC.listOf().optionalFieldOf("pending_kept", List.of()).forGetter(HexData::pendingKeptToSave),
            TownMemory.CODEC.listOf().optionalFieldOf("towns", List.of()).forGetter(data -> List.copyOf(data.towns)),
            HexPaint.BLOCKS_CODEC.optionalFieldOf("pending_paint", new Long2ObjectOpenHashMap<>()).forGetter(data -> data.pendingPaint),
            Codec.LONG_STREAM.xmap(LongStream::toArray, LongStream::of).optionalFieldOf("decor", new long[0])
                    .forGetter(data -> data.decor.toLongArray()),
            Conjured.CODEC.listOf().optionalFieldOf("conjured", List.of()).forGetter(HexData::conjuredToSave),
            HexMending.Gap.CODEC.listOf().optionalFieldOf("mends", List.of())
                    .forGetter(data -> data.deferredMends.values().stream().flatMap(List::stream).toList())
    ).apply(i, HexData::new));

    // saves from before towns held only the list of Hexes
    private static final Codec<HexData> CODEC = Codec.withAlternative(CURRENT,
            Hex.CODEC.listOf().xmap(hexes -> new HexData(hexes, new Long2ObjectOpenHashMap<>(), List.of(), List.of(), new Long2ObjectOpenHashMap<>(),
                            new long[0], List.of(), List.of()),
                    data -> List.copyOf(data.hexes.values())));

    /** A decoration someone put down that their Hex made, which goes when they are outside it. */
    record Conjured(long pos, UUID caster) {
        static final Codec<Conjured> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.LONG.fieldOf("pos").forGetter(Conjured::pos),
                UUIDUtil.CODEC.fieldOf("caster").forGetter(Conjured::caster)
        ).apply(i, Conjured::new));
    }

    /** Most towns remembered for each caster and build; past that, the oldest are forgotten. */
    private static final int MAX_TOWNS = 32;

    // saved data must name a data fixer type; command storage's has no fixes, so ours passes through untouched
    public static final SavedDataType<HexData> TYPE = new SavedDataType<>(Scarlet.id("hexes"), HexData::new, CODEC,
            DataFixTypes.SAVED_DATA_COMMAND_STORAGE);

    private static final AtomicLong INSTANCES = new AtomicLong();

    private final Map<UUID, Hex> hexes = new LinkedHashMap<>();
    final HexEjection ejections = new HexEjection();
    final Long2ObjectOpenHashMap<List<HexMending.Gap>> deferredMends = new Long2ObjectOpenHashMap<>();
    /** Town blocks waiting for their chunk to load to be put back. */
    private final Long2ObjectOpenHashMap<HexTown.Built> pending;
    /** Where among {@link #pending} each chunk's blocks are, for them to go back as soon as it is loaded. */
    private final Long2ObjectOpenHashMap<LongOpenHashSet> pendingByChunk = new Long2ObjectOpenHashMap<>();
    private final Long2LongOpenHashMap fetchingLeftovers = new Long2LongOpenHashMap();
    /** Paintings, armor stands and the like a town took up, waiting for their chunk to load to be set back down. */
    private final List<HexTown.Kept> pendingKept;
    /** The towns fallen Hexes left behind, oldest first. */
    private final List<TownMemory> towns;
    /** Painted blocks waiting for their chunk to load to change back. */
    private final Long2ObjectOpenHashMap<HexPaint.Painted> pendingPaint;
    /** Era decorations people have put down inside Hexes here, which follow their Hex's era: see {@link HexDecor}. */
    private final LongOpenHashSet decor;
    /** Decorations people have put down that a Hex made, by where they stand, and whose Hex: see {@link com.yashjit.scarlet.decor.HexMade}. */
    private final Long2ObjectOpenHashMap<UUID> conjured;
    /** The homes fallen Hexes have left standing for a while, saved only as what is waiting to be put back. */
    private final List<HomeRemnant> remnants = new ArrayList<>();
    private final long instance = INSTANCES.incrementAndGet();
    private int version;

    private HexData() {
        this.pending = new Long2ObjectOpenHashMap<>();
        this.pendingKept = new ArrayList<>();
        this.towns = new ArrayList<>();
        this.pendingPaint = new Long2ObjectOpenHashMap<>();
        this.decor = new LongOpenHashSet();
        this.conjured = new Long2ObjectOpenHashMap<>();
    }

    private HexData(List<Hex> loaded, Long2ObjectOpenHashMap<HexTown.Built> pending, List<HexTown.Kept> pendingKept, List<TownMemory> towns,
                    Long2ObjectOpenHashMap<HexPaint.Painted> pendingPaint, long[] decor, List<Conjured> conjured, List<HexMending.Gap> mends) {
        mends.forEach(this::deferMend);
        for (Hex hex : loaded) {
            hexes.put(hex.caster, hex);
        }
        this.pending = new Long2ObjectOpenHashMap<>(pending);
        for (long key : this.pending.keySet()) {
            indexPending(key);
        }
        this.pendingKept = new ArrayList<>(pendingKept);
        this.towns = new ArrayList<>(towns);
        this.pendingPaint = new Long2ObjectOpenHashMap<>(pendingPaint);
        this.decor = new LongOpenHashSet(decor);
        this.conjured = new Long2ObjectOpenHashMap<>();
        for (Conjured entry : conjured) {
            this.conjured.put(entry.pos(), entry.caster());
        }
    }

    private List<Conjured> conjuredToSave() {
        List<Conjured> all = new ArrayList<>(conjured.size());
        for (var entry : conjured.long2ObjectEntrySet()) {
            all.add(new Conjured(entry.getLongKey(), entry.getValue()));
        }
        return all;
    }

    void deferMend(HexMending.Gap gap) {
        deferredMends.computeIfAbsent(chunkOf(gap.pos().asLong()), key -> new ArrayList<>()).add(gap);
    }

    /** The decorations people have put down that a Hex made, by where they stand, and whose Hex made each. */
    public Long2ObjectOpenHashMap<UUID> conjured() {
        return conjured;
    }

    public static HexData of(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(TYPE);
    }

    public @Nullable Hex byCaster(UUID caster) {
        return hexes.get(caster);
    }

    public Collection<Hex> all() {
        return hexes.values();
    }

    /**
     * Whether a Hex's town put down the block at a position, so breaking it gives nothing and pistons can't move it.
     */
    public boolean isBuilt(BlockPos pos) {
        long key = pos.asLong();
        if (pending.containsKey(key)) {
            return true;
        }
        for (Hex hex : hexes.values()) {
            if (hex.town != null && hex.town.isBuilt(key)) {
                return true;
            }
        }
        for (HomeRemnant remnant : remnants) {
            if (remnant.isBuilt(key)) {
                return true;
            }
        }
        return false;
    }

    List<HomeRemnant> remnants() {
        return remnants;
    }

    void addRemnant(HomeRemnant remnant) {
        remnants.add(remnant);
        changed();
    }

    void removeRemnant(HomeRemnant remnant) {
        remnants.remove(remnant);
        changed();
    }

    /**
     * What is waiting to be put back, as saved: with whatever is left of the homes fallen Hexes left standing, to go back
     * as soon as the world is loaded again.
     */
    private Long2ObjectOpenHashMap<HexTown.Built> pendingToSave() {
        if (remnants.isEmpty()) {
            return pending;
        }
        Long2ObjectOpenHashMap<HexTown.Built> all = new Long2ObjectOpenHashMap<>(pending);
        for (HomeRemnant remnant : remnants) {
            remnant.saveBlocksInto(all);
        }
        return all;
    }

    private List<HexTown.Kept> pendingKeptToSave() {
        List<HexTown.Kept> all = new ArrayList<>(pendingKept);
        for (HomeRemnant remnant : remnants) {
            remnant.saveKeptInto(all);
        }
        return all;
    }

    Long2ObjectOpenHashMap<HexTown.Built> pending() {
        return pending;
    }

    @Override
    public void leave(long key, HexTown.Built entry) {
        if (pending.put(key, entry) == null) {
            indexPending(key);
        }
        setDirty();
    }

    /** Done with a block that was waiting to be put back. */
    void putBack(long key) {
        if (pending.remove(key) != null) {
            long chunk = chunkOf(key);
            LongOpenHashSet keys = pendingByChunk.get(chunk);
            if (keys != null && keys.remove(key) && keys.isEmpty()) {
                pendingByChunk.remove(chunk);
            }
            setDirty();
        }
    }

    @Override
    public void putBackWithin(ServerLevel level, int minX, int minZ, int maxX, int maxZ) {
        if (pending.isEmpty()) {
            return;
        }
        for (int cx = minX >> 4; cx <= maxX >> 4; cx++) {
            for (int cz = minZ >> 4; cz <= maxZ >> 4; cz++) {
                for (long key : pendingIn(chunk(cx, cz))) {
                    int x = BlockPos.getX(key);
                    int z = BlockPos.getZ(key);
                    HexTown.Built entry = pending.get(key);
                    if (entry != null && x >= minX && x <= maxX && z >= minZ && z <= maxZ && HexTown.putBackLeftover(level, key, entry, pending::containsKey)) {
                        putBack(key);
                    }
                }
            }
        }
    }

    /** The chunks town blocks are waiting to go back in, packed as {@link #chunk} does. */
    long[] pendingChunks() {
        return pendingByChunk.keySet().toLongArray();
    }

    boolean hasPendingIn(long chunk) {
        return pendingByChunk.containsKey(chunk);
    }

    /**
     * Chunks what towns and Hexes gone left waits to go back in that have been asked to be loaded, for it to go back
     * without anyone having to go there, and when. Not saved: what is still waiting is asked for again.
     */
    Long2LongOpenHashMap fetchingLeftovers() {
        return fetchingLeftovers;
    }

    /** How many blocks of towns gone wait to be put back, and in how many chunks: for seeing how well that keeps up. */
    public int leftoverCount() {
        return pending.size();
    }

    public int leftoverChunks() {
        return pendingByChunk.size();
    }

    /** How many painted blocks of Hexes gone, and things towns gone took up, wait to go back. */
    public int leftoverPaintCount() {
        return pendingPaint.size();
    }

    public int leftoverKeptCount() {
        return pendingKept.size();
    }

    /** About the middle of where blocks of towns gone wait to be put back, in block columns, or null if none do. */
    public @Nullable BlockPos leftoverMiddle() {
        if (pendingByChunk.isEmpty()) {
            return null;
        }
        long x = 0;
        long z = 0;
        for (long chunk : pendingByChunk.keySet()) {
            x += (chunk >> 32) * 16 + 8;
            z += (int) chunk * 16L + 8;
        }
        return new BlockPos((int) (x / pendingByChunk.size()), 0, (int) (z / pendingByChunk.size()));
    }

    /** The town blocks waiting to go back in a chunk. */
    long[] pendingIn(long chunk) {
        LongOpenHashSet keys = pendingByChunk.get(chunk);
        return keys == null ? new long[0] : keys.toLongArray();
    }

    void restoreChunk(ServerLevel level, long chunk, long until) {
        LongOpenHashSet positions = pendingByChunk.get(chunk);
        if (positions == null) return;
        var iterator = positions.iterator();
        while (iterator.hasNext() && System.nanoTime() < until) {
            long pos = iterator.nextLong();
            if (HexTown.putBackLeftover(level, pos, pending.get(pos), pending::containsKey)) {
                iterator.remove();
                pending.remove(pos);
                setDirty();
            }
        }
        if (positions.isEmpty()) pendingByChunk.remove(chunk);
    }

    static long chunk(int chunkX, int chunkZ) {
        return (long) chunkX << 32 | chunkZ & 0xFFFFFFFFL;
    }

    private static long chunkOf(long key) {
        return chunk(BlockPos.getX(key) >> 4, BlockPos.getZ(key) >> 4);
    }

    private void indexPending(long key) {
        long chunk = chunkOf(key);
        LongOpenHashSet keys = pendingByChunk.get(chunk);
        if (keys == null) {
            keys = new LongOpenHashSet();
            pendingByChunk.put(chunk, keys);
        }
        keys.add(key);
    }

    List<HexTown.Kept> pendingKept() {
        return pendingKept;
    }

    Long2ObjectOpenHashMap<HexPaint.Painted> pendingPaint() {
        return pendingPaint;
    }

    LongOpenHashSet decor() {
        return decor;
    }

    /**
     * The towns a caster's fallen Hexes of a build left behind here, oldest first.
     */
    List<TownMemory> towns(UUID caster, HexBuild mode) {
        List<TownMemory> found = new ArrayList<>();
        for (TownMemory town : towns) {
            if (town.caster().equals(caster) && town.mode() == mode) {
                found.add(town);
            }
        }
        return found;
    }

    /**
     * The seeds of the last few towns a caster's fallen Hexes left, whatever they built, newest first.
     */
    List<Long> recentSeeds(UUID caster, int most) {
        List<Long> found = new ArrayList<>();
        for (int k = towns.size() - 1; k >= 0 && found.size() < most; k--) {
            if (towns.get(k).caster().equals(caster)) {
                found.add(towns.get(k).seed());
            }
        }
        return found;
    }

    /**
     * Those of them a Hex of the given size around a point could come over, oldest first.
     */
    List<TownMemory> towns(UUID caster, HexBuild mode, Vec3 center, float radius) {
        List<TownMemory> found = towns(caster, mode);
        found.removeIf(town -> {
            double reach = (town.reach() + radius) * HexShape.CORNER;
            double dx = town.center().x - center.x;
            double dz = town.center().z - center.z;
            return dx * dx + dz * dz >= reach * reach;
        });
        return found;
    }

    /**
     * Remembers the town a Hex left behind, for its home to come back where it stood and the town with it. The same town
     * again is remembered once, for all the ground it has stood on; a new one is remembered even on ground an older
     * one stood on, as its home is what comes back there.
     */
    void remember(TownMemory town) {
        List<TownMemory> theirs = towns(town.caster(), town.mode());
        TownMemory kept = town;
        for (TownMemory old : theirs) {
            if (old.grid().equals(town.grid())) {
                // the same town again: its home where it stands now, over the most ground it has stood on
                if (old.holds(town)) {
                    kept = new TownMemory(town.caster(), town.mode(), town.origin(), town.forward(), town.seed(), town.home(), old.center(),
                            old.reach(), town.homeLot());
                }
                towns.remove(old);
                theirs.remove(old);
                break;
            }
        }
        towns.add(kept);
        int over = theirs.size() + 1 - MAX_TOWNS;
        for (int k = 0; k < over; k++) {
            towns.remove(theirs.get(k));
        }
        setDirty();
    }

    /**
     * Forgets every town a caster's Hexes left behind here, so the next one they cast raises a new town wherever it is.
     *
     * @return how many were forgotten
     */
    public int forget(UUID caster) {
        int before = towns.size();
        towns.removeIf(town -> town.caster().equals(caster));
        if (towns.size() != before) {
            setDirty();
        }
        return before - towns.size();
    }

    void add(Hex hex) {
        hexes.put(hex.caster, hex);
        changed();
    }

    void remove(Hex hex) {
        hexes.remove(hex.caster);
        changed();
    }

    /**
     * Marks the Hexes as needing to be saved and sent to the players here again.
     */
    void changed() {
        version++;
        setDirty();
    }

    /**
     * Counts every change, so players can tell when what they were last sent is out of date.
     */
    int version() {
        return version;
    }

    /**
     * Tells this dimension's Hexes apart from those of a world loaded earlier, whose versions count from the same
     * start.
     */
    long instance() {
        return instance;
    }

    List<HexSnapshot> snapshots() {
        List<HexSnapshot> snapshots = new ArrayList<>(hexes.size());
        for (Hex hex : hexes.values()) {
            snapshots.add(hex.snapshot());
        }
        return snapshots;
    }

    List<RemnantSnapshot> remnantSnapshots() {
        List<RemnantSnapshot> snapshots = new ArrayList<>(remnants.size());
        for (HomeRemnant remnant : remnants) {
            snapshots.add(remnant.snapshot());
        }
        return snapshots;
    }
}
