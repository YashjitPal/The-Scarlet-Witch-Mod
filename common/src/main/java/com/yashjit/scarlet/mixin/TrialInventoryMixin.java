package com.yashjit.scarlet.mixin;

import com.yashjit.scarlet.magic.WaterTrial;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Player.class)
abstract class TrialInventoryMixin {
    @Inject(method="dropEquipment",at=@At("HEAD"),cancellable=true)
    private void scarlet$keepDrownedInventory(ServerLevel level,CallbackInfo ci) {
        if ((Object)this instanceof ServerPlayer player && WaterTrial.keepsItems(player)) ci.cancel();
    }
}
