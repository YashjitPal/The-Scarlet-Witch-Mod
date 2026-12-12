package com.yashjit.scarlet.mixin;

import com.yashjit.scarlet.magic.RoadRules;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
abstract class RoadMiningMixin {
    @Inject(method="blockActionRestricted",at=@At("HEAD"),cancellable=true)
    private void scarlet$restoreRoad(Level level, BlockPos pos, GameType mode, CallbackInfoReturnable<Boolean> ci) {
        if (mode!=GameType.CREATIVE && level instanceof ServerLevel server && RoadRules.protectedBlock(server,pos)) {
            RoadRules.spark(server,pos);
            ci.setReturnValue(true);
        }
    }
}
