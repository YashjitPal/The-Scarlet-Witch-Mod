package com.yashjit.scarlet.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.yashjit.scarlet.hex.HexTape;
import com.yashjit.scarlet.magic.AgathaMagic;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import com.yashjit.scarlet.player.VisionForm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A creature killed inside a standing Hex goes on its tape whole, with what it drops, to get back up in a rewind. One
 * brought back after someone picked up what it dropped has nothing left to drop.
 */
@Mixin(LivingEntity.class)
abstract class LivingEntityMixin implements AgathaMagic.Ashen {
    @Unique private long scarlet$ashEnd;

    @Unique private boolean scarlet$usesVisionOptics(Holder<MobEffect> effect) {
        return effect == MobEffects.NIGHT_VISION && (Object)this instanceof Player p && VisionForm.worn(p) != null;
    }

    @Inject(method = "hasEffect", at = @At("HEAD"), cancellable = true)
    private void scarlet$nightVision(Holder<MobEffect> effect, CallbackInfoReturnable<Boolean> ci) {
        if (scarlet$usesVisionOptics(effect)) ci.setReturnValue(true);
    }

    @Inject(method = "getEffect", at = @At("HEAD"), cancellable = true)
    private void scarlet$nightVisionDuration(Holder<MobEffect> effect, CallbackInfoReturnable<MobEffectInstance> ci) {
        if (scarlet$usesVisionOptics(effect)) ci.setReturnValue(new MobEffectInstance(effect, -1, 0, true, false, false));
    }

    public long scarlet$ashUntil() { return scarlet$ashEnd; }
    public void scarlet$setAshUntil(long until) { scarlet$ashEnd = until; }

    @Inject(method="addAdditionalSaveData",at=@At("TAIL"))
    private void scarlet$saveAsh(ValueOutput out, CallbackInfo ci) {
        long until = scarlet$ashUntil();
        if (until > ((LivingEntity)(Object)this).level().getGameTime()) out.putLong("scarlet:ash_until",until);
    }

    @Inject(method="readAdditionalSaveData",at=@At("TAIL"))
    private void scarlet$loadAsh(ValueInput in, CallbackInfo ci) { scarlet$setAshUntil(in.getLongOr("scarlet:ash_until",0L)); }

    @Inject(method="hurtServer",at=@At("HEAD"),cancellable=true)
    private void scarlet$attackWindow(ServerLevel level, DamageSource source, float amount, CallbackInfoReturnable<Boolean> ci) {
        if ((Object)this instanceof ServerPlayer vision && amount>0 && com.yashjit.scarlet.player.VisionSystems.catchesProjectile(vision,source)) {
            ci.setReturnValue(false);
            return;
        }
        if ((Object)this instanceof ServerPlayer player) AgathaMagic.attacked(player,source,amount);
    }

    @WrapOperation(method = "hurtServer", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;actuallyHurt(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/damagesource/DamageSource;F)V"))
    private void scarlet$witchDamage(LivingEntity target, ServerLevel level, DamageSource source, float amount, Operation<Void> original) {
        float before = target.getHealth() + target.getAbsorptionAmount();
        original.call(target, level, source, amount);
        float loss = before - target.getHealth() - target.getAbsorptionAmount();
        com.yashjit.scarlet.magic.AgathaMagic.struck(target, source, loss);
        if (loss > 0) {
            com.yashjit.scarlet.magic.Incantations.wake(target);
            if (source.is(net.minecraft.world.damagesource.DamageTypes.PLAYER_ATTACK) && source.getEntity() instanceof ServerPlayer player)
                com.yashjit.scarlet.player.VisionSystems.meleeImpact(player, target);
        }
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void scarlet$bound(CallbackInfo ci) {
        LivingEntity target = (LivingEntity)(Object)this;
        if (!target.level().isClientSide()) com.yashjit.scarlet.magic.AgathaMagic.holdBound(target);
    }

    @Inject(method="checkTotemDeathProtection",at=@At("HEAD"),cancellable=true)
    private void scarlet$reversedCard(DamageSource hit, org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Boolean> ci) {
        if (com.yashjit.scarlet.magic.RoadMagic.reprieve((LivingEntity)(Object)this,hit)) ci.setReturnValue(true);
    }

    @WrapMethod(method = "die")
    private void scarlet$tapeDeath(DamageSource source, Operation<Void> original) {
        HexTape.Death death = HexTape.dying((LivingEntity) (Object) this);
        try {
            original.call(source);
        } finally {
            HexTape.died(death);
        }
    }

    @Inject(method = "dropAllDeathLoot", at = @At("HEAD"), cancellable = true)
    private void scarlet$nothingLeftToDrop(ServerLevel level, DamageSource source, CallbackInfo ci) {
        if (((LivingEntity) (Object) this).entityTags().contains(HexTape.SPENT_TAG)) {
            ci.cancel();
        }
    }
}
