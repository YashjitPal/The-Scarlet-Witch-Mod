package com.yashjit.scarlet.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.yashjit.scarlet.magic.RoadThreshold;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockCollisions;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.CollisionGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BlockCollisions.class)
abstract class RoadThresholdCollisionMixin {
    @Shadow @Final private CollisionGetter collisionGetter;
    @Shadow @Final private CollisionContext context;
    @Unique private RoadThreshold scarlet$threshold;
    @Unique private Player scarlet$phasing;

    @Inject(method="<init>(Lnet/minecraft/world/level/CollisionGetter;Lnet/minecraft/world/phys/shapes/CollisionContext;Lnet/minecraft/world/phys/AABB;ZLjava/util/function/BiFunction;)V",at=@At("RETURN"))
    private void scarlet$visitor(CallbackInfo ci) {
        if (context instanceof EntityCollisionContext entity && entity.getEntity() instanceof Player player) {
            scarlet$threshold = RoadThreshold.active(player,collisionGetter);
            if (com.yashjit.scarlet.player.VisionPhase.active(player)) scarlet$phasing=player;
        }
    }

    @WrapOperation(method="computeNext",at=@At(value="INVOKE",target="Lnet/minecraft/world/level/BlockGetter;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"))
    private BlockState scarlet$tread(BlockGetter chunk, BlockPos pos, Operation<BlockState> original) {
        var block = original.call(chunk,pos);
        if (scarlet$phasing!=null && com.yashjit.scarlet.player.VisionPhase.allows(scarlet$phasing,pos))
            return net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
        return scarlet$threshold == null ? block : scarlet$threshold.collisionState(pos,block);
    }
}
