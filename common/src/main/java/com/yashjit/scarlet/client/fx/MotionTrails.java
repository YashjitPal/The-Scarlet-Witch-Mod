package com.yashjit.scarlet.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.yashjit.scarlet.client.magic.TelekinesisClient;
import com.yashjit.scarlet.client.render.Glow;
import com.yashjit.scarlet.client.render.GlowPass;
import com.yashjit.scarlet.client.render.PixelSprite;
import com.yashjit.scarlet.client.render.Pixels;
import com.yashjit.scarlet.magic.Magic;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Short paths sampled in world space. A sharp turn leaves the old curve hanging in the air. */
public final class MotionTrails {
    private record Key(int entity, boolean flying) {}
    private record Sample(Vec3 left, Vec3 right, long tick) {}
    private static final class Trail {
        final ArrayDeque<Sample> samples = new ArrayDeque<>();
        Pixels.Ramp ramp;
    }
    private static final int LIFE = 12;
    private static final Map<Key, Trail> PATHS = new HashMap<>();
    private static ClientLevel world;
    private MotionTrails() {}

    public static void tick(Minecraft mc) {
        if (world != mc.level) {
            PATHS.clear();
            world = mc.level;
        }
        if (world == null || mc.isPaused()) return;
        long now = world.getGameTime();
        PATHS.entrySet().removeIf(e -> {
            e.getValue().samples.removeIf(s -> now - s.tick > LIFE);
            Entity entity = world.getEntity(e.getKey().entity);
            return entity == null || entity.isInvisible() || e.getValue().samples.isEmpty();
        });
        Vec3 eye = mc.gameRenderer.mainCamera().position();
        for (Player p : world.players()) {
            if (!p.isInvisible() && p.distanceToSqr(eye) < 72 * 72 && Magic.state(p).levitating())
                sample(p, Pixels.Ramp.ofCaster(p), true, now);
        }
        for (var entry : TelekinesisClient.held().int2IntEntrySet()) {
            Entity e = world.getEntity(entry.getIntValue()), caster = world.getEntity(entry.getIntKey());
            if (e != null && caster != null && !caster.isInvisible() && !e.isInvisible() && e.distanceToSqr(eye) < 72 * 72)
                sample(e, Pixels.Ramp.ofCaster(caster), false, now);
        }
    }

    private static void sample(Entity e, Pixels.Ramp ramp, boolean flying, long now) {
        Vec3 movement = e.position().subtract(e.xo, e.yo, e.zo);
        if (movement.lengthSqr() < 0.004 || movement.lengthSqr() > 16) return;
        float yaw = (float) Math.toRadians(e instanceof Player p ? p.yBodyRot : e.getYRot());
        double width = flying ? 0.31 : e.getBbWidth() * 0.42;
        Vec3 center = e.position().add(0, e.getBbHeight() * (flying ? 0.38 : 0.50), 0);
        Vec3 wing = new Vec3(Mth.cos(yaw) * width, 0.065 * Mth.sin(e.tickCount * 0.42F), Mth.sin(yaw) * width);
        Trail trail = PATHS.computeIfAbsent(new Key(e.getId(), flying), unused -> new Trail());
        Sample last = trail.samples.peekLast();
        if (last != null && (last.left.distanceToSqr(center.add(wing)) > 16 || now - last.tick > 2 || trail.ramp != ramp)) trail.samples.clear();
        trail.ramp = ramp;
        if (last == null || last.tick != now) trail.samples.addLast(new Sample(center.add(wing), center.subtract(wing), now));
    }

    public static void submit(SubmitNodeCollector collector, PoseStack stack) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.level != world || PATHS.isEmpty()) return;
        Vec3 camera = mc.gameRenderer.mainCamera().position();
        float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        double now = world.getGameTime() + partial;
        PATHS.values().forEach(trail -> {
            if (trail.samples.size() < 2) return;
            Sample[] samples = trail.samples.toArray(Sample[]::new);
            Pixels.Ramp ramp = trail.ramp;
            GlowPass.submitPixels(collector, stack, (pose, buffer) -> {
                Vector3f anchor = samples[0].left.subtract(camera).toVector3f();
                PixelSprite sprite = PixelSprite.inWorld(pose, anchor.x, anchor.y, anchor.z);
                for (int i = 1; i < samples.length; i++) {
                    Sample older = samples[i - 1], newer = samples[i];
                    float heat = Math.clamp(1F - (float)(now - newer.tick) / LIFE, 0, 1);
                    float head = Math.clamp((float)(now - newer.tick), 0, 1);
                    for (int side = 0; side < 2; side++) {
                        Vec3 a = side == 0 ? older.left : older.right, b = side == 0 ? newer.left : newer.right;
                        Vector3f from = a.subtract(camera).toVector3f(), to = a.lerp(b, head).subtract(camera).toVector3f();
                        sprite.line(from, to, Glow.withAlpha(ramp.color(Pixels.CRIMSON), 0.54F * heat), 1, heat > 0.5F ? 3 : 1);
                        sprite.line(from, to, Glow.withAlpha(ramp.color(heat > 0.72F ? Pixels.PINK : Pixels.BRIGHT), heat), 2, 1);
                    }
                }
                sprite.draw(buffer);
            });
        });
    }
}
