package com.yashjit.scarlet.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.yashjit.scarlet.client.magic.Hands;
import com.yashjit.scarlet.client.magic.MagicLayer;
import com.yashjit.scarlet.client.anim.CastGestures;
import com.yashjit.scarlet.client.render.Glow;
import com.yashjit.scarlet.client.render.GlowPass;
import com.yashjit.scarlet.client.render.PixelRibbon;
import com.yashjit.scarlet.client.render.PixelSprite;
import com.yashjit.scarlet.player.VisionAppearance;
import com.yashjit.scarlet.player.VisionForm;
import com.yashjit.scarlet.network.VisionPulsePayload;
import com.yashjit.scarlet.network.VisionPulsePayload.Kind;
import java.util.LinkedHashMap;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.BlockPos;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public final class VisionFx {
    private record Key(int caster, Kind kind, int shot) {}
    private record Emission(VisionPulsePayload packet, Vec3 origin, double start, double update, double life) {}
    private static final LinkedHashMap<Key, Emission> ACTIVE = new LinkedHashMap<>();

    private VisionFx() {}

    public static void clear() { ACTIVE.clear(); }

    /** Fraction of the mechanical suit seated on the wearer, or -1 outside a change. */
    public static float assembly(Player wearer, VisionAppearance appearance, float partial) {
        for (Kind kind : SUIT_PULSES) {
            var e = ACTIVE.get(new Key(wearer.getId(), kind, 0));
            if (e == null || e.packet.color() != appearance.outfit().color) continue;
            double age = wearer.level().getGameTime() + partial - e.start;
            if (age >= 0 && age < e.life)
                return (float)(kind == Kind.SYNTHETIC ? age / e.life : 1 - age / e.life);
        }
        return -1;
    }

    private static final Kind[] SUIT_PULSES = {Kind.HUMAN, Kind.SYNTHETIC};

    public static boolean visiblePulse(Player player, Kind kind) {
        long now = player.level().getGameTime();
        return ACTIVE.values().stream().anyMatch(e -> e.packet.caster() == player.getId()
                && e.packet.kind() == kind && now - e.update < e.life);
    }

    public static void optics(GuiGraphicsExtractor g, Minecraft mc) {
        if (mc.player == null || mc.level == null || mc.gui.hud.isHidden() || mc.gui.screen() != null
                || !ScarletFx.isFirstPersonViewOf(mc.player)) return;
        var form = VisionForm.worn(mc.player);
        if (form == null) return;
        int rgb = VisionAppearance.of(mc.player, form).outfit().color;
        int light = mc.level.getMaxLocalRawBrightness(BlockPos.containing(mc.player.getEyePosition()));
        if (light < 8) {
            int col = Glow.withAlpha(rgb, 0.3F + (8-light)*0.065F);
            int x = 9, y = g.guiHeight()/2;
            g.fill(x,y-1,x+2,y+2,col);
            g.fill(x+2,y-3,x+5,y-1,col);
            g.fill(x+2,y+2,x+5,y+4,col);
            g.fill(x+5,y-4,x+10,y-3,col);
            g.fill(x+5,y+4,x+10,y+5,col);
            g.fill(x+6,y-1,x+9,y+2,col);
            g.fill(x+10,y-3,x+13,y-1,col);
            g.fill(x+10,y+2,x+13,y+4,col);
            g.fill(x+13,y-1,x+15,y+2,col);
        }
        double now = mc.level.getGameTime() + mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        for (var e : ACTIVE.values()) {
            Kind kind = e.packet.kind();
            if (e.packet.caster() != mc.player.getId() || e.packet.color() != rgb
                    || kind != Kind.PHASE && kind != Kind.HUMAN && kind != Kind.SYNTHETIC && kind != Kind.REPAIR) continue;
            float t = (float)((now-e.update)/e.life);
            if (t < 0 || t >= 1) continue;
            int color = Glow.withAlpha(rgb, (float)Math.sin(t*Math.PI)*0.85F);
            for (int side = 0; side < 2; side++) {
                int edge = 7;
                int y = g.guiHeight()/2;
                if (kind == Kind.REPAIR) {
                    edge += 20;
                    int x = side == 0 ? edge : g.guiWidth()-edge;
                    g.fill(x-3,y,x+4,y+1,color);
                    g.fill(x,y-3,x+1,y+4,color);
                } else {
                    boolean phase = kind == Kind.PHASE;
                    if (phase) edge += (int)(18*(1-t)*(1-t));
                    else y = (int)(g.guiHeight()*(0.14+0.72*(kind == Kind.HUMAN ? t : 1-t)));
                    for (int i = 0; i < 3; i++) {
                        int x = side == 0 ? edge+i*2 : g.guiWidth()-edge-i*2-3;
                        g.fill(x,y-i*4-2,x+3,y-i*4,color);
                        g.fill(x,y+i*4,x+3,y+i*4+2,color);
                    }
                }
            }
        }
    }

    public static void receive(VisionPulsePayload packet) {
        var mc = Minecraft.getInstance();
        if (mc.level == null) return;
        double now = mc.level.getGameTime() + mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        boolean suit = packet.kind() == Kind.HUMAN || packet.kind() == Kind.SYNTHETIC;
        if (suit) for (Kind kind : SUIT_PULSES) ACTIVE.remove(new Key(packet.caster(), kind, 0));
        var key = new Key(packet.caster(), packet.kind(), suit || packet.kind() == Kind.HOVER ? 0 : packet.shot());
        if (packet.kind() == Kind.LAND) ACTIVE.remove(new Key(packet.caster(), Kind.HOVER, 0));
        var old = ACTIVE.get(key);
        boolean continues = old != null && now - old.update < 5;
        if (!continues && packet.kind() == Kind.BLAST && mc.level.getEntity(packet.caster()) instanceof Player caster) {
            CastGestures.visionBlast(caster, caster.getMainArm(), now, packet.color());
        }
        double life = switch (packet.kind()) {
            case BEAM -> 4;
            case STRIKE -> 9;
            case BLAST -> packet.impact() ? 8 : 2;
            case PHASE -> 16;
            case DENSITY -> 15;
            case GUARD -> 60;
            case STASIS -> packet.impact() ? 60 : 16;
            case REFRACT -> 10;
            case SURGE -> 7;
            case HUMAN, SYNTHETIC -> 20;
            case LIFT, LAND, REPAIR -> 16;
            case HOVER -> 20;
        };
        if (old == null && ACTIVE.size() >= 192) ACTIVE.pollFirstEntry();
        ACTIVE.put(key, new Emission(packet, continues ? old.origin : packet.from(), continues ? old.start : now, now, life));
    }

    public static void submit(SubmitNodeCollector collector, PoseStack stack) {
        var mc = Minecraft.getInstance();
        if (mc.level == null || ACTIVE.isEmpty()) return;
        float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        double now = mc.level.getGameTime() + partial;
        Vec3 camera = mc.gameRenderer.mainCamera().position();
        ACTIVE.values().removeIf(e -> now - e.update >= e.life || now < e.start - 1);
        for (var e : ACTIVE.values()) {
            var p = e.packet;
            Player actor = mc.level.getEntity(p.caster()) instanceof Player player ? player : null;
            if (actor != null && actor.isInvisibleTo(mc.player)) continue;
            if (Math.min(p.from().distanceToSqr(camera), p.to().distanceToSqr(camera)) > 112*112) continue;
            float age = (float)Math.max(0, now - e.update);
            float elapsed = (float)Math.max(0, now - e.start);
            float t = (float)Math.min(1, age / e.life);
            Vec3 from = p.from().subtract(camera), to = p.to().subtract(camera);
            int rgb = p.color();
            if (p.kind() == Kind.BEAM) {
                Vec3 look = p.to().subtract(p.from()).normalize();
                boolean ownEyes = actor != null && ScarletFx.isFirstPersonViewOf(actor);
                var view = mc.gameRenderer.mainCamera();
                float depth = to.toVector3f().dot(view.forwardVector());
                float beamScale;
                Vec3 start;
                if (ownEyes) {
                    if (depth < Camera.PROJECTION_Z_NEAR) continue;
                    // Place the brow just beyond the upper edge of the current field of view.
                    float browHeight = 0.19F;
                    float browDepth = browHeight / (1.03F * (float)Math.tan(Math.toRadians(view.getFov()) * 0.5));
                    beamScale = Math.min(1F, depth * 0.5F / browDepth);
                    start = new Vec3(new Vector3f(view.forwardVector()).mul(browDepth)
                            .fma(browHeight, view.upVector()).mul(beamScale));
                } else {
                    Vec3 socket = actor == null ? from : actor.getEyePosition(partial).subtract(camera);
                    Vec3 up = new Vec3(0, 1, 0).subtract(look.scale(look.y)).normalize();
                    start = socket.add(look.scale(0.26)).add(up.scale(0.13));
                    beamScale = 1F;
                }
                float contactScale = ownEyes ? Math.min(1F, depth / 7F) : 1F;
                float alpha = Math.min(1, (1-t)*2);
                GlowPass.submitPixels(collector, stack, (pose, b) -> {
                    beam(b, pose, start, to, rgb, elapsed, alpha, beamScale);
                    if (!ownEyes) lens(b, pose, start, rgb, 0.030F, alpha);
                    if (p.impact()) strike(b, pose, to, look, rgb, (elapsed % 7)/7, alpha, contactScale);
                });
                GlowPass.submit(collector, stack, (pose, b) -> {
                    var axes = Glow.billboard(pose);
                    Glow.ribbon(b, pose, axes, new Vector3f[]{start.toVector3f(), to.toVector3f()},
                            new float[]{0.13F * beamScale, 0.12F * beamScale},
                            new int[]{Glow.withAlpha(rgb, alpha*0.34F), Glow.withAlpha(rgb, alpha*0.27F)});
                    if (!ownEyes) bloom(b, pose, start, rgb, 0.19F, alpha);
                    if (p.impact()) bloom(b, pose, to, rgb, 0.32F * contactScale, alpha);
                });
            } else if (p.kind() == Kind.BLAST) {
                Vec3 dir = to.subtract(from).normalize();
                if (dir.lengthSqr() < 0.5) dir = p.to().subtract(e.origin).normalize();
                Vec3 direction = dir;
                Vec3 head = from.lerp(to, Math.min(1, age));
                double flown = head.add(camera).distanceTo(e.origin);
                if (actor != null && flown < 3 && actor.getEyePosition(partial).distanceToSqr(e.origin) < 4) {
                    var hand = ScarletFx.isFirstPersonViewOf(actor) ? Hands.raisedPalm(actor, actor.getMainArm(), partial)
                            : Hands.palm(actor, actor.getMainArm());
                    head = head.add(hand.subtract(e.origin).scale(1 - flown / 3));
                }
                Vec3 center = head;
                boolean impact = p.impact() && age >= 1;
                if (center.lengthSqr() < 0.32) continue;
                GlowPass.submitPixels(collector, stack, (pose, b) -> {
                    if (!impact) dart(b, pose, center, direction, rgb, flown);
                    else strike(b, pose, to, direction, rgb, (age-1)/7, 1-t*t, 1);
                });
                GlowPass.submit(collector, stack, (pose, b) -> bloom(b, pose, center, rgb,
                        impact ? 0.45F*(1-t)+0.12F : 0.23F, 1-t*t));
            } else if (p.kind() == Kind.HUMAN || p.kind() == Kind.SYNTHETIC) {
                // The articulated suit follows the posed model, including the first-person sleeve.
                continue;
            } else if (p.kind()==Kind.STASIS && p.impact()) {
                var captive=mc.level.getEntity(p.shot());
                if (captive==null || !captive.isAlive() || captive.isInvisibleTo(mc.player)) continue;
                var base=captive.getPosition(partial).subtract(camera);
                GlowPass.submitPixels(collector,stack,(pose,b) -> VisionBodyFx.lattice(b,pose,base,captive.getBbWidth(),captive.getBbHeight(),rgb,t));
            } else if (p.kind() == Kind.STRIKE || p.kind()==Kind.REFRACT) {
                Vec3 normal = to.subtract(from).normalize();
                GlowPass.submitPixels(collector, stack, (pose, b) -> VisionBodyFx.punch(b, pose, to, normal, rgb, t));
            } else {
                boolean follows = actor != null && p.kind()!=Kind.DENSITY;
                Vec3 feet = follows ? actor.getPosition(partial).subtract(camera) : to;
                double yaw = actor == null ? 0 : Math.toRadians(actor.yBodyRot);
                double height = actor == null ? 1.8 : actor.getBbHeight();
                boolean firstPerson = actor != null && ScarletFx.isFirstPersonViewOf(actor);
                if (p.kind() == Kind.HOVER) {
                    var form = actor == null ? null : VisionForm.worn(actor);
                    if (form == null || firstPerson || actor.onGround() || !actor.isAlive()
                            || VisionAppearance.of(actor, form).outfit().color != rgb) continue;
                    Vec3 motion = actor.position().subtract(actor.getPosition(0));
                    GlowPass.submitPixels(collector, stack, (pose, b) ->
                            VisionBodyFx.hover(b, pose, feet, yaw, motion, rgb, (now % 480), Math.min(1, (1-t)*5)));
                    continue;
                }
                GlowPass.submitPixels(collector, stack, (pose, b) -> {
                    switch (p.kind()) {
                        case GUARD -> {
                            if (actor!=null && VisionForm.worn(actor)!=null) VisionBodyFx.prism(b,pose,feet,height,rgb,t,firstPerson);
                        }
                        case SURGE -> {
                            if (!firstPerson && actor!=null) VisionBodyFx.trail(b,pose,from,feet,yaw,rgb,t);
                        }
                        case STASIS -> VisionBodyFx.lattice(b,pose,to,1.7,1,rgb,t);
                        case PHASE -> {
                            if (!firstPerson) {
                                VisionBodyFx.phase(b, pose, from, feet, yaw, height, rgb, t);
                                scan(b, pose, feet, yaw, height, rgb, t, true);
                            }
                        }
                        case DENSITY -> VisionBodyFx.density(b,pose,to,rgb,t);
                        case LIFT, LAND -> VisionBodyFx.flightPulse(b, pose, to, rgb, t, p.kind() == Kind.LAND);
                        case REPAIR -> {
                            if (!firstPerson) VisionBodyFx.repair(b, pose, feet, yaw, height, rgb, t);
                        }
                        default -> { }
                    }
                });
            }
        }
    }

    private static void beam(VertexConsumer b, PoseStack.Pose pose, Vec3 start, Vec3 end, int rgb, float elapsed, float alpha,
                             float scale) {
        double length = start.distanceTo(end);
        if (length < 0.08) return;
        var strip = new PixelRibbon(pose, 0.032F * scale);
        int rows = Math.clamp((int)Math.ceil(length / 0.14), 2, 300);
        for (int i = 0; i <= rows; i++) strip.add(start.lerp(end, (double)i/rows).toVector3f());
        int rim = Glow.withAlpha(Glow.mix(rgb, 0x302136, 0.55F), alpha);
        int color = Glow.withAlpha(rgb, alpha), white = Glow.withAlpha(Glow.mix(rgb, 0xFFFFFF, 0.86F), alpha);
        for (int i = 0; i < rows; i++) {
            strip.cell(b, i, -2, rim);
            strip.cell(b, i, -1, color);
            strip.cell(b, i, 0, white);
            strip.cell(b, i, 1, color);
            if (Math.floorMod(i - (int)(elapsed*2), 13) < 4) strip.cell(b, i, 2, rim);
        }
    }

    private static void lens(VertexConsumer b, PoseStack.Pose pose, Vec3 at, int rgb, float size, float alpha) {
        var s = new PixelSprite(pose, (float)at.x, (float)at.y, (float)at.z, size);
        for (int x=-3; x<=3; x++) for (int y=-3; y<=3; y++) {
            int d = Math.abs(x) + Math.abs(y);
            if (d > 3) continue;
            int color = d == 3 ? Glow.mix(rgb, 0x49354A, 0.4F) : d < 2 ? Glow.mix(rgb, 0xFFFFFF, 0.84F) : rgb;
            s.cell(x, y, Glow.withAlpha(color, alpha), 0);
        }
        s.draw(b);
    }

    public static SubmitNodeCollector.CustomGeometryRenderer palm(boolean right, boolean slim, float intensity, int color) {
        double axisX = (right ? -1 : 1) * (slim ? 0.5 : 1.0) / 16.0;
        Vec3 center = new Vec3(axisX, MagicLayer.PALM_Y + 0.07, -0.09);
        return (pose, buffer) -> lens(buffer, pose, center, color, 0.022F + 0.026F * intensity, intensity);
    }

    private static void dart(VertexConsumer b, PoseStack.Pose pose, Vec3 head, Vec3 dir, int rgb, double flown) {
        double tail = Math.min(1.55, flown);
        var ribbon = new PixelRibbon(pose, 0.036F);
        for (int i = 0; i <= 20; i++) ribbon.add(head.subtract(dir.scale(tail*i/20)).toVector3f());
        for (int row = 0; row < 20; row++) {
            int width = row < 5 ? 2 + row : row < 10 ? 6 - (row-5) : row < 16 ? 2 : 1;
            for (int col = -width; col < width; col++) {
                boolean edge = col == -width || col == width-1;
                int color = edge ? Glow.mix(rgb, 0x243042, 0.53F) : col < -1 ? rgb : Glow.mix(rgb, 0xFFFFFF, 0.78F);
                ribbon.cell(b, row, col, Glow.withAlpha(color, 1F-row*0.036F));
            }
        }
        lens(b, pose, head.subtract(dir.scale(tail*0.21)), rgb, 0.043F, 1);
    }

    private static void strike(VertexConsumer b, PoseStack.Pose pose, Vec3 end, Vec3 direction, int rgb, float t, float alpha, float scale) {
        if (direction.lengthSqr() < 0.5) return;
        Vec3 hub = end.subtract(direction.scale(0.065 * scale));
        var s = scale < 1 ? new PixelSprite(pose, (float)hub.x,(float)hub.y,(float)hub.z, 0.0625F * scale)
                : PixelSprite.inWorld(pose, (float)hub.x,(float)hub.y,(float)hub.z);
        var axes = Glow.planeAxes(direction.toVector3f());
        int rays = ScarletFx.density() < 0.5 ? 6 : 10;
        for (int i = 0; i < rays; i++) {
            double a = i * Math.PI*2 / rays;
            Vec3 spoke = new Vec3(new Vector3f(axes[0]).mul((float)Math.cos(a)).fma((float)Math.sin(a), axes[1]));
            double reach = scale * (0.22 + 0.46*t) * (i%2 == 0 ? 1 : 0.68);
            Vec3 root = hub.subtract(direction.scale((0.08 + t*0.16)*scale)).add(spoke.scale(reach*0.55));
            Vec3 tip = root.add(spoke.scale(reach*0.45)).subtract(direction.scale(t*0.18*scale));
            s.line(root.toVector3f(), tip.toVector3f(), Glow.withAlpha(i%3 == 0 ? Glow.mix(rgb, 0xFFFFFF, 0.68F) : rgb, alpha), 1, 1);
        }
        s.draw(b);
        lens(b, pose, hub, rgb, 0.041F*(1.3F-t*0.6F)*scale, alpha);
    }

    private static void bloom(VertexConsumer b, PoseStack.Pose pose, Vec3 at, int rgb, float size, float alpha) {
        if (at.lengthSqr() > 0.3) Glow.spark(b, pose, Glow.billboard(pose), (float)at.x,(float)at.y,(float)at.z,
                size, Glow.mix(rgb, 0xFFFFFF, 0.72F), rgb, alpha*0.62F);
    }

    // Cross-sections follow the dimensions of the block head, chest, and legs.
    private static void scan(VertexConsumer b, PoseStack.Pose pose, Vec3 feet, double yaw, double height,
                             int rgb, float t, boolean downward) {
        Vec3 mid = feet.add(0, height*0.5, 0);
        var sprite = PixelSprite.inWorld(pose, (float)mid.x,(float)mid.y,(float)mid.z);
        if (downward) {
            // A few disconnected upright edges persist where the head, shoulders and feet used to be.
            for (int section = 0; section < 3; section++) {
                double low = section == 0 ? 0.02 : section == 1 ? 0.39 : 0.77;
                double high = section == 0 ? 0.38 : section == 1 ? 0.75 : 0.99;
                double w = section == 1 ? 0.49 : 0.25, d = section == 2 ? 0.26 : 0.16;
                for (int side = 0; side < 4; side++) {
                    Vec3 top = corner(feet.add(0, height*high, 0), yaw, w, d, side);
                    Vec3 bottom = corner(feet.add(0, height*low, 0), yaw, w, d, side);
                    int faint = Glow.withAlpha(rgb, 0.62F*(1-t)*(1-t));
                    sprite.line(bottom.toVector3f(), bottom.lerp(top, 1-t).toVector3f(), faint, 0, 1);
                    Vec3 next = corner(feet.add(0, height*high, 0), yaw, w, d, (side+1)%4);
                    sprite.line(top.toVector3f(), top.lerp(next, (1-t)*0.7).toVector3f(), faint, 0, 1);
                }
            }
        }
        for (int j = 0; j < 9; j++) {
            double y = t - j * 0.084;
            if (y < 0 || y > 1) continue;
            if (downward) y = 1-y;
            double w = y > 0.76 ? 0.29 : y > 0.39 ? 0.53 : 0.27;
            double d = y > 0.76 ? 0.29 : 0.17;
            int color = Glow.withAlpha(j == 0 ? Glow.mix(rgb, 0xFFFFFF, 0.75F) : rgb, (float)((1-j*0.08)*(1-0.6*t*t)));
            Vec3 center = feet.add(0, y*height+0.03, 0);
            for (int side = 0; side < 4; side++) {
                Vec3 a = corner(center, yaw, w, d, side), z = corner(center, yaw, w, d, (side+1)%4);
                if (j == 0) sprite.line(a.toVector3f(), z.toVector3f(), color, 3, 1);
                else sprite.line(a.toVector3f(), a.lerp(z, (j%3+1)*0.18).toVector3f(), color, 1, 1);
            }
        }
        sprite.draw(b);
    }

    private static Vec3 corner(Vec3 at, double yaw, double w, double d, int i) {
        double x = i == 0 || i == 3 ? -w : w, z = i < 2 ? -d : d;
        return at.add(x*Math.cos(yaw)-z*Math.sin(yaw), 0, x*Math.sin(yaw)+z*Math.cos(yaw));
    }

}
