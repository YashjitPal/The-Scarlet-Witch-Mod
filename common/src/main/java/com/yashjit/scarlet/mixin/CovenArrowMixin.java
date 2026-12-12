package com.yashjit.scarlet.mixin;

import com.yashjit.scarlet.entity.WanderingWitch;
import java.util.Comparator;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileDeflection;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Projectile.class)
abstract class CovenArrowMixin {
    @Inject(method="hitTargetOrDeflectSelf",at=@At("HEAD"),cancellable=true)
    private void scarlet$shieldArrow(HitResult hit, CallbackInfoReturnable<ProjectileDeflection> ci) {
        if (!((Object)this instanceof AbstractArrow arrow) || !(arrow.level() instanceof ServerLevel level)
                || !(hit instanceof EntityHitResult contact) || !(contact.getEntity() instanceof LivingEntity target)
                || !(target instanceof WanderingWitch || target instanceof net.minecraft.world.entity.player.Player)) return;
        var shield = level.getEntitiesOfClass(WanderingWitch.class,target.getBoundingBox().inflate(8),
                w -> w.shieldReady() && (target==w || w.companion(target)) && !w.companion(arrow.getOwner())
                        && w.distanceToSqr(target)<=64 && w.hasLineOfSight(target))
                .stream().min(Comparator.comparingDouble(w -> w.distanceToSqr(target))).orElse(null);
        if (shield!=null) {
            shield.shield(contact.getLocation(),target);
            arrow.discard();
            ci.setReturnValue(ProjectileDeflection.NONE);
        }
    }
}
