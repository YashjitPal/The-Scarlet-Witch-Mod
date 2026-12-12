package com.yashjit.scarlet.mixin;

import com.yashjit.scarlet.magic.WiccanMagic;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.hurtingprojectile.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({LargeFireball.class,SmallFireball.class})
abstract class RoadFireballMixin {
    @Inject(method="onHit",at=@At("HEAD"),cancellable=true)
    private void scarlet$extinguish(CallbackInfo ci) {
        Entity ball=(Entity)(Object)this;
        if (ball.level().dimension()==WiccanMagic.ROAD) {
            if (!ball.level().isClientSide()) ball.discard();
            ci.cancel();
        }
    }
}
