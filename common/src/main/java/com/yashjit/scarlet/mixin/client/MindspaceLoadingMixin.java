package com.yashjit.scarlet.mixin.client;

import com.yashjit.scarlet.client.fx.MindspacePassage;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelLoadingScreen.class)
abstract class MindspaceLoadingMixin {
    @Inject(method = "extractBackground", at = @At("HEAD"), cancellable = true)
    private void scarlet$coverTerrain(GuiGraphicsExtractor g, int mx, int my, float partial, CallbackInfo ci) {
        if (MindspacePassage.loading()) ci.cancel();
    }
    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
    private void scarlet$travel(GuiGraphicsExtractor g, int mx, int my, float partial, CallbackInfo ci) {
        if (!MindspacePassage.loading()) return;
        MindspacePassage.draw(g);
        ci.cancel();
    }
}
