package com.yashjit.scarlet.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.yashjit.scarlet.client.dev.Showcase;
import com.yashjit.scarlet.client.magic.MindControlClient;
import net.minecraft.client.renderer.extract.LevelExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Vanilla never draws your own player unless the camera is that player. The development showcase moves the camera
 * freely around you, and inside a mind you hold you look back at your own body standing there, so it is drawn anyway.
 */
@Mixin(LevelExtractor.class)
abstract class LevelExtractorMixin {
    @org.spongepowered.asm.mixin.Shadow @org.spongepowered.asm.mixin.Final
    private net.minecraft.client.renderer.state.level.LevelRenderState levelRenderState;

    @org.spongepowered.asm.mixin.injection.Inject(method="extract",at=@At("TAIL"))
    private void scarlet$mindspaceSky(net.minecraft.client.DeltaTracker delta, net.minecraft.client.Camera camera,
            float partialTick, org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        com.yashjit.scarlet.client.fx.MindspaceStorm.darkenSky(levelRenderState,partialTick);
    }

    @org.spongepowered.asm.mixin.injection.Inject(method="getViewBlockingState",at=@At("HEAD"),cancellable=true)
    private static void scarlet$phaseView(net.minecraft.client.player.LocalPlayer p,net.minecraft.client.renderer.culling.Frustum frustum,
            org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<net.minecraft.world.level.block.state.BlockState> ci) {
        if (com.yashjit.scarlet.player.VisionPhase.allows(p,net.minecraft.core.BlockPos.containing(p.getEyePosition()))) ci.setReturnValue(null);
    }

    @ModifyExpressionValue(method = "extractVisibleEntities", at = @At(value = "CONSTANT", args = "classValue=net/minecraft/client/player/LocalPlayer"))
    private boolean scarlet$drawLocalPlayerForShowcase(boolean isLocalPlayer) {
        return isLocalPlayer && !Showcase.isFreeCameraActive() && !MindControlClient.inside();
    }
}
