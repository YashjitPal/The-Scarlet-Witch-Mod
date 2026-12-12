package com.yashjit.scarlet.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.yashjit.scarlet.client.anim.CastPoses;
import com.yashjit.scarlet.client.anim.FirstPersonGestures;
import com.yashjit.scarlet.client.costume.CostumeRendering;
import com.yashjit.scarlet.player.VisionForm;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.UvMapping;
import com.yashjit.scarlet.client.costume.FirstPersonCostume;
import com.yashjit.scarlet.client.costume.SpeedLook;
import com.mojang.math.Axis;
import com.yashjit.scarlet.client.darkhold.DarkholdBook;
import com.yashjit.scarlet.client.magic.Hands;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.player.PlayerModelType;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AvatarRenderer.class)
abstract class AvatarRendererMixin {

    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V", at = @At("TAIL"))
    private void scarlet$hideArmorUnderCostume(Avatar entity, AvatarRenderState state, float partialTicks, CallbackInfo ci) {
        CostumeRendering.hideCoveredEquipment(entity, state, partialTicks);
        if (entity.getVehicle() instanceof com.yashjit.scarlet.entity.TowerLift) state.isPassenger = false;
        CastPoses.extract(entity, state, partialTicks);
        SpeedLook.extract(entity, state, partialTicks);
    }

    @Inject(method = "setupRotations(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;FF)V",
            at = @At("TAIL"))
    private void scarlet$levitationLeanAndBob(AvatarRenderState state, PoseStack poseStack, float bodyRot, float entityScale, CallbackInfo ci) {
        CastPoses.rotate(state, poseStack);
        float stride = ((SpeedLook.Pose) state).scarlet$stride();
        if (stride > 0) poseStack.rotateDegrees(Axis.XP, -12 * stride);
    }

    /**
     * After vanilla has reset the first-person arm's pose and tilted it, just before it is submitted.
     */
    @Inject(method = "renderHand", at = @At(value = "FIELD", target = "Lnet/minecraft/client/model/geom/ModelPart;zRot:F", opcode = Opcodes.PUTFIELD,
            ordinal = 1, shift = At.Shift.AFTER))
    private void scarlet$castGestureOnFirstPersonArm(PoseStack poseStack, SubmitNodeCollector collector, int lightCoords, Identifier skinTexture,
                                                     ModelPart arm, boolean hasSleeve, CallbackInfo ci) {
        FirstPersonGestures.poseArm(((AvatarRenderer<?>) (Object) this).getModel(), arm);
    }

    @WrapWithCondition(method = "renderHand", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/SubmitNodeCollector;submitModelPart(Lnet/minecraft/client/model/geom/ModelPart;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/rendertype/RenderType;IILnet/minecraft/client/renderer/texture/UvMapping;)V"))
    private boolean scarlet$usePlayerHand(SubmitNodeCollector collector, ModelPart arm, PoseStack poses,
                                          RenderType type, int light, int overlay, UvMapping mapping) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || com.yashjit.scarlet.magic.TrialClothing.visibleOn(player)!=com.yashjit.scarlet.magic.TrialClothing.NONE) return true;
        var form = VisionForm.worn(player);
        if (form == null) return true;
        var appearance = com.yashjit.scarlet.player.VisionAppearance.of(player,form);
        float partial = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
        return com.yashjit.scarlet.player.VisionPower.human(player) && !com.yashjit.scarlet.player.VisionPhase.active(player)
                && com.yashjit.scarlet.client.fx.VisionFx.assembly(player,appearance,partial)<0;
    }

    @Inject(method = "renderHand", at = @At("TAIL"))
    private void scarlet$costumeOnFirstPersonArm(PoseStack poseStack, SubmitNodeCollector collector, int lightCoords, Identifier skinTexture,
                                                 ModelPart arm, boolean hasSleeve, CallbackInfo ci) {
        FirstPersonCostume.render((AvatarRenderer<?>) (Object) this, poseStack, collector, lightCoords, arm);
        DarkholdBook.submitCarried(((AvatarRenderer<?>) (Object) this).getModel(), arm, poseStack, collector, lightCoords);
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            Hands.recordFirstPerson(arm == ((AvatarRenderer<?>) (Object) this).getModel().rightArm, player.getSkin().model() == PlayerModelType.SLIM,
                    poseStack, arm);
        }
    }
}
