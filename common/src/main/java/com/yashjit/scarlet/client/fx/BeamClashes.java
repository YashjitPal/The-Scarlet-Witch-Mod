package com.yashjit.scarlet.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.yashjit.scarlet.client.render.Glow;
import com.yashjit.scarlet.client.render.GlowPass;
import com.yashjit.scarlet.client.render.PixelSprite;
import com.yashjit.scarlet.client.render.Pixels;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Clip opposed, simultaneously visible streams where they meet. Hit detection stays with each spell. */
public final class BeamClashes {
    private record Link(int caster, int target) {}
    record Ray(int caster, int target, Vec3 from, Vec3 to, Pixels.Ramp color) {
        Ray(int caster, Vec3 from, Vec3 to, Pixels.Ramp color) { this(caster,-1,from,to,color); }
    }
    private static final Map<Link, Vec3> CONTACTS = new HashMap<>();
    private BeamClashes() {}

    static Vec3 end(int caster, Vec3 otherwise) { return end(caster,-1,otherwise); }
    static Vec3 end(int caster,int target, Vec3 otherwise) { return CONTACTS.getOrDefault(new Link(caster,target),otherwise); }

    public static void submit(SubmitNodeCollector collector, PoseStack stack) {
        CONTACTS.clear();
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        double now = mc.level.getGameTime() + partial;
        Vec3 camera = mc.gameRenderer.mainCamera().position();
        List<Ray> rays = new ArrayList<>();
        WiccanRayFx.rays(mc.level, now, partial, rays);
        AgathaFx.rays(mc.level, now, partial, rays);
        for (int i = 0; i < rays.size(); i++) {
            Ray a = rays.get(i);
            for (int j = i + 1; j < rays.size(); j++) {
                Ray b = rays.get(j);
                if (a.caster == b.caster) continue;
                Link first = new Link(a.caster,a.target), second = new Link(b.caster,b.target);
                if (CONTACTS.containsKey(first) || CONTACTS.containsKey(second)) continue;
                Vec3 contact = contact(a, b);
                if (contact == null || contact.distanceToSqr(camera) > 80 * 80) continue;
                CONTACTS.put(first, contact);
                CONTACTS.put(second, contact);
                Vector3f c = contact.subtract(camera).toVector3f();
                Vector3f[] plane = Glow.planeAxes(a.to.subtract(a.from).normalize().toVector3f());
                float time = (float)(now % 24000);
                GlowPass.submitPixels(collector, stack, (pose, buffer) -> {
                    PixelSprite s = PixelSprite.inWorld(pose, c.x, c.y, c.z);
                    Wisps.orb(s, 2.6F, 1.2F, (int)time, 63, a.color);
                    for (int k = 0; k < 8; k++) {
                        float angle = k * Mth.PI / 4 + time * 0.10F;
                        float size = 0.41F + 0.14F * Mth.sin(time * 0.47F + k);
                        Vector3f arm = new Vector3f(plane[0]).mul(Mth.cos(angle)).fma(Mth.sin(angle), plane[1]);
                        Vector3f elbow = new Vector3f(c).fma(size * 0.66F, arm).fma(0.11F, plane[1]);
                        Pixels.Ramp color = (k & 1) == 0 ? a.color : b.color;
                        s.line(c, elbow, color.opaque(Pixels.PINK), 2, 1);
                        s.line(elbow, new Vector3f(c).fma(size, arm), color.opaque(Pixels.BRIGHT), 1, 1);
                    }
                    s.draw(buffer);
                });
            }
        }
    }

    private static Vec3 contact(Ray a, Ray b) {
        Vec3 u = a.to.subtract(a.from), v = b.to.subtract(b.from);
        double lenA = u.length(), lenB = v.length();
        if (lenA < 0.5 || lenB < 0.5) return null;
        u = u.scale(1 / lenA);
        v = v.scale(1 / lenB);
        if (u.dot(v) > -0.65) return null;
        // Each wavefront has travelled the same distance at the instant of contact.
        Vec3 separation = b.from.subtract(a.from), relative = u.subtract(v);
        double distance = separation.dot(relative) / relative.lengthSqr();
        if (distance < 0.35 || distance > Math.min(lenA, lenB)) return null;
        Vec3 left = a.from.add(u.scale(distance)), right = b.from.add(v.scale(distance));
        return left.distanceToSqr(right) <= 0.55 * 0.55 ? left.lerp(right, 0.5) : null;
    }
}
