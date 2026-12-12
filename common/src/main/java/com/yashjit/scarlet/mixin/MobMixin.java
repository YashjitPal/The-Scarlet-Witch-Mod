package com.yashjit.scarlet.mixin;

import com.yashjit.scarlet.hex.HexEjection;
import com.yashjit.scarlet.hex.HexRipples;
import com.yashjit.scarlet.hex.Residents;
import com.yashjit.scarlet.magic.MindControl;
import com.yashjit.scarlet.magic.Incantations;
import com.yashjit.scarlet.magic.AgathaMagic;
import com.yashjit.scarlet.magic.RuneTraps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A Hex's townspeople mean no one harm and none but the woken mean them any, they don't burn in the sitcom sun, and they turn
 * back once they find themselves outside. A creature held with Mind Control does nothing of its own accord, and one
 * set free stays loyal for a while. One bound by a Rune Trap only strains against it.
 */
@Mixin(Mob.class)
abstract class MobMixin implements AgathaMagic.InnateMagic {
    @Unique private int scarlet$remainingMagic = -1;

    public int scarlet$remainingMagic() {
        return scarlet$remainingMagic < 0 ? 180 : scarlet$remainingMagic;
    }

    public void scarlet$setRemainingMagic(int value) {
        scarlet$remainingMagic = Math.clamp(value, 0, 180);
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void scarlet$loadReserve(ValueInput input, CallbackInfo ci) {
        scarlet$remainingMagic = Math.clamp(input.getIntOr("scarlet:witch_reserve", -1), -1, 180);
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void scarlet$saveReserve(ValueOutput output, CallbackInfo ci) {
        if (scarlet$remainingMagic >= 0) output.putInt("scarlet:witch_reserve", scarlet$remainingMagic);
    }

    @Inject(method = "setTarget", at = @At("HEAD"), cancellable = true)
    private void scarlet$keepThePeace(@Nullable LivingEntity target, CallbackInfo ci) {
        Mob self = (Mob) (Object) this;
        if (Residents.keepsPeace(self, target) || MindControl.keepsFaith(self, target)) {
            ci.cancel();
        }
    }

    @Inject(method = "serverAiStep", at = @At("HEAD"), cancellable = true)
    private void scarlet$heldMind(CallbackInfo ci) {
        Mob self = (Mob) (Object) this;
        if (Incantations.hold(self)) {
            ci.cancel();
        } else if (MindControl.steers(self)) {
            MindControl.steer(self);
            ci.cancel();
        } else if (RuneTraps.binds(self)) {
            RuneTraps.strain(self);
            ci.cancel();
        } else if (HexEjection.carries(self)) {
            ci.cancel();
        } else if (Residents.isPaused(self)) {
            Residents.hold(self);
            ci.cancel();
        }
    }

    /**
     * A creature someone is steering from inside never wanders off out of the world, however far it is from anyone.
     */
    @Inject(method = "checkDespawn", at = @At("HEAD"), cancellable = true)
    private void scarlet$staysWhileSteered(CallbackInfo ci) {
        if (MindControl.steers((Mob) (Object) this)) {
            ci.cancel();
        }
    }

    /**
     * Nothing comes out of the dark into a Hex: its townspeople turn up in the town's own way, in its homes and out on
     * its streets, rather than wherever it is dark enough, on a roof as like as not.
     */
    @Inject(method = "checkSpawnRules", at = @At("HEAD"), cancellable = true)
    private void scarlet$notOutOfTheDark(LevelAccessor level, EntitySpawnReason reason, CallbackInfoReturnable<Boolean> cir) {
        if (Residents.keptFromSpawning((Mob) (Object) this, level, reason)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "isSunBurnTick", at = @At("HEAD"), cancellable = true)
    private void scarlet$noBurningInTheSitcomSun(CallbackInfoReturnable<Boolean> cir) {
        if (Residents.isResident((Mob) (Object) this)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "aiStep", at = @At("TAIL"))
    private void scarlet$stillInside(CallbackInfo ci) {
        Mob self = (Mob) (Object) this;
        if (self.level() instanceof ServerLevel level) {
            HexRipples.watch(self);
            if (self.tickCount % 20 == 0) {
                Residents.checkStillInside(level, self);
            }
        }
    }
}
