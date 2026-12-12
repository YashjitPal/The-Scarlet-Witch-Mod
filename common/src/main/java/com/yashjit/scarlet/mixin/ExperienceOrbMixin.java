package com.yashjit.scarlet.mixin;

import com.yashjit.scarlet.hex.HexTape;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Experience let fall inside a standing Hex is counted on its tape against what let it fall, merged into another orb or
 * not, for a rewind to take back.
 */
@Mixin(ExperienceOrb.class)
abstract class ExperienceOrbMixin implements HexTape.OrbExperience {
    @Shadow private int count;
    @Shadow private int age;
    @Shadow public abstract int getValue();
    @Shadow private void setValue(int value) { throw new AssertionError(); }

    public long scarlet$totalExperience() {
        return (long) getValue() * count;
    }

    public int scarlet$takeExperience(ServerLevel level, int requested) {
        ExperienceOrb orb = (ExperienceOrb) (Object) this;
        int taken = (int) Math.min(requested, scarlet$totalExperience());
        if (taken <= 0) return 0;
        int unit = getValue();
        count -= taken / unit;
        int partial = taken % unit;
        if (count == 0) {
            orb.discard();
        } else if (partial > 0 && count == 1) {
            setValue(unit - partial);
        } else if (partial > 0) {
            count--;
            ExperienceOrb rest = new ExperienceOrb(level, orb.getX(), orb.getY(), orb.getZ(), unit - partial);
            rest.setDeltaMovement(orb.getDeltaMovement());
            ((ExperienceOrbMixin) (Object) rest).age = age;
            level.addFreshEntity(rest);
        }
        return taken;
    }

    @Inject(method = "awardWithDirection", at = @At("HEAD"))
    private static void scarlet$tapeExperience(ServerLevel level, Vec3 pos, Vec3 roughDirection, int amount, CallbackInfo ci) {
        HexTape.experience(level, pos, amount);
    }
}
