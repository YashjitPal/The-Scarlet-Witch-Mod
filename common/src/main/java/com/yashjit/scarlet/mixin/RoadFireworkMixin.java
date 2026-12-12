package com.yashjit.scarlet.mixin;

import com.yashjit.scarlet.magic.WiccanMagic;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FireworkRocketEntity.class)
abstract class RoadFireworkMixin {
    @Inject(method="explode",at=@At("HEAD"),cancellable=true)
    private void scarlet$endFlight(ServerLevel level,CallbackInfo ci) {
        if (level.dimension()==WiccanMagic.ROAD) {
            ((FireworkRocketEntity)(Object)this).discard();
            ci.cancel();
        }
    }
}
