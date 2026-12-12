package com.yashjit.scarlet.client.costume;

import com.yashjit.scarlet.crown.CrownItem;
import com.yashjit.scarlet.magic.Magic;
import com.yashjit.scarlet.magic.MagicState;
import com.yashjit.scarlet.magic.Spell;
import com.yashjit.scarlet.magic.WiccanSpells;
import com.google.common.collect.MapMaker;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** The direction of the fabric at five heights, advanced once per game tick. */
public final class CloakMotion {
    static final int JOINTS = 5;
    private static final Map<Player, CloakMotion> CLOTH = new MapMaker().weakKeys().makeMap();
    private final Chain lift = new Chain(), twist = new Chain();
    private int lastTick = -1;
    private float yaw;

    private CloakMotion() {}

    public static void tick(Minecraft mc) {
        if (mc.level == null) { CLOTH.clear(); return; }
        if (mc.isPaused()) return;
        Vec3 camera = mc.gameRenderer.mainCamera().position();
        for (Player player : mc.level.players()) {
            if (!CrownItem.isWearingCrown(player) || player.distanceToSqr(camera) > 96 * 96) {
                CLOTH.remove(player);
                continue;
            }
            CLOTH.computeIfAbsent(player, key -> new CloakMotion()).advance(player);
        }
    }

    static float[] sample(Player p, float partial, boolean lateral) {
        CloakMotion motion = CLOTH.get(p);
        float[] angles = new float[JOINTS];
        if (motion != null) {
            Chain chain = lateral ? motion.twist : motion.lift;
            for (int i = 0; i < JOINTS; i++)
                angles[i] = Mth.lerp(partial, chain.previous[i], chain.angle[i]);
        }
        return angles;
    }

    private void advance(Player p) {
        if (lastTick == p.tickCount) return;
        boolean continuous = lastTick == p.tickCount - 1 && lastTick >= 0;
        float turn = continuous ? Mth.wrapDegrees(p.yBodyRot - yaw) : 0;
        lastTick = p.tickCount;
        yaw = p.yBodyRot;
        Vec3 step = p.position().subtract(p.xo, p.yo, p.zo);
        if (step.lengthSqr() > 4) step = Vec3.ZERO;
        float a = yaw * Mth.DEG_TO_RAD;
        float forward = (float)(step.z * Mth.cos(a) - step.x * Mth.sin(a));
        float cross = (float)(step.x * Mth.cos(a) + step.z * Mth.sin(a));
        MagicState magic = Magic.state(p);
        long now = p.level().getGameTime();
        float magicLift = 0;
        if (WiccanSpells.ascended(p)) {
            // A short swell, a longer fall, then two seconds of hanging quietly.
            int beat = Math.floorMod(p.tickCount + p.getId() * 17, 106);
            float breath = Mth.smoothstep(Math.clamp((beat - 20) / 17F, 0, 1))
                    * (1 - Mth.smoothstep(Math.clamp((beat - 45) / 28F, 0, 1)));
            float cast = Math.clamp(1 - (now - magic.lastCastAt()) / 18F, 0, 1);
            long ascendedAt = magic.readyAt(Spell.DEMIURGE) - Spell.DEMIURGE.cooldown();
            float entrance = Math.clamp(1 - (now - ascendedAt) / 30F, 0, 1);
            magicLift = Math.max(0.94F * breath, Math.max(0.85F * cast, 1.04F * entrance));
            if (magic.channeling()) magicLift = Math.max(0.50F, magicLift);
        }
        float drag = Math.clamp(forward * 1.75F + (float)Math.max(0, -step.y) * 0.8F, 0, 1.12F);
        float stream = Math.clamp(drag + (magic.levitating() ? 0.17F : 0), 0, 1.28F);
        lift.follow(Math.max(stream, magicLift), 0.10F, 0.61F);
        twist.follow(Math.clamp(-turn * 0.027F - cross * 1.8F, -0.78F, 0.78F), 0.13F, 0.60F);
    }

    private static final class Chain {
        final float[] angle = new float[JOINTS], previous = new float[JOINTS], velocity = new float[JOINTS];

        void follow(float target, float stiffness, float damping) {
            System.arraycopy(angle, 0, previous, 0, JOINTS);
            for (int i = 0; i < JOINTS; i++) {
                float next = i == 0 ? target : previous[i - 1] * 0.88F + target * 0.12F;
                velocity[i] = damping * velocity[i] + stiffness * (next - angle[i]);
                angle[i] += velocity[i];
            }
        }
    }
}
