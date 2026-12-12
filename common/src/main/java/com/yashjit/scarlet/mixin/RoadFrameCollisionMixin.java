package com.yashjit.scarlet.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.yashjit.scarlet.magic.RoadFrameCollision;
import java.util.List;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.EntityGetter;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EntityGetter.class)
interface RoadFrameCollisionMixin {
    @ModifyReturnValue(method = "getEntityCollisions", at = @At("RETURN"))
    private List<VoxelShape> scarlet$includeHatch(List<VoxelShape> original, Entity source, AABB area) {
        return source instanceof Player player
                ? RoadFrameCollision.include((EntityGetter)this,player,area,original) : original;
    }
}
