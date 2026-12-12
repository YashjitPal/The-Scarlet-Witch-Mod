package com.yashjit.scarlet.mixin.client;

import com.llamalad7.mixinextras.sugar.Local;
import com.yashjit.scarlet.client.entity.CarPicking;
import com.yashjit.scarlet.client.hex.HomePlacement;
import com.yashjit.scarlet.client.magic.CastInput;
import com.yashjit.scarlet.client.magic.MindControlClient;
import com.yashjit.scarlet.client.magic.TelekinesisClient;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import com.yashjit.scarlet.magic.Magic;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
abstract class MinecraftMixin {

    @Inject(method = "updateLevelInEngines(Lnet/minecraft/client/multiplayer/ClientLevel;Z)V", at = @At("HEAD"))
    private void scarlet$clearWorldEffects(net.minecraft.client.multiplayer.ClientLevel level, boolean stopSounds, CallbackInfo ci) {
        com.yashjit.scarlet.client.fx.ScarletFx.clearWorldEffects();
    }

    @com.llamalad7.mixinextras.injector.v2.WrapWithCondition(method = "updateLevelInEngines(Lnet/minecraft/client/multiplayer/ClientLevel;Z)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/extract/LevelExtractor;setLevel(Lnet/minecraft/client/multiplayer/ClientLevel;)V"))
    private boolean scarlet$keepPreparedTerrain(net.minecraft.client.renderer.extract.LevelExtractor extractor,
            net.minecraft.client.multiplayer.ClientLevel level) {
        return !com.yashjit.scarlet.client.entity.RoadPortalView.alreadyPrepared(level);
    }

    @Inject(method = "disconnect(Lnet/minecraft/client/gui/screens/Screen;ZZ)V", at = @At("RETURN"))
    private void scarlet$leaveHexLevel(net.minecraft.client.gui.screens.Screen screen, boolean transferring, boolean stopSounds, CallbackInfo ci) {
        com.yashjit.scarlet.client.entity.RoadPortalView.close();
        com.yashjit.scarlet.client.hex.HexClient.leaveLevel();
    }

    /**
     * Inside a mind you hold, your own body uses nothing around it; held yourself, a click only fights it.
     */
    @Inject(method = "startUseItem", at = @At("HEAD"), cancellable = true)
    private void scarlet$noUseWhileElsewhere(CallbackInfo ci) {
        Minecraft minecraft = (Minecraft) (Object) this;
        if (MindControlClient.inside() || MindControlClient.held() || HomePlacement.use(minecraft)) {
            ci.cancel();
        } else if (CastInput.claimsClick(minecraft)) {
            CastInput.tryCast(minecraft);
            ci.cancel();
        }
    }

    /**
     * Right before vanilla checks whether a hand holds something it could use: by then the main hand has had its
     * chance to interact with the block or entity under the crosshair, and the off hand has not been tried yet.
     */
    @Inject(method = "startUseItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;isEmpty()Z", ordinal = 1), cancellable = true)
    private void scarlet$castWithMainHand(CallbackInfo ci, @Local InteractionHand hand) {
        Minecraft minecraft = (Minecraft)(Object)this;
        if (hand == InteractionHand.MAIN_HAND && com.yashjit.scarlet.client.magic.VisionPanel.use(minecraft)) {
            ci.cancel();
            return;
        }
        if (hand == InteractionHand.MAIN_HAND && minecraft.player != null && Magic.hasCastingHand(minecraft.player) && CastInput.tryCast(minecraft)) {
            ci.cancel();
        }
    }

    /**
     * Attacking while you hold something with Telekinesis throws it; inside a mind you hold, what you hold strikes;
     * held yourself, nothing happens.
     */
    @Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
    private void scarlet$throwWhatYouHold(CallbackInfoReturnable<Boolean> cir) {
        if (MindControlClient.held() || HomePlacement.attack((Minecraft) (Object) this)) {
            cir.setReturnValue(false);
        } else if (MindControlClient.attack() || TelekinesisClient.attack()) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "continueAttack", at = @At("HEAD"), cancellable = true)
    private void scarlet$noBreakingWhileHolding(boolean attacking, CallbackInfo ci) {
        if (TelekinesisClient.channeling() || MindControlClient.inside() || MindControlClient.held() || HomePlacement.holdsClick()) {
            ci.cancel();
        }
    }

    @Inject(method = "pick", at = @At("TAIL"))
    private void scarlet$pickCarsWhole(float partialTick, CallbackInfo ci) {
        CarPicking.pick((Minecraft) (Object) this, partialTick);
    }
}
