package com.yashjit.scarlet.mixin;

import com.yashjit.scarlet.magic.WiccanMagic;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BucketItem.class)
abstract class RoadBucketMixin {
    @Shadow @Final private Fluid content;
    @Inject(method="emptyContents",at=@At("HEAD"),cancellable=true)
    private void scarlet$quench(LivingEntity user,Level level,BlockPos pos,BlockHitResult hit,CallbackInfoReturnable<Boolean> ci) {
        if (level.dimension()!=WiccanMagic.ROAD || !content.is(FluidTags.LAVA)) return;
        if (level instanceof ServerLevel server)
            server.sendParticles(ParticleTypes.SOUL_FIRE_FLAME,pos.getX()+.5,pos.getY()+.5,pos.getZ()+.5,8,.2,.2,.2,.02);
        ci.setReturnValue(true);
    }
}
