package com.yashjit.scarlet.client.fx;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.yashjit.scarlet.config.ScarletClientConfig;
import com.yashjit.scarlet.network.MindspaceImpactPayload;
import com.yashjit.scarlet.player.Mindspace;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.util.ARGB;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

public final class MindspaceStorm {
    private static final int DURATION = 92;
    private static final MindspaceScenery FILTER = new MindspaceScenery("mindspace_distress");
    private static ClientLevel level;
    private static int x,z;
    private static long began;
    private static float peak;

    private MindspaceStorm() {}

    public static void receive(MindspaceImpactPayload hit) {
        var mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.level.dimension() != Mindspace.LEVEL
                || Mindspace.cell(mc.player.getX()) != hit.x() || Mindspace.cell(mc.player.getZ()) != hit.z()) return;
        float remaining = strength();
        level = mc.level;
        x = hit.x(); z = hit.z();
        began = level.getGameTime();
        peak = Math.min(1,hit.strength()+remaining*.55F);
        var p = mc.player;
        level.playLocalSound(p.getX(),p.getY()+5,p.getZ(),SoundEvents.BEACON_DEACTIVATE,SoundSource.AMBIENT,.55F,.73F,false);
        level.playLocalSound(x+36,p.getY()+15,z-24,SoundEvents.LIGHTNING_BOLT_THUNDER,SoundSource.WEATHER,
                .65F+peak*.55F,.7F,true);
    }

    public static float strength() {
        var mc = Minecraft.getInstance();
        if (level == null) return 0;
        if (level != mc.level || mc.player == null || Mindspace.cell(mc.player.getX()) != x || Mindspace.cell(mc.player.getZ()) != z) {
            level = null;
            return 0;
        }
        float age = level.getGameTime()-began;
        if (age >= DURATION || age < 0) { level = null; return 0; }
        return peak*(1-age/DURATION);
    }

    public static boolean missingFrame(int residentId) {
        float strength = strength();
        if (strength == 0 || ScarletClientConfig.get().reduceFlashing) return false;
        int age = (int)(level.getGameTime()-began);
        int phase = Math.floorMod(age+residentId*5,19);
        return phase < Math.ceil(strength*3) && age < 60;
    }

    public static void darkenSky(LevelRenderState state, float partialTick) {
        float remaining = strength();
        if (remaining <= 0) return;
        float age = level.getGameTime()-began+partialTick;
        float onset = Math.clamp(age/8F,0,1);
        float amount = Math.min(1,remaining*3)*onset*onset*(3-2*onset);
        var sky = state.skyRenderState;
        if (sky.skyColor != null) {
            sky.skyColor = ARGB.scaleRGB(sky.skyColor,1-.979F*amount,1-.958F*amount,1-.944F*amount);
            sky.rainBrightness *= 1-amount;
            sky.starBrightness *= 1-amount;
        }
        state.cloudColor = ARGB.scaleRGB(state.cloudColor,1-.96F*amount,1-.92F*amount,1-.90F*amount);
        state.cameraRenderState.fogData.color.mul(1-.978F*amount,1-.952F*amount,1-.938F*amount,1);
    }

    public static void render(RenderTarget world) {
        float strength = strength();
        if (strength > 0) {
            float age = level.getGameTime()-began+Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
            FILTER.render(world,age,0x68BDFF,strength);
        }
    }
}
