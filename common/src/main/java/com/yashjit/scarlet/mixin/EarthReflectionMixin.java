package com.yashjit.scarlet.mixin;

import com.yashjit.scarlet.magic.EarthTrial;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.Mannequin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
abstract class EarthReflectionMixin {
    @Inject(method="hurtServer",at=@At("HEAD"),cancellable=true)
    private void scarlet$returnReflectedHit(ServerLevel level,DamageSource hit,float amount,CallbackInfoReturnable<Boolean> result) {
        if((Object)this instanceof Mannequin mirror && EarthTrial.reflect(level,mirror,hit,amount)) result.setReturnValue(false);
    }
}
