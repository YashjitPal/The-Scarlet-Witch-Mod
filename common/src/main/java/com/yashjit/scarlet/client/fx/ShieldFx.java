package com.yashjit.scarlet.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.yashjit.scarlet.ScarletPalette;
import com.yashjit.scarlet.client.anim.Ease;
import com.yashjit.scarlet.client.anim.PoseBlends;
import com.yashjit.scarlet.client.darkhold.CorruptionClient;
import com.yashjit.scarlet.client.magic.Hands;
import com.yashjit.scarlet.client.render.Glow;
import com.yashjit.scarlet.client.render.GlowPass;
import com.yashjit.scarlet.client.render.PixelSprite;
import com.yashjit.scarlet.client.render.Pixels;
import com.yashjit.scarlet.magic.Magic;
import com.yashjit.scarlet.magic.Spell;
import com.yashjit.scarlet.network.MagicEventPayload;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * The Chaos Shield as everyone sees it: a disc of churning red energy held out before the caster, drawn pixel by pixel
 * on its own plane.
 *
 * <ul>
 *     <li>Three arms of energy swirl in toward the middle through a thin red haze, outlined darker so the churn reads,
 *     and you see through it between them.</li>
 *     <li>Its rim burns, light running around it, and tongues of it lick outward and flicker like fire.</li>
 *     <li>Every blow sends a ring of light out across it from a white-hot sparkle where it landed.</li>
 *     <li>Strands of energy feed it from both palms, beads of light running along them.</li>
 *     <li>It whirls in fast as it is raised and dithers away as it is lowered; when it breaks it bursts into tumbling
 *     chunks of itself that burn out as they fly.</li>
 * </ul>
 *
 * <p>Your own shield sits further out and fainter in first person, framing the view instead of covering it.
 */
public final class ShieldFx {

    private static final float FIRST_PERSON_DISTANCE = 1.5F;
    private static final float FIRST_PERSON_ALPHA = 0.55F;
    private static final float CELL = 0.15F;
    private static final float RIPPLE_TICKS = 14.0F;
    private static final float RECOIL_TICKS = 7.0F;
    private static final float SHATTER_TICKS = 16.0F;
    private static final float FORM_TICKS = 6.0F;
    private static final int MAX_RIPPLES = 6;
    private static final int SHARDS = 22;
    private static final float TAU = (float) (Math.PI * 2);
    private static final Vec3 UP = new Vec3(0, 1, 0);

    private static final Map<Player, Track> TRACKS = new IdentityHashMap<>();
    private static @Nullable ClientLevel world;
    private static final List<Shatter> SHATTERS = new ArrayList<>();

    private ShieldFx() {
    }

    public static void onEvent(MagicEventPayload payload) {
        boolean hit = payload.kind() == MagicEventPayload.SHIELD_HIT;
        if (!hit && payload.kind() != MagicEventPayload.SHIELD_SHATTER) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || !(minecraft.level.getEntity(payload.entityId()) instanceof Player player)) {
            return;
        }
        float partialTick = partialTick();
        double now = minecraft.level.getGameTime() + partialTick;
        inWorld(minecraft.level);
        Track track = TRACKS.computeIfAbsent(player, ignored -> new Track());
        Frame frame = frame(player, partialTick, ownFirstPerson(player));
        track.lastHit = now;
        float darkness = CorruptionClient.darkness(player);
        try (Glow.Darkening ignored = Glow.darkening(darkness)) {
            struck(player, track, frame, hit, payload, now, darkness);
        }
    }

    private static void struck(Player player, Track track, Frame frame, boolean hit, MagicEventPayload payload, double now, float darkness) {
        if (hit) {
            Vec3 offset = payload.position().subtract(frame.center());
            float x = (float) offset.dot(frame.right());
            float y = (float) offset.dot(frame.up());
            float distance = (float) Math.sqrt(x * x + y * y);
            float limit = Magic.SHIELD_RADIUS * 0.85F;
            if (distance > limit) {
                x *= limit / distance;
                y *= limit / distance;
            }
            if (track.ripples.size() >= MAX_RIPPLES) {
                track.ripples.removeFirst();
            }
            track.ripples.add(new Ripple(x, y, now));
            hitSparks(frame, x, y);
        } else {
            track.shattered = true;
            SHATTERS.add(Shatter.of(frame, now, ownFirstPerson(player), ScarletFx.random(), darkness));
            shatterSparks(frame);
        }
    }

    /**
     * How hard the last blow knocked the player's shield arms back: 1 at impact, easing to 0.
     */
    public static float recoil(Player player, double now) {
        Track track = TRACKS.get(player);
        if (track == null) {
            return 0.0F;
        }
        float age = (float) (now - track.lastHit);
        if (age < 0.0F || age >= RECOIL_TICKS) {
            return 0.0F;
        }
        float k = age / RECOIL_TICKS;
        return (1.0F - k) * (1.0F - k) * Ease.clamp01(age * 2.0F + 0.4F);
    }

    public static void tick(Minecraft minecraft) {
        ClientLevel level = minecraft.level;
        inWorld(level);
        if (level == null || minecraft.isPaused()) {
            return;
        }
        double now = level.getGameTime();
        SHATTERS.removeIf(shatter -> now - shatter.start() > SHATTER_TICKS + 1);
        Vec3 camera = minecraft.gameRenderer.mainCamera().position();
        for (Player player : level.players()) {
            boolean shielding = Magic.state(player).channeling(Spell.CHAOS_SHIELD);
            Track track = TRACKS.get(player);
            if (track == null) {
                if (!shielding) {
                    continue;
                }
                track = new Track();
                TRACKS.put(player, track);
            }
            try (Glow.Darkening ignored = Glow.darkening(CorruptionClient.darkness(player))) {
                if (shielding && !track.shielding) {
                    raised(minecraft, player, track, now);
                }
                track.shielding = shielding;
                track.ripples.removeIf(ripple -> now - ripple.start() > RIPPLE_TICKS);
                if (shielding && !track.shattered && !player.isInvisible() && player.distanceToSqr(camera) < 64 * 64) {
                    ambient(player);
                }
            }
        }
    }

    public static void prune(ClientLevel level) {
        TRACKS.keySet().removeIf(player -> level.getEntity(player.getId()) != player);
    }

    private static void inWorld(@Nullable ClientLevel level) {
        if (world == level) return;
        TRACKS.clear();
        SHATTERS.clear();
        world = level;
    }

    private static void raised(Minecraft minecraft, Player player, Track track, double now) {
        track.raisedAt = now;
        track.shattered = false;
        track.ripples.clear();
        if (track.hum == null || track.hum.isStopped()) {
            track.hum = new Hum(player, track, player == minecraft.player);
            minecraft.getSoundManager().play(track.hum);
        }
        RandomSource random = ScarletFx.random();
        Frame frame = frame(player, 1.0F, ownFirstPerson(player));
        float density = ScarletFx.density();
        if (!ownFirstPerson(player)) {
            for (HumanoidArm arm : HumanoidArm.values()) {
                Vec3 palm = Hands.palm(player, arm);
                Vec3 toward = frame.center().subtract(palm);
                for (int i = 0, n = Math.round(8 * density); i < n; i++) {
                    ScarletFx.spark(palm, toward.scale(0.22).add(randomUnit(random).scale(0.03)), 5 + random.nextInt(4), 0.024F,
                            ScarletPalette.CORE, ScarletPalette.BRIGHT_SCARLET, 0.0F, 0.82F);
                }
            }
        }
        for (int i = 0, n = Math.round(26 * density); i < n; i++) {
            float angle = random.nextFloat() * TAU;
            Vec3 out = disc(frame, Mth.cos(angle), Mth.sin(angle));
            Vec3 tangent = disc(frame, -Mth.sin(angle), Mth.cos(angle));
            ScarletFx.spark(frame.center().add(out.scale(Magic.SHIELD_RADIUS)), tangent.scale(0.05 + random.nextDouble() * 0.04).add(out.scale(0.02)),
                    6 + random.nextInt(6), 0.024F, random.nextFloat() < 0.4F ? ScarletPalette.CORE : ScarletPalette.BRIGHT_SCARLET,
                    ScarletPalette.SCARLET, 0.0F, 0.86F);
        }
    }

    private static void ambient(Player player) {
        if (PoseBlends.of(player).shield < 0.5F) {
            return;
        }
        RandomSource random = ScarletFx.random();
        Frame frame = frame(player, 1.0F, ownFirstPerson(player));
        float density = ScarletFx.density();
        for (int i = 0, n = count(random, 1.4F * density); i < n; i++) {
            float angle = random.nextFloat() * TAU;
            Vec3 out = disc(frame, Mth.cos(angle), Mth.sin(angle));
            Vec3 at = frame.center().add(out.scale(Magic.SHIELD_RADIUS * (0.95 + random.nextDouble() * 0.07)));
            ScarletFx.spark(at, out.scale(0.02).add(frame.normal().scale(0.01)).add(randomUnit(random).scale(0.008)), 8 + random.nextInt(7),
                    0.022F, random.nextFloat() < 0.3F ? ScarletPalette.CORE : ScarletPalette.BRIGHT_SCARLET, ScarletPalette.SCARLET, -0.001F, 0.9F);
        }
        if (random.nextFloat() < 0.3F * density) {
            float angle = random.nextFloat() * TAU;
            Vec3 out = disc(frame, Mth.cos(angle), Mth.sin(angle));
            ChaosDust.spawn(frame.center().add(out.scale(Magic.SHIELD_RADIUS)), out.scale(0.02));
        }
    }

    private static void hitSparks(Frame frame, float x, float y) {
        RandomSource random = ScarletFx.random();
        Vec3 at = frame.center().add(disc(frame, x, y));
        float density = ScarletFx.density();
        for (int i = 0, n = Math.round(16 * density); i < n; i++) {
            Vec3 spray = disc(frame, (float) random.nextGaussian(), (float) random.nextGaussian()).scale(0.06);
            ScarletFx.spark(at, frame.normal().scale(0.06 + random.nextDouble() * 0.14).add(spray), 5 + random.nextInt(6), 0.026F,
                    random.nextFloat() < 0.4F ? ScarletPalette.CORE : ScarletPalette.BRIGHT_SCARLET, ScarletPalette.SCARLET, 0.008F, 0.84F);
        }
        for (int i = 0, n = Math.round(6 * density); i < n; i++) {
            ScarletFx.spark(at, randomUnit(random).scale(0.04).add(frame.normal().scale(0.03)), 14 + random.nextInt(10), 0.03F,
                    ScarletPalette.CRIMSON, ScarletPalette.WINE, 0.004F, 0.9F);
        }
        for (int i = 0, n = Math.round(5 * density); i < n; i++) {
            ChaosDust.spawn(at, frame.normal().scale(0.04).add(randomUnit(random).scale(0.04)));
        }
    }

    private static void shatterSparks(Frame frame) {
        RandomSource random = ScarletFx.random();
        float density = ScarletFx.density();
        for (int i = 0, n = Math.round(46 * density); i < n; i++) {
            float angle = random.nextFloat() * TAU;
            float reach = (float) Math.sqrt(random.nextFloat()) * Magic.SHIELD_RADIUS;
            Vec3 out = disc(frame, Mth.cos(angle), Mth.sin(angle));
            Vec3 at = frame.center().add(out.scale(reach));
            ScarletFx.spark(at, out.scale(0.1 + random.nextDouble() * 0.15).add(frame.normal().scale(0.05 + random.nextDouble() * 0.1)),
                    7 + random.nextInt(9), 0.028F, random.nextFloat() < 0.35F ? ScarletPalette.CORE : ScarletPalette.BRIGHT_SCARLET,
                    ScarletPalette.SCARLET, 0.01F, 0.86F);
        }
        for (int i = 0, n = Math.round(14 * density); i < n; i++) {
            ScarletFx.spark(frame.center().add(randomUnit(random).scale(0.4)), randomUnit(random).scale(0.05), 18 + random.nextInt(12), 0.034F,
                    ScarletPalette.CRIMSON, ScarletPalette.WINE, 0.004F, 0.9F);
        }
        for (int i = 0, n = Math.round(18 * density); i < n; i++) {
            ChaosDust.spawn(frame.center().add(randomUnit(random).scale(0.6)), randomUnit(random).scale(0.06));
        }
    }

    public static void submit(SubmitNodeCollector collector, PoseStack poseStack) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null || level != world || TRACKS.isEmpty() && SHATTERS.isEmpty()) {
            return;
        }
        float partialTick = partialTick();
        double now = level.getGameTime() + partialTick;
        Vec3 camera = minecraft.gameRenderer.mainCamera().position();
        List<Draw> draws = new ArrayList<>();
        for (Player player : level.players()) {
            Track track = TRACKS.get(player);
            if (track == null || track.shattered || player.isInvisible() || player.distanceToSqr(camera) > 96 * 96) {
                continue;
            }
            float presence = PoseBlends.of(player).shield;
            if (presence < 0.01F) {
                continue;
            }
            boolean own = ownFirstPerson(player);
            Frame frame = frame(player, partialTick, own);
            Vector3f rightPalm = own ? null : Hands.palm(player, HumanoidArm.RIGHT).subtract(camera).toVector3f();
            Vector3f leftPalm = own ? null : Hands.palm(player, HumanoidArm.LEFT).subtract(camera).toVector3f();
            draws.add(new Draw(frame.center().subtract(camera).toVector3f(), frame.normal().toVector3f(), frame.right().toVector3f(),
                    frame.up().toVector3f(), presence, own, List.copyOf(track.ripples), track.raisedAt, rightPalm, leftPalm,
                    (player.getId() * 0.618F) % 1.0F * TAU, CorruptionClient.darkness(player)));
        }
        List<Shatter> shatters = List.copyOf(SHATTERS);
        if (draws.isEmpty() && shatters.isEmpty()) {
            return;
        }
        GlowPass.submitPixels(collector, poseStack, (pose, buffer) -> {
            float before = Glow.darkness();
            for (Draw draw : draws) {
                Glow.darken(draw.darkness());
                drawShield(buffer, pose, draw, now);
            }
            for (Shatter shatter : shatters) {
                Glow.darken(shatter.darkness());
                drawShatter(buffer, pose, shatter, now, camera);
            }
            Glow.darken(before);
        });
    }

    private static float radius(float presence) {
        return Magic.SHIELD_RADIUS * (0.3F + 0.7F * Ease.outBack(presence));
    }

    private static void drawShield(VertexConsumer buffer, PoseStack.Pose pose, Draw draw, double now) {
        float presence = Ease.clamp01(draw.presence());
        Shade shade = new Shade(radius(presence), Ease.outCubic(presence), draw.own(), (int) Math.floor(now), (int) (draw.seed() * 1000.0F),
                draw.ripples(), now);
        float formed = (float) (now - draw.raisedAt());
        shade.forming = formed >= 0.0F && formed < FORM_TICKS ? 1.0F - formed / FORM_TICKS : 0.0F;
        // it whirls in fast as it forms, then settles into a slow churn
        shade.spin = shade.frame * 0.05F + shade.forming * shade.forming * 2.0F + draw.seed();
        for (Ripple ripple : draw.ripples()) {
            float age = (float) (now - ripple.start());
            if (age >= 0.0F && age < 4.0F) {
                shade.flare = Math.max(shade.flare, 1.0F - age / 4.0F);
            }
        }
        Vector3f c = draw.center();
        Vector3f u = draw.right();
        Vector3f v = draw.up();
        int reach = (int) Math.ceil(shade.radius / Pixels.SIZE) + 6;
        for (int i = -reach; i < reach; i++) {
            for (int j = -reach; j < reach; j++) {
                int color = shade.pixel(i, j);
                if (color != 0) {
                    Pixels.cell(buffer, pose, c, u, v, i, j, Pixels.SIZE, color);
                }
            }
        }
        if (draw.rightPalm() != null) {
            PixelSprite rim = PixelSprite.inWorld(pose, c.x, c.y, c.z);
            for (int mark = 0; mark < 6; mark++) {
                float angle = mark * Mth.PI / 3 + shade.spin * 0.31F;
                Vector3f at = new Vector3f(c).fma(shade.radius * 0.86F * Mth.cos(angle), u)
                        .fma(shade.radius * 0.86F * Mth.sin(angle), v).fma(0.04F, draw.normal());
                HexSigil.rune(rim, at, u, v, 0.12F * presence, mark, Pixels.Ramp.CHAOS, presence * 0.85F);
            }
            rim.draw(buffer);
            link(buffer, pose, draw.rightPalm(), c, u, v, shade.radius, shade.fade, shade.frame, 1.0F);
        }
        if (draw.leftPalm() != null) {
            link(buffer, pose, draw.leftPalm(), c, u, v, shade.radius, shade.fade, shade.frame, -1.0F);
        }
    }

    /**
     * The color of each pixel of a shield this frame.
     */
    private static final class Shade {
        final float radius;
        final float fade;
        final boolean own;
        final int frame;
        final int seed;
        final List<Ripple> ripples;
        final double now;
        float forming;
        float spin;
        float flare;

        Shade(float radius, float fade, boolean own, int frame, int seed, List<Ripple> ripples, double now) {
            this.radius = radius;
            this.fade = fade;
            this.own = own;
            this.frame = frame;
            this.seed = seed;
            this.ripples = ripples;
            this.now = now;
        }

        int pixel(int i, int j) {
            // coming and going, the whole of it dithers in and out
            if (!Pixels.shows(fade * 1.15F, i, j)) {
                return 0;
            }
            float p = Pixels.SIZE;
            float x = (i + 0.5F) * p;
            float y = (j + 0.5F) * p;
            float r = (float) Math.sqrt(x * x + y * y);
            float cos = r > 1.0E-4F ? x / r : 1.0F;
            float sin = r > 1.0E-4F ? y / r : 0.0F;
            float t = frame;
            float alpha = own ? FIRST_PERSON_ALPHA : 1.0F;
            // the rim wavers, and tongues of it lick outward and flicker like fire
            float edge = radius * (1.0F + 0.07F * (Pixels.noise(cos * 1.8F + t * 0.05F, sin * 1.8F - t * 0.04F, seed) - 0.5F));
            float licking = Math.max(0.0F, Pixels.noise(cos * 4.2F + t * 0.23F, sin * 4.2F - t * 0.19F, seed + 5) - 0.52F) / 0.48F;
            float tongue = licking * 5.0F * p * fade;
            if (r >= edge) {
                if (r < edge + tongue) {
                    // rooted bright in the rim, burning down the ramp to its tip
                    float along = (r - edge) / tongue;
                    return Pixels.ramp(along < 0.34F ? Pixels.PINK : along < 0.67F ? Pixels.BRIGHT : Pixels.SCARLET, alpha);
                }
                return r < edge + p ? Pixels.ramp(Pixels.CRIMSON, alpha) : 0;
            }
            int struck = ripple(i, j, x, y);
            if (struck >= 0) {
                return Pixels.ramp(struck, alpha);
            }
            if (edge - r < 2.0F * p) {
                // the burning rim, with light running around it
                float run = 0.5F + 0.5F * Mth.cos((float) Math.atan2(y, x) * 5.0F - t * 0.35F + seed);
                return Pixels.ramp(run > 0.8F || flare > 0.5F || forming > 0.5F ? Pixels.PINK : Pixels.BRIGHT, alpha);
            }
            float k = r / edge;
            float theta = (float) Math.atan2(y, x);
            float churn = Pixels.churn(x * 2.4F + t * 0.07F, y * 2.4F - t * 0.06F, seed + 9);
            float arm = 0.5F + 0.5F * Mth.cos(theta * 3.0F - (float) Math.log(k + 0.08F) * 2.4F - spin * 3.0F + (churn - 0.5F) * 2.6F);
            arm = arm * arm * arm;
            float membrane = smoothstep(0.4F, 1.0F, k);
            float level = 0.1F + 0.42F * membrane + 0.7F * arm * (0.5F + 0.5F * churn) + 0.3F * flare + 0.35F * forming;
            if (own) {
                level *= 0.8F;
            }
            if (level >= 0.85F) {
                return Pixels.ramp(level >= 1.15F ? Pixels.HOT : Pixels.PINK, alpha);
            }
            if (level >= 0.66F) {
                return Pixels.ramp(Pixels.BRIGHT, alpha);
            }
            // the arms outlined darker, so their churn reads against the haze
            if (arm > 0.1F && arm < 0.2F && level >= 0.3F) {
                return Pixels.ramp(Pixels.CRIMSON, 0.75F * alpha);
            }
            if (level >= 0.5F) {
                return Pixels.ramp(Pixels.SCARLET, 0.75F * alpha);
            }
            if (level >= 0.36F) {
                return Pixels.ramp(Pixels.SCARLET, 0.5F * alpha);
            }
            if (level >= 0.2F && Pixels.shows((level - 0.2F) / 0.16F, i, j)) {
                return Pixels.ramp(Pixels.SCARLET, 0.25F * alpha);
            }
            return 0;
        }

        /**
         * The step of the ramp a blow lights this pixel to, or -1: a white-hot sparkle where it landed, then a ring of
         * light running out from there, cooling as it goes.
         */
        int ripple(int i, int j, float x, float y) {
            int lit = -1;
            float p = Pixels.SIZE;
            for (Ripple ripple : ripples) {
                float age = (float) (now - ripple.start());
                if (age < 0.0F || age > RIPPLE_TICKS) {
                    continue;
                }
                if (age < 3.0F) {
                    int di = Math.abs(i - (int) Math.floor(ripple.x() / p));
                    int dj = Math.abs(j - (int) Math.floor(ripple.y() / p));
                    int arm = Math.round(4.0F * (1.0F - age / 3.0F));
                    if (di <= 1 && dj <= 1 || di == 0 && dj <= arm || dj == 0 && di <= arm) {
                        return Pixels.HOT;
                    }
                }
                float front = 0.05F + 1.7F * Ease.outCubic(age / RIPPLE_TICKS);
                float dx = x - ripple.x();
                float dy = y - ripple.y();
                float off = Math.abs((float) Math.sqrt(dx * dx + dy * dy) - front);
                if (off < p * (age < 6.0F ? 1.0F : 0.55F)) {
                    int step = age < 5.0F ? Pixels.PINK : age < 10.0F ? Pixels.BRIGHT : Pixels.SCARLET;
                    lit = lit < 0 ? step : Math.min(lit, step);
                }
            }
            return lit;
        }
    }

    /**
     * A strand of energy from a palm into the shield, thickening as it goes in, with beads of light running along it.
     */
    private static void link(VertexConsumer buffer, PoseStack.Pose pose, Vector3f palm, Vector3f c, Vector3f u, Vector3f v, float radius,
                             float fade, int frame, float side) {
        Vector3f target = new Vector3f(c).add(new Vector3f(u).mul(side * radius * 0.22F)).add(new Vector3f(v).mul(-0.08F));
        Vector3f control = new Vector3f(palm).add(target).mul(0.5F).add(new Vector3f(v).mul(0.06F));
        PixelSprite sprite = new PixelSprite(pose, palm.x, palm.y, palm.z);
        int count = 14;
        Vector3f previous = null;
        for (int k = 0; k <= count; k++) {
            float s = k / (float) count;
            float wobble = 0.03F * Mth.sin(frame * 0.4F + s * 7.0F + side) * Mth.sin(s * (float) Math.PI);
            Vector3f at = bezier(palm, control, target, s).add(new Vector3f(u).mul(wobble)).add(new Vector3f(v).mul(wobble * 0.5F));
            if (previous != null) {
                sprite.line(previous, at, Pixels.ramp(s < 0.3F ? Pixels.SCARLET : Pixels.BRIGHT, fade), 1, s > 0.55F ? 2 : 1);
            }
            previous = at;
        }
        for (int b = 0; b < 2; b++) {
            float s = ((frame * 0.12F + b * 0.5F + side * 0.25F) % 1.0F + 1.0F) % 1.0F;
            Vector3f bead = bezier(palm, control, target, s);
            sprite.plot(bead.x, bead.y, bead.z, Pixels.ramp(Pixels.PINK, fade), 2, 2);
        }
        sprite.draw(buffer);
    }

    /**
     * The shield breaking: a white-hot burst where it stood, a ring of light flung out from it, and chunks of it
     * tumbling away, each burning down the ramp and dithering out as it flies.
     */
    private static void drawShatter(VertexConsumer buffer, PoseStack.Pose pose, Shatter shatter, double now, Vec3 camera) {
        float t = (float) (now - shatter.start());
        if (t < 0.0F || t > SHATTER_TICKS) {
            return;
        }
        float k = t / SHATTER_TICKS;
        float alpha = shatter.own() ? FIRST_PERSON_ALPHA : 1.0F;
        float p = Pixels.SIZE;
        Vector3f c = shatter.center().subtract(camera).toVector3f();
        Vector3f u = shatter.right().toVector3f();
        Vector3f v = shatter.up().toVector3f();

        float ring = Magic.SHIELD_RADIUS * (1.0F + 1.1F * Ease.outCubic(k));
        float half = (k < 0.4F ? 1.0F : 0.55F) * p;
        int ringStep = k < 0.3F ? Pixels.PINK : k < 0.6F ? Pixels.BRIGHT : Pixels.SCARLET;
        int reach = (int) Math.ceil((ring + half) / p) + 1;
        for (int i = -reach; i < reach; i++) {
            for (int j = -reach; j < reach; j++) {
                float x = (i + 0.5F) * p;
                float y = (j + 0.5F) * p;
                if (Math.abs((float) Math.sqrt(x * x + y * y) - ring) < half && Pixels.shows(1.3F * (1.0F - k), i, j)) {
                    Pixels.cell(buffer, pose, c, u, v, i, j, p, Pixels.ramp(ringStep, alpha));
                }
            }
        }
        if (t < 4.0F) {
            int arm = Math.round(6.0F * (1.0F - t / 4.0F));
            for (int d = -arm; d < arm; d++) {
                int color = Pixels.ramp(Math.abs(d + 0.5F) < 2.0F ? Pixels.HOT : Pixels.PINK, alpha);
                Pixels.cell(buffer, pose, c, u, v, d, -1, p, color);
                Pixels.cell(buffer, pose, c, u, v, d, 0, p, color);
                if (d < -1 || d > 0) {
                    Pixels.cell(buffer, pose, c, u, v, -1, d, p, color);
                    Pixels.cell(buffer, pose, c, u, v, 0, d, p, color);
                }
            }
        }
        for (Shard shard : shatter.shards()) {
            ShardPose at = ShardPose.of(shatter, shard, t, camera);
            Vector3f origin = new Vector3f(at.x(), at.y(), at.z());
            int size = Math.max(1, Math.round(at.size() / p));
            int step = Pixels.SCARLET + (int) (k * 2.5F);
            for (int a = -size; a < size; a++) {
                for (int b = -size; b < size; b++) {
                    float da = a + 0.5F;
                    float db = b + 0.5F;
                    if (Math.abs(da) + Math.abs(db) > size + 0.5F || k > 0.55F && !Pixels.shows((1.0F - k) / 0.45F, a, b)) {
                        continue;
                    }
                    // lit along its upper edge, shadowed along its lower one
                    float rim = da + db;
                    int shadeStep = rim > size - 1.0F ? step - 1 : rim < 1.0F - size ? step + 1 : step;
                    Pixels.cell(buffer, pose, origin, at.u(), at.v(), a, b, p, Pixels.ramp(Math.min(shadeStep, Pixels.WINE), alpha));
                }
            }
        }
    }

    private static Frame frame(Player player, float partialTick, boolean ownFirstPerson) {
        Vec3 look = player.getViewVector(partialTick);
        Vec3 right = look.cross(UP);
        if (right.lengthSqr() < 1.0E-4) {
            double yaw = Math.toRadians(player.getViewYRot(partialTick));
            right = new Vec3(-Math.cos(yaw), 0, -Math.sin(yaw));
        }
        right = right.normalize();
        Vec3 up = right.cross(look).normalize();
        Vec3 center = ownFirstPerson
                ? player.getEyePosition(partialTick).add(look.scale(FIRST_PERSON_DISTANCE)).add(up.scale(-0.12))
                : Magic.shieldCenter(player, partialTick);
        return new Frame(center, look, right, up);
    }

    /**
     * A point on the shield's plane, in plane coordinates.
     */
    private static Vec3 disc(Frame frame, float x, float y) {
        return frame.right().scale(x).add(frame.up().scale(y));
    }

    private static boolean ownFirstPerson(Player player) {
        return ScarletFx.isFirstPersonViewOf(player);
    }

    private static Vector3f bezier(Vector3f a, Vector3f b, Vector3f c, float t) {
        float s = 1.0F - t;
        return new Vector3f(a).mul(s * s).add(new Vector3f(b).mul(2.0F * s * t)).add(new Vector3f(c).mul(t * t));
    }

    private static float smoothstep(float from, float to, float x) {
        float t = Ease.clamp01((x - from) / (to - from));
        return t * t * (3.0F - 2.0F * t);
    }

    private static int count(RandomSource random, float expected) {
        return (int) expected + (random.nextFloat() < expected % 1.0F ? 1 : 0);
    }

    private static Vec3 randomUnit(RandomSource random) {
        return new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).normalize();
    }

    private static float partialTick() {
        return Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
    }

    private record Frame(Vec3 center, Vec3 normal, Vec3 right, Vec3 up) {
    }

    private record Ripple(float x, float y, double start) {
    }

    private record Draw(Vector3f center, Vector3f normal, Vector3f right, Vector3f up, float presence, boolean own, List<Ripple> ripples,
                        double raisedAt, @Nullable Vector3f rightPalm, @Nullable Vector3f leftPalm, float seed, float darkness) {
    }

    private record Shard(float x, float y, Vector3f velocity, float angle, float spin, float size) {
    }

    /**
     * Where a shard has flown, relative to the camera, and the plane it now lies in as it tumbles.
     */
    private record ShardPose(float x, float y, float z, Vector3f u, Vector3f v, float size) {

        static ShardPose of(Shatter shatter, Shard shard, float t, Vec3 camera) {
            Vector3f c = shatter.center().subtract(camera).toVector3f();
            Vector3f u = shatter.right().toVector3f();
            Vector3f v = shatter.up().toVector3f();
            Vector3f n = shatter.normal().toVector3f();
            Vector3f velocity = shard.velocity();
            float travel = 10.0F * (1.0F - (float) Math.pow(0.9, t));
            float x = c.x + u.x * shard.x() + v.x * shard.y() + velocity.x * travel;
            float y = c.y + u.y * shard.x() + v.y * shard.y() + velocity.y * travel - 0.0025F * t * t;
            float z = c.z + u.z * shard.x() + v.z * shard.y() + velocity.z * travel;
            float tumble = shard.spin() * t;
            Vector3f tilted = new Vector3f(u).mul(Mth.cos(tumble)).add(new Vector3f(n).mul(Mth.sin(tumble)));
            float turn = shard.angle() + shard.spin() * t * 0.6F;
            Vector3f su = new Vector3f(tilted).mul(Mth.cos(turn)).add(new Vector3f(v).mul(Mth.sin(turn)));
            Vector3f sv = new Vector3f(v).mul(Mth.cos(turn)).sub(new Vector3f(tilted).mul(Mth.sin(turn)));
            return new ShardPose(x, y, z, su, sv, shard.size() * (1.0F - 0.4F * t / SHATTER_TICKS));
        }
    }

    private record Shatter(Vec3 center, Vec3 normal, Vec3 right, Vec3 up, double start, boolean own, Shard[] shards, float darkness) {

        static Shatter of(Frame frame, double now, boolean own, RandomSource random, float darkness) {
            Shard[] shards = new Shard[SHARDS];
            for (int i = 0; i < SHARDS; i++) {
                float reach = Magic.SHIELD_RADIUS * 0.9F * (float) Math.sqrt(random.nextFloat());
                float angle = random.nextFloat() * TAU;
                float x = Mth.cos(angle) * reach;
                float y = Mth.sin(angle) * reach;
                float out = 0.05F + random.nextFloat() * 0.07F;
                Vec3 velocity = disc(frame, Mth.cos(angle) * out, Mth.sin(angle) * out)
                        .add(frame.normal().scale(0.03 + random.nextDouble() * 0.06)).add(0, 0.02, 0);
                shards[i] = new Shard(x, y, velocity.toVector3f(), random.nextFloat() * TAU, (random.nextFloat() - 0.5F) * 0.5F,
                        CELL * (0.6F + random.nextFloat() * 0.5F));
            }
            return new Shatter(frame.center(), frame.normal(), frame.right(), frame.up(), now, own, shards, darkness);
        }
    }

    private static final class Track {
        boolean shielding;
        boolean shattered;
        double raisedAt = -1.0E9;
        double lastHit = -1.0E9;
        final List<Ripple> ripples = new ArrayList<>();
        @Nullable Hum hum;
    }

    /**
     * The shield's hum, swelling and fading with it.
     */
    private static final class Hum extends AbstractTickableSoundInstance {

        private final Player player;
        private final Track track;

        Hum(Player player, Track track, boolean own) {
            super(SoundEvents.BEACON_AMBIENT, SoundSource.PLAYERS, SoundInstance.createUnseededRandom());
            this.player = player;
            this.track = track;
            this.looping = true;
            this.delay = 0;
            this.volume = 0.001F;
            this.pitch = 1.6F;
            this.relative = own;
            if (!own) {
                follow();
            }
        }

        @Override
        public void tick() {
            if (player.isRemoved() || player.level() != world || track.shattered) {
                stop();
                return;
            }
            float presence = PoseBlends.of(player).shield;
            if (!track.shielding && presence < 0.02F) {
                stop();
                return;
            }
            volume = 0.38F * presence + 0.001F;
            pitch = 1.55F + 0.15F * presence;
            if (!relative) {
                follow();
            }
        }

        @Override
        public boolean canStartSilent() {
            return true;
        }

        private void follow() {
            x = player.getX();
            y = player.getEyeY();
            z = player.getZ();
        }
    }
}
