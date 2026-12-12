package com.yashjit.scarlet.mixin.client;

import com.yashjit.scarlet.client.costume.RioProps;
import net.minecraft.client.player.FirstPersonHandsAndItems;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FirstPersonHandsAndItems.class)
abstract class RioHandsMixin {
    @Inject(method="extractRenderState",at=@At("TAIL"))
    private void scarlet$deathProps(LocalPlayer player, float partial, FirstPersonHandsAndItemsRenderState state, CallbackInfo ci) {
        RioProps.firstPerson(player,state);
    }
}
