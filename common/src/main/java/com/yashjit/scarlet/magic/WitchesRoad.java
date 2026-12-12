package com.yashjit.scarlet.magic;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.yashjit.scarlet.Scarlet;
import com.yashjit.scarlet.platform.Services;
import java.util.Optional;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.PositionMoveRotation;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The staircase, forest and trials share one persistent Road dimension. */
public final class WitchesRoad extends SavedData {
    private static final Set<ServerPlayer> coastSent = java.util.Collections.newSetFromMap(new com.google.common.collect.MapMaker().weakKeys().makeMap());
    private static final Codec<WitchesRoad> CODEC = RecordCodecBuilder.create(i -> i.group(
            BlockPos.CODEC.optionalFieldOf("heart").forGetter((WitchesRoad r) -> r.heart),
            Codec.BOOL.optionalFieldOf("masonry_stairs", false).forGetter((WitchesRoad r) -> r.masonryStairs),
            Codec.INT.optionalFieldOf("woodland_end", 0).forGetter((WitchesRoad r) -> r.woodlandEnd),
            Codec.LONG.optionalFieldOf("run", 0L).forGetter(r->r.run)
    ).apply(i, WitchesRoad::new));
    private static final SavedDataType<WitchesRoad> TYPE = new SavedDataType<>(Scarlet.id("road_pocket"),
            () -> new WitchesRoad(Optional.empty(), false, 0,0), CODEC, DataFixTypes.SAVED_DATA_COMMAND_STORAGE);
    private Optional<BlockPos> heart;
    private boolean masonryStairs;

    private int woodlandEnd;

    private static final String VISIT="scarlet.road_visit.";
    private long run;
    private long lastShellTick=-100;
    private WitchesRoad(Optional<BlockPos> heart, boolean masonryStairs, int woodlandEnd,long run) {
        this.run=run;
        this.heart = heart;
        this.masonryStairs = masonryStairs;
        this.woodlandEnd = woodlandEnd;
    }

    public static boolean contains(ServerPlayer player) {
        if (player.level().dimension()==WiccanMagic.ROAD) return true;
        // Visitors already in a pre-dimension save can still use their original exit.
        if (Services.PLAYER_DATA.dreamwalk(player).roadOrigin().isEmpty()) return false;
        var road = player.level().getDataStorage().computeIfAbsent(TYPE);
        int radius = road.woodlandEnd > 30 ? RoadForest.RADIUS+1 : 9;
        return road.heart.map(center -> AABB.encapsulatingFullBlocks(center.offset(-radius, -1, -9), center.offset(radius, 23, Math.max(30,road.woodlandEnd)+1))
                        .contains(player.position()) || AABB.encapsulatingFullBlocks(center.offset(-TrialCoast.WIDTH,-2,road.woodlandEnd+TrialCoast.START),
                        center.offset(TrialCoast.WIDTH,TrialCoast.HEIGHT,road.woodlandEnd+TrialCoast.DEPTH)).contains(player.position())
                        && WaterTrial.hasCoast(player.level()) || ProtectionTrial.contains(player) || SpiritTrial.contains(player)).orElse(false);
    }

    public static @Nullable BlockPos landing(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(TYPE).heart.map(p -> p.offset(0,18,-2)).orElse(null);
    }

    static @Nullable BlockPos open(ServerLevel level) {
        if (level.dimension()!=WiccanMagic.ROAD) throw new IllegalArgumentException("Road generation requires the Road dimension");
        var road = level.getDataStorage().computeIfAbsent(TYPE);
        if (road.heart.isEmpty() && !road.create(level)) return null;
        if (!road.masonryStairs) road.upgradeStairs(level);
        if (road.woodlandEnd == 0) road.upgradeWoodland(level);
        // Leave standing headroom over both courses as the upper flight turns east.
        var top = road.heart.orElseThrow().offset(1, 18, -2);
        RoadHatch.ensureLandingFrame(level,top);
        return top;
    }

    static boolean enter(ServerPlayer player, BlockPos origin, Vec3 offset, float yaw) {
        var source=player.level();
        var level=source.getServer().getLevel(WiccanMagic.ROAD);
        if (level==null || level==source) return false;
        var top = open(level);
        if (top == null) return false;
        level.getChunkAt(top);
        var arrival = Vec3.atBottomCenterOf(top).add(offset.x, offset.y + 0.012, offset.z);
        if (!level.getWorldBorder().isWithinBounds(BlockPos.containing(arrival))
                || !level.noCollision(player, player.getBoundingBox().move(arrival.subtract(player.position())))) return false;
        var move = new PositionMoveRotation(arrival,RoadHatch.toStairs(player.getKnownMovement(),yaw),
                player.getYRot()-yaw-90,player.getXRot());
        var followers=com.yashjit.scarlet.entity.WanderingWitch.travelingWith(player,origin);
        var transition = new TeleportTransition(level,arrival,move.deltaMovement(),move.yRot(),move.xRot(),TeleportTransition.DO_NOTHING);
        if (!RoadPortal.transfer(player,level,move,true,()->player.teleport(transition)!=null)) return false;
        player.resetFallDistance();
        for (var witch:followers) witch.moveBeside(level,player.blockPosition(),at->true);
        var memory = Services.PLAYER_DATA.dreamwalk(player);
        Services.PLAYER_DATA.setDreamwalk(player, memory.withRoadOrigin(Optional.of(GlobalPos.of(source.dimension(), origin))));
        for(var tag:Set.copyOf(player.entityTags())) if(tag.startsWith(VISIT)) player.removeTag(tag);
        player.addTag(VISIT+level.getDataStorage().computeIfAbsent(TYPE).run);
        WiccanMagic.tip(player, "road");
        return true;
    }

    static void tick(ServerPlayer player) {
        if(player.level().dimension()==WiccanMagic.ROAD) {
            var current=player.level().getDataStorage().computeIfAbsent(TYPE);
            if(current.run!=0 && !player.entityTags().contains(VISIT+current.run)
                    && Services.PLAYER_DATA.dreamwalk(player).roadOrigin().isPresent()) {
                WiccanMagic.leaveRoad(player);
                return;
            }
        }
        RoadPortal.tick(player);
        if (player.level().dimension() == WiccanMagic.ROAD && RoadPortal.climbOut(player)) return;
        if (player.tickCount % 4 != 0) return;
        if(player.level().dimension()!=WiccanMagic.ROAD) coastSent.remove(player);
        if (Services.PLAYER_DATA.dreamwalk(player).roadOrigin().isEmpty()) {
            if (TrialClothing.of(player)!=TrialClothing.NONE) TrialClothing.clear(player);
            return;
        }
        var road = player.level().getDataStorage().computeIfAbsent(TYPE);
        if (player.level().dimension()==WiccanMagic.ROAD && road.heart.isPresent()) {
            WaterTrial.tick(player, road.heart.get(), road.woodlandEnd);
            if(WaterTrial.hasCoast(player.level()) && coastSent.add(player)) {
                Services.NETWORK.sendToPlayer(player,new com.yashjit.scarlet.network.RoadCoastPayload(road.heart.get().south(road.woodlandEnd)));
            }
            ProtectionTrial.tick(player, road.heart.get(), road.woodlandEnd);
            SpiritTrial.tick(player);
            DivinationTrial.tick(player);
            EarthTrial.tick(player,road.heart.get());
            if(player.level().dimension()!=WiccanMagic.ROAD) return;
            if(player.level().getGameTime()-road.lastShellTick>=20) {
                RoadShell.update(player.level(),road.heart.get(),road.woodlandEnd);
                road.lastShellTick=player.level().getGameTime();
            }
        }
        // Pre-dimension saves used a fixed return tile. The dimension exits at the hatch plane.
        if (player.level().dimension()!=WiccanMagic.ROAD && road.heart.isPresent()) {
            var top = road.heart.get().offset(0,18,-2);
            if (player.blockPosition().equals(top.offset(-1,0,-1)))
                WiccanMagic.leaveRoad(player);
        }
    }

    private boolean create(ServerLevel level) {
        var border = level.getWorldBorder();
        for (int i = 0; i < 24; i++) {
            double reach = 256.0 * Math.ceil(i/4.0);
            double angle = i * Math.PI/2;
            int x = (int)(border.getCenterX() + Math.cos(angle) * reach);
            int z = (int)(border.getCenterZ() + Math.sin(angle) * reach);
            BlockPos center = new BlockPos((x & ~15) + 8, level.getMinY() + 16, (z & ~15) + 8);
            var low = center.offset(-TrialCoast.WIDTH, -2, -9);
            var high = center.offset(Math.max(TrialCoast.WIDTH,RoadForest.RADIUS+3+ProtectionStudio.LENGTH+2), TrialCoast.HEIGHT, RoadForest.END+TrialCoast.DEPTH);
            if (!border.isWithinBounds(low) || !border.isWithinBounds(high) || !level.isInWorldBounds(high)) continue;
            boolean used = false;
            for (int cx = low.getX() >> 4; cx <= high.getX() >> 4 && !used; cx++) {
                for (int cz = low.getZ() >> 4; cz <= high.getZ() >> 4; cz++) {
                    if (level.hasChunk(cx, cz) || level.getChunkSource().chunkMap.read(new ChunkPos(cx, cz)).join().isPresent()) {
                        used = true;
                        break;
                    }
                }
            }
            if (used) continue;
            buildEntrance(level,center);
            RoadForest.generate(RoadForest.RADIUS,RoadForest.END,(p,state) -> level.setBlock(center.offset(p),state,WaterTrialHouse.FLAGS));
            woodlandEnd = RoadForest.END;
            heart = Optional.of(center);
            masonryStairs = true;
            setDirty();
            return true;
        }
        return false;
    }

    static void resetRun(ServerLevel level) {
        var road=level.getDataStorage().computeIfAbsent(TYPE);
        if (road.heart.isEmpty()) return;
        var center=road.heart.get();
        int radius=road.woodlandEnd==30?8:RoadForest.RADIUS;
        buildEntrance(level,center);
        RoadForest.generate(radius,road.woodlandEnd,(p,s)->level.setBlock(center.offset(p),s,WaterTrialHouse.FLAGS));
        RoadShell.lineEntrance(level,center,radius);
        if (WaterTrial.hasCoast(level)) {
            TrialCoast.build(level,center,road.woodlandEnd,Map.of(),true);
            TrialCoast.coverEntrance(level,center.south(road.woodlandEnd),radius);
        }
        WaterTrial.restart(level);
        ProtectionTrial.restart(level);
        SpiritTrial.restart(level);
        DivinationTrial.restart(level);
        EarthTrial.resetRun(level);
        var studio=ProtectionTrial.site(level);
        studio.ifPresent(b->RoadStretch.STUDIO.connect(level,center.offset(3,0,road.woodlandEnd+TrialCoast.PORCH+15),b));
        SpiritTrial.site(level).ifPresent(b->studio.ifPresent(s->RoadStretch.CABIN.connect(level,s.offset(9,0,3),b)));
        road.run++; road.setDirty();
    }

    private static void buildEntrance(ServerLevel level,BlockPos center) {
            int flags = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
            originalLayout(center,(p,state) -> {
                if (p.getZ() < center.getZ()+5) level.setBlock(p,state,flags);
            });
            // The portal plane is level with the first tread. Keep headroom over its entire aperture.
            for (var p : BlockPos.betweenClosed(center.offset(-5,18,-7),center.offset(5,22,2)))
                level.setBlock(p, Blocks.AIR.defaultBlockState(), flags);
            for (var p : BlockPos.betweenClosed(center.offset(-4,17,-6),center.offset(4,17,-4)))
                level.setBlock(p, Blocks.POLISHED_TUFF.defaultBlockState(), flags);
    }

    private void upgradeWoodland(ServerLevel level) {
        var center = heart.orElseThrow();
        var old = new HashMap<BlockPos,BlockState>();
        originalLayout(center,(p,state) -> {
            if (p.getZ() >= center.getZ()+5) old.put(p.subtract(center),state);
        });
        RoadForest.generate(8,30,(offset,state) -> {
            var pos = center.offset(offset);
            if (old.get(offset)==level.getBlockState(pos))
                level.setBlock(pos,state,Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        });
        woodlandEnd = 30;
        setDirty();
    }

    private static void originalLayout(BlockPos center, java.util.function.BiConsumer<BlockPos,BlockState> place) {
        for (var p : BlockPos.betweenClosed(center.offset(-9,-2,-9), center.offset(9,22,31))) {
            if (Math.abs(p.getX()-center.getX()) == 9 || p.getY() == center.getY()-2 || p.getY() == center.getY()+22
                    || p.getZ() == center.getZ()-9 || p.getZ() == center.getZ()+31)
                place.accept(p, Blocks.BEDROCK.defaultBlockState());
        }
        for (int z = -8; z <= 30; z++) {
            int path = (int)Math.round(2.5 * Math.sin((z - 4) * 0.21));
            for (int x = -8; x <= 8; x++) {
                boolean shaft = Math.abs(x) <= 4 && Math.abs(z) <= 4;
                int roof = shaft ? 21 : 10 + Math.abs((x + z) % 3);
                for (int y = -1; y <= roof; y++) {
                    var at = center.offset(x, y, z);
                    Block block;
                    if (y == -1 || Math.abs(x) == 8 || z == -8 || z == 30 || y == roof) block = Blocks.REINFORCED_DEEPSLATE;
                    else if (shaft && y >= 5 && (Math.abs(x) == 4 || Math.abs(z) == 4)) {
                        block = (y % 4 == 0 && x == 0) ? Blocks.SEA_LANTERN : Blocks.DEEPSLATE_BRICKS;
                    } else if (y == 0) {
                        block = Math.abs(x - path) <= 2 ? ((x + z) % 4 == 0 ? Blocks.PACKED_MUD : Blocks.ROOTED_DIRT)
                                : Blocks.MOSS_BLOCK;
                    } else if (y == 1 && !shaft && Math.abs(x - path) > 2 && Math.floorMod(x * 43 + z * 7, 11) == 0)
                        block = Blocks.WARPED_ROOTS;
                    else block = Blocks.AIR;
                    place.accept(at, block.defaultBlockState());
                }
            }
        }
        staircase(false).forEach((offset, state) -> place.accept(center.offset(offset), state));
        // Keep the boundary behind a forest bank, with a dark canopy instead of an exposed ceiling.
        var leaves = Blocks.DARK_OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        for (int z = 5; z < 30; z++) {
            for (int x = -7; x <= 7; x++) {
                int noise = Math.floorMod(31 * x + 73 * z + 17 * x * z, 19);
                int edge = Math.max(Math.abs(x) - 4, z - 26);
                if (edge > 0) {
                    for (int y = 1; y <= edge + (noise % 2); y++)
                        place.accept(center.offset(x,y,z), (y <= edge ? Blocks.MOSSY_COBBLESTONE : Blocks.MOSS_BLOCK).defaultBlockState());
                    if (edge >= 3)
                        for (int y = 3; y <= 9; y++)
                            place.accept(center.offset(x,y,z), (y%4 == 0 && noise<7 ? Blocks.DARK_OAK_WOOD.defaultBlockState() : leaves));
                }
                if (noise > 1) place.accept(center.offset(x,9+noise%2,z), leaves);
                if (Math.abs(x) <= 4 && noise < 4)
                    place.accept(center.offset(x,0,z), (noise==0 ? Blocks.DYED_TERRACOTTA.purple() : Blocks.PODZOL).defaultBlockState());
                if (Math.abs(x) >= 3 && Math.abs(x) < 5 && noise == 8)
                    place.accept(center.offset(x,1,z), Blocks.BLUE_ORCHID.defaultBlockState());
            }
        }
        for (int z = 5; z <= 27; z += 4) {
            for (int side : new int[]{-1, 1}) {
                int x = side * (5 + Math.floorMod(z / 4 + side, 2));
                int trunkZ = z + (side > 0 ? 2 : 0);
                int height = 6 + Math.floorMod(z + side, 3);
                for (int y = 1; y <= height; y++)
                    place.accept(center.offset(x, y, trunkZ), Blocks.DARK_OAK_LOG.defaultBlockState());
                for (int branch = 1; branch <= 3; branch++) {
                    int bx = x - side * branch;
                    place.accept(center.offset(bx, height + branch / 2, trunkZ), Blocks.DARK_OAK_WOOD.defaultBlockState());
                    for (int dz = -2; dz <= 2; dz++)
                        if (trunkZ+dz<30) place.accept(center.offset(bx, height + 1 + branch / 2, trunkZ + dz), leaves);
                }
                if ((z / 4 + side + 1) % 3 != 0)
                    place.accept(center.offset(x-side*2,height,trunkZ+1), Blocks.SOUL_LANTERN.defaultBlockState());
                place.accept(center.offset(x-side,0,trunkZ-1), Blocks.OCHRE_FROGLIGHT.defaultBlockState());
                place.accept(center.offset(x-side,1,trunkZ-1), Blocks.MOSS_CARPET.defaultBlockState());
            }
        }
    }

    private static Map<BlockPos, BlockState> staircase(boolean legacy) {
        var layout = new HashMap<BlockPos, BlockState>();
        int halfHeight = 36;
        for (int step = 0; ; step++) {
            int n = (step + 3) % 24;
            int x = n < 6 ? n - 3 : n < 12 ? 3 : n < 18 ? 15 - n : -3;
            int z = n < 6 ? -3 : n < 12 ? n - 9 : n < 18 ? 3 : 21 - n;
            boolean corner = n % 6 <= 1 || n % 6 == 5;
            if (step > 0 && (legacy || (n % 6 >= 2 && n % 12 != 10))) halfHeight--;
            int y = (halfHeight - 1) / 2;
            if (!legacy && y==0) break; // The forest paving supplies the final level step.
            var full = legacy ? Blocks.DEEPSLATE_TILES : corner ? Blocks.POLISHED_TUFF : Blocks.TUFF_BRICKS;
            var slab = legacy ? Blocks.DEEPSLATE_TILE_SLAB : corner ? Blocks.POLISHED_TUFF_SLAB : Blocks.TUFF_BRICK_SLAB;
            var tread = (halfHeight % 2 == 0) ? full.defaultBlockState() : slab.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
            var outer = new BlockPos(x,y,z);
            var inner = outer.offset(Math.abs(x)==3 ? -Integer.signum(x) : 0, 0, Math.abs(z)==3 ? -Integer.signum(z) : 0);
            layout.put(outer,tread);
            layout.put(inner,tread);
            if (!legacy && y > 1) {
                layout.put(outer.below(), Blocks.DEEPSLATE_BRICKS.defaultBlockState());
                layout.put(inner.below(), Blocks.POLISHED_DEEPSLATE.defaultBlockState());
                if (x == 0 || z == 0) {
                    layout.put(new BlockPos(Integer.signum(x), y-1, Integer.signum(z)), Blocks.CHISELED_TUFF_BRICKS.defaultBlockState());
                    layout.put(new BlockPos(0,y-1,0), Blocks.CHISELED_TUFF.defaultBlockState());
                }
            }
            if (legacy && step == 32) break;
        }
        layout.put(new BlockPos(-1,17,-3), Blocks.SEA_LANTERN.defaultBlockState());
        if (!legacy) {
            layout.put(new BlockPos(-1,17,-2),Blocks.POLISHED_TUFF.defaultBlockState());
            layout.put(new BlockPos(-1,16,-2),Blocks.POLISHED_DEEPSLATE.defaultBlockState());
            layout.put(new BlockPos(-1,16,-3),Blocks.DEEPSLATE_BRICKS.defaultBlockState());
        }
        for (int y=1; y<=18; y++) layout.putIfAbsent(new BlockPos(0,y,0),Blocks.POLISHED_BASALT.defaultBlockState());
        return layout;
    }

    private void upgradeStairs(ServerLevel level) {
        var center = heart.orElseThrow();
        var old = staircase(true);
        var revised = staircase(false);
        var changed = new HashSet<>(old.keySet());
        changed.addAll(revised.keySet());
        var air = Blocks.AIR.defaultBlockState();
        changed.removeIf(pos -> old.getOrDefault(pos,air) == revised.getOrDefault(pos,air));
        // Check the whole footprint before moving a single tread in a player-edited stairwell.
        for (var offset : changed) {
            var current = level.getBlockState(center.offset(offset));
            if (current != old.getOrDefault(offset,air) && current != revised.getOrDefault(offset,air)) {
                Scarlet.LOG.debug("Preserving edited Road stairwell at {} ({})", center.offset(offset), current);
                return;
            }
        }
        for (var offset : changed) {
            level.setBlock(center.offset(offset),revised.getOrDefault(offset,air),Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
        masonryStairs = true;
        setDirty();
    }
}
