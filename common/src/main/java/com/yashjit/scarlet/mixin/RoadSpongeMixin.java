package com.yashjit.scarlet.mixin;

import com.yashjit.scarlet.magic.WiccanMagic;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SpongeBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SpongeBlock.class)
abstract class RoadSpongeMixin {
    @Inject(method="tryAbsorbWater",at=@At("HEAD"),cancellable=true)
    private void scarlet$keepWater(Level level, BlockPos pos, CallbackInfo ci) {
        if (level.dimension()==WiccanMagic.ROAD) ci.cancel();
    }
}
