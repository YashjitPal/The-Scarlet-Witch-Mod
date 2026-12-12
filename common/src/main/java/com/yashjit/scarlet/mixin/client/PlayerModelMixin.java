package com.yashjit.scarlet.mixin.client;

import com.yashjit.scarlet.client.anim.CastPoses;
import com.yashjit.scarlet.client.costume.SpeedLook;
import com.yashjit.scarlet.client.anim.ThrownPose;
import com.yashjit.scarlet.client.hex.ResidentRenderer;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerModel.class)
abstract class PlayerModelMixin {

    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V", at = @At("TAIL"))
    private void scarlet$castPose(AvatarRenderState state, CallbackInfo ci) {
        com.yashjit.scarlet.client.costume.RioProps.poseFlower((PlayerModel) (Object) this, state);
        CastPoses.apply((PlayerModel) (Object) this, state);
        SpeedLook.pose((PlayerModel) (Object) this, state);
        ResidentRenderer.gesture((PlayerModel) (Object) this, state);
        ThrownPose.limbs((PlayerModel) (Object) this, state);
    }
}
