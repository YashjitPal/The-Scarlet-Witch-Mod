package com.yashjit.scarlet.client.hex;

import com.mojang.blaze3d.vertex.PoseStack;
import com.yashjit.scarlet.Scarlet;
import com.yashjit.scarlet.client.fx.Glitch;
import com.yashjit.scarlet.client.fx.SlipFx;
import com.yashjit.scarlet.client.render.Glow;
import com.yashjit.scarlet.client.render.GlowPass;
import com.yashjit.scarlet.hex.Era;
import com.yashjit.scarlet.hex.HexSnapshot;
import com.yashjit.scarlet.hex.Hexes;
import com.yashjit.scarlet.network.GesturePayload;
import com.yashjit.scarlet.network.ResidentsPayload;
import it.unimi.dsi.fastutil.ints.Int2DoubleOpenHashMap;
import it.unimi.dsi.fastutil.ints.Int2FloatOpenHashMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.core.ClientAsset;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * Which mobs this client draws as a Hex's townspeople, and how each one looks: dressed for the era of the Hex it
 * lives in, always the same person for the same mob.
 *
 * <p>When one is rewritten, as the wall sweeps over it or it walks in, it glitches red into its new self: it flickers
 * between the two, more and more often the new one, while red bars tear across it and red static crawls over it.
 * Turning back is the same, the other way. While its Hex is unsteady, parted or its caster hurt, residents slip now and
 * then: into another era's clothes, or out of their disguise altogether, for a moment.
 */
public final class ResidentsClient {

    /** Townspeople per era; the last half have slim arms. */
    public static final int PEOPLE = 6;
    private static final float CHANGE_TICKS = 26.0F;
    private static final String[] HIS = {"Herb", "Phil", "Norm", "Harold", "Walter", "Ralph", "Fred", "Ward", "Ozzie", "Rob", "Mel",
            "Stan", "Arthur", "Eddie", "Gus", "Murray", "Ted", "Leonard", "Floyd", "Wally", "Bert", "Howard", "Jerry", "Frank"};
    private static final String[] HERS = {"Dottie", "Agnes", "Sharon", "Harriet", "June", "Ethel", "Lucy", "Betty", "Doris", "Peggy",
            "Margie", "Alice", "Edna", "Rose", "Trixie", "Millie", "Shirley", "Gloria", "Norma", "Hazel", "Laura", "Marion", "Vera",
            "Thelma"};
    private static final String[] FAMILIES = {"Jones", "Hart", "Fletcher", "Nelson", "Petrie", "Cleaver", "Kramden", "Mertz",
            "Douglas", "Stephens", "Baxter", "Kowalski", "Henderson", "Tate", "Bradford", "Partridge", "Brady", "Keaton", "Seaver",
            "Tanner", "Winslow", "Bundy", "Cunningham", "Pemberton", "Abernathy", "McAllister", "Whitfield", "Lambert"};

    private static IntOpenHashSet residents = new IntOpenHashSet();
    /** Those out past where their Hex's caster can see, and how far into their idling each was when it stopped. */
    private static final Int2FloatOpenHashMap FROZEN = new Int2FloatOpenHashMap();
    /** How unsteady those look, slipping as in a shaken Hex, however steady it is. */
    private static final float FROZEN_UNREST = 0.6F;
    /** Whether the player stands out past where the caster of the Hex around them can see, and how far that has set in. */
    private static boolean unwatched;
    private static float unwatchedAmount;
    private static final float UNWATCHED_EASE = 0.06F;
    /** When each mob began changing between its two selves. */
    private static final Int2DoubleOpenHashMap CHANGED = new Int2DoubleOpenHashMap();
    /** The gesture each townsperson is making, and when they began it. */
    private static final Int2ObjectOpenHashMap<Gesturing> GESTURES = new Int2ObjectOpenHashMap<>();
    private static final Map<Integer, PlayerSkin> SKINS = new HashMap<>();
    private static @Nullable ClientLevel seenLevel;

    private ResidentsClient() {
    }

    public static void receive(ResidentsPayload payload) {
        Minecraft minecraft = Minecraft.getInstance();
        forgetIfLeft(minecraft.level);
        ClientLevel level = minecraft.level;
        double now = level != null ? level.getGameTime() + minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false) : 0.0;
        IntOpenHashSet next = new IntOpenHashSet(payload.ids());
        IntOpenHashSet changed = new IntOpenHashSet();
        for (int id : residents) {
            if (!next.contains(id)) {
                changed.add(id);
            }
        }
        for (int id : next) {
            if (!residents.contains(id)) {
                changed.add(id);
            }
        }
        residents = next;
        for (int id : changed) {
            CHANGED.put(id, now);
            if (level != null && level.getEntity(id) instanceof Entity entity) {
                // the crackle of a picture losing its signal
                level.playLocalSound(entity.getX(), entity.getY() + 1.0, entity.getZ(), SoundEvents.FIRE_EXTINGUISH, SoundSource.NEUTRAL, 0.25F,
                        1.9F, false);
            }
        }
        IntOpenHashSet paused = new IntOpenHashSet(payload.paused());
        FROZEN.keySet().removeIf(id -> !paused.contains(id));
        for (int id : paused) {
            if (!FROZEN.containsKey(id) && level != null && level.getEntity(id) instanceof Entity entity) {
                FROZEN.put(id, entity.tickCount);
            }
        }
        unwatched = payload.unwatched();
    }

    /**
     * How far into its idling a townsperson out past where its Hex's caster can see was when it stopped, which is where
     * it stays; NaN for one that isn't stopped.
     */
    public static float frozenAge(Entity entity) {
        return FROZEN.getOrDefault(entity.getId(), Float.NaN);
    }

    /** How far the stopped show has set in around the player: 0 where the Hex's caster can see them, up to 1. */
    public static float unwatched() {
        return unwatchedAmount;
    }

    /** For a showcase of a Hex its caster can't see, shown to its own caster, who always can. */
    public static void showUnwatched(boolean shown) {
        unwatched = shown;
    }

    public static void gesture(GesturePayload payload) {
        Minecraft minecraft = Minecraft.getInstance();
        forgetIfLeft(minecraft.level);
        if (minecraft.level != null) {
            GESTURES.put(payload.entityId(), new Gesturing(payload.kind(), minecraft.level.getGameTime()));
        }
    }

    /**
     * The gesture a townsperson is making, and how many ticks into it they are; or null.
     */
    public static @Nullable Gesturing gesture(Entity entity) {
        Gesturing gesturing = GESTURES.get(entity.getId());
        return gesturing != null && seenLevel != null && seenLevel.getGameTime() - gesturing.start() < gesturing.kind().ticks ? gesturing : null;
    }

    public static void tick(Minecraft minecraft) {
        forgetIfLeft(minecraft.level);
        ClientLevel level = minecraft.level;
        if (level == null || minecraft.isPaused()) {
            return;
        }
        unwatchedAmount = Math.clamp(unwatchedAmount + (unwatched ? UNWATCHED_EASE : -UNWATCHED_EASE), 0.0F, 1.0F);
        double now = level.getGameTime();
        CHANGED.int2DoubleEntrySet().removeIf(entry -> now - entry.getDoubleValue() > CHANGE_TICKS);
        GESTURES.values().removeIf(gesturing -> now - gesturing.start() > gesturing.kind().ticks);
        for (int id : CHANGED.keySet()) {
            Entity entity = level.getEntity(id);
            if (entity != null) {
                AABB box = entity.getBoundingBox();
                Glitch.crawl(new Vec3(box.minX, box.minY, box.minZ), new Vec3(box.maxX, box.maxY, box.maxZ), 1.0F);
            }
        }
        if (Hexes.clientHexes().isEmpty()) {
            return;
        }
        Vec3 camera = minecraft.gameRenderer.mainCamera().position();
        for (int id : residents) {
            Entity entity = level.getEntity(id);
            if (entity == null || entity.distanceToSqr(camera) > 48 * 48) {
                continue;
            }
            Glitch.Slip slip = slip(entity, now);
            if (slip != slip(entity, now - 1.0)) {
                if (slip != Glitch.Slip.NONE) {
                    // the red magic that made them takes hold of them as they slip
                    SlipFx.body(entity, (long) now);
                } else {
                    AABB box = entity.getBoundingBox();
                    Glitch.puff(new Vec3(box.minX, box.minY, box.minZ), new Vec3(box.maxX, box.maxY, box.maxZ));
                }
            }
        }
    }

    private static void forgetIfLeft(@Nullable ClientLevel level) {
        if (level != seenLevel) {
            seenLevel = level;
            residents = new IntOpenHashSet();
            CHANGED.clear();
            GESTURES.clear();
            FROZEN.clear();
            unwatched = false;
            unwatchedAmount = 0.0F;
        }
    }

    /**
     * How far a mob is through changing between its two selves: 0 to 1, or -1 when it is not changing.
     */
    private static float change(Entity entity, double now) {
        double since = CHANGED.getOrDefault(entity.getId(), Double.NaN);
        if (Double.isNaN(since) || now - since < 0.0 || now - since > CHANGE_TICKS) {
            return -1.0F;
        }
        return (float) ((now - since) / CHANGE_TICKS);
    }

    /**
     * How a resident is slipping right now, while its Hex is unsteady, or out past where its caster can see: into
     * another era's clothes, or out of its disguise altogether.
     */
    private static Glitch.Slip slip(Entity entity, double now) {
        HexSnapshot hex = Hexes.clientHexAt(entity.position(), now);
        float unrest = hex == null ? 0.0F : HexClient.unrest(hex, now);
        return Glitch.slip(now, entity.getId(), FROZEN.containsKey(entity.getId()) ? Math.max(unrest, FROZEN_UNREST) : unrest);
    }

    /**
     * Whether to draw a mob as a townsperson right now. Mid-change it flicks between its two selves, settling on the
     * new one; in an unsteady Hex it flickers out of its disguise now and then.
     */
    public static boolean drawsAsResident(Entity entity) {
        if (seenLevel == null || (residents.isEmpty() && CHANGED.isEmpty()) || seenLevel.getEntity(entity.getUUID()) != entity) {
            return false;
        }
        boolean resident = residents.contains(entity.getId());
        double now = seenLevel.getGameTime() + Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
        float change = change(entity, now);
        if (change >= 0.0F) {
            return Glitch.showsNew(Glitch.frame(now), entity.getId(), change) == resident;
        }
        return resident && slip(entity, now) != Glitch.Slip.GONE;
    }

    /**
     * The red glitch over everyone being rewritten.
     */
    public static void submit(SubmitNodeCollector collector, PoseStack poseStack) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null) {
            return;
        }
        double now = level.getGameTime() + minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        float partialTick = minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        Vec3 camera = minecraft.gameRenderer.mainCamera().position();
        List<Draw> draws = new ArrayList<>();
        for (int id : CHANGED.keySet()) {
            Entity entity = level.getEntity(id);
            if (entity != null) {
                float change = change(entity, now);
                if (change >= 0.0F) {
                    // strongest in the thick of it, easing in and out
                    float intensity = (float) Math.sin(Math.PI * Math.min(1.0F, change * 1.15F));
                    draws.add(draw(entity, partialTick, camera, intensity));
                }
            }
        }
        if (draws.isEmpty()) {
            return;
        }
        long frame = Glitch.frame(now);
        GlowPass.submit(collector, poseStack, (pose, buffer) -> {
            Glow.Billboard axes = Glow.billboard(pose);
            for (Draw draw : draws) {
                Glitch.draw(buffer, pose, axes, draw.center(), draw.width(), draw.height(), draw.intensity(), frame, draw.seed());
            }
        });
    }

    private static Draw draw(Entity entity, float partialTick, Vec3 camera, float intensity) {
        Vec3 center = entity.getPosition(partialTick).add(0.0, entity.getBbHeight() * 0.5, 0.0).subtract(camera);
        return new Draw(center.toVector3f(), entity.getBbWidth() * 1.3F, entity.getBbHeight() * 1.05F, intensity, entity.getId());
    }

    /**
     * Who a resident is: dressed for its Hex's era, and always the same person for the same mob. In an unsteady Hex
     * their clothes jump into other eras now and then.
     */
    public static PlayerSkin skin(Entity entity) {
        Era era = shownEra(entity);
        int person = Math.floorMod(entity.getUUID().hashCode(), PEOPLE);
        return SKINS.computeIfAbsent(era.ordinal() * PEOPLE + person, key -> PlayerSkin.insecure(
                new ClientAsset.ResourceTexture(Scarlet.id("entity/resident/" + name(era) + "_" + person)), null, null,
                person >= PEOPLE / 2 ? PlayerModelType.SLIM : PlayerModelType.WIDE));
    }

    /**
     * Whether a mob is one of a Hex's townspeople, as this client was last told.
     */
    public static boolean isResident(Entity entity) {
        return residents.contains(entity.getId());
    }

    /**
     * What a resident goes by: a name a player gave them, or else the one the sitcom gave them, always the same for the
     * same mob and fitting who they are dressed as.
     */
    public static Component nameOf(Entity entity) {
        Component given = entity.getCustomName();
        if (given != null) {
            return given;
        }
        UUID id = entity.getUUID();
        String[] firsts = Math.floorMod(id.hashCode(), PEOPLE) >= PEOPLE / 2 ? HERS : HIS;
        String first = firsts[Math.floorMod(id.getMostSignificantBits() >>> 7, firsts.length)];
        String family = FAMILIES[Math.floorMod(id.getLeastSignificantBits() >>> 11, FAMILIES.length)];
        return Component.literal(first + " " + family);
    }

    /**
     * The era a resident is dressed for right now: its Hex's, or another for a moment while it slips.
     */
    private static Era shownEra(Entity entity) {
        Era era = eraAt(entity.position());
        if (seenLevel == null) {
            return era;
        }
        double now = seenLevel.getGameTime() + Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
        return slip(entity, now) == Glitch.Slip.ERA ? Glitch.slipEra(now, entity.getId(), era) : era;
    }

    public static Era eraAt(Vec3 point) {
        double now = seenLevel != null ? seenLevel.getGameTime() : 0.0;
        HexSnapshot hex = Hexes.clientHexAt(point, now);
        return hex != null ? Hexes.eraAt(hex, point, now) : Era.FIFTIES;
    }

    /** The era's name in texture paths. */
    public static String name(Era era) {
        return switch (era) {
            case FIFTIES -> "fifties";
            case SIXTIES -> "sixties";
            case SEVENTIES -> "seventies";
            case EIGHTIES -> "eighties";
            case TWO_THOUSANDS -> "two_thousands";
            case PRESENT -> "present";
        };
    }

    private record Draw(Vector3f center, float width, float height, float intensity, int seed) {
    }

    public record Gesturing(GesturePayload.Kind kind, long start) {
    }
}
