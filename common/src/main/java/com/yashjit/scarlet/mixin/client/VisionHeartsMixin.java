package com.yashjit.scarlet.mixin.client;

import com.yashjit.scarlet.client.render.Glow;
import com.yashjit.scarlet.player.VisionAppearance;
import com.yashjit.scarlet.player.VisionForm;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Hud.class)
abstract class VisionHeartsMixin {
    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
    private void scarlet$mindspaceHud(GuiGraphicsExtractor g, net.minecraft.client.DeltaTracker delta, CallbackInfo ci) {
        if (!com.yashjit.scarlet.client.fx.MindspacePassage.active()) return;
        var mc = net.minecraft.client.Minecraft.getInstance();
        mc.gameRenderer.gameRenderState().guiRenderState.isHudHidden = true;
        if (mc.gui.screen() == null) com.yashjit.scarlet.client.fx.MindspacePassage.draw(g);
        ci.cancel();
    }
    @Inject(method = "extractHearts", at = @At("RETURN"))
    private void scarlet$markSuitHearts(GuiGraphicsExtractor g, Player player, int left, int baseY, int rowHeight,
                                        int lifted, float maxHealth, int health, int oldHealth, int absorption,
                                        boolean blink, CallbackInfo ci) {
        var form = VisionForm.worn(player);
        if (form == null) return;
        var outfit = VisionAppearance.of(player, form).outfit();
        int total = (int)Math.ceil(player.getMaxHealth()/2);
        int first = Math.max(0, total - outfit.bonusHealth/2);
        for (int slot = first; slot < total; slot++) {
            int x = left + (slot%10)*8 + 2;
            int y = baseY - (slot/10)*rowHeight + 8;
            g.fill(x,y,x+5,y+1,Glow.withAlpha(Glow.mix(outfit.color,0x162634,0.54F),0.98F));
            int halves = Math.clamp(health-slot*2,0,2);
            if (halves > 0) g.fill(x,y,x+halves*2,y+1,0xFF000000 | outfit.color);
        }
    }
}
