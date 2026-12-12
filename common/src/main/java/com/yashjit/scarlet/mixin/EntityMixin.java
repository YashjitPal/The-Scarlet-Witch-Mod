package com.yashjit.scarlet.mixin;

import com.yashjit.scarlet.hex.Residents;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.yashjit.scarlet.player.MindspaceBoundary;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A Hex's townspeople sound like people, not the monsters they are underneath.
 */
@Mixin(Entity.class)
abstract class EntityMixin {
    @WrapOperation(method = "move", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;collide(Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/phys/Vec3;"))
    private Vec3 scarlet$mindspaceCollision(Entity body, Vec3 motion, Operation<Vec3> collide) {
        var bounds = MindspaceBoundary.current(body);
        if (bounds == null) return collide.call(body,motion);
        Vec3 from = body.position();
        Vec3 resolved = collide.call(body,bounds.clip(from,motion));
        Vec3 at = from.add(resolved);
        if (bounds.contains(at.x,at.y,at.z)) return resolved;
        // A block can obstruct the inward component of a slide, or step the body up into the ceiling.
        Vec3 clipped = bounds.clip(from,resolved);
        if (clipped.x != resolved.x || clipped.z != resolved.z) return new Vec3(0,clipped.y,0);
        return clipped;
    }

    @ModifyVariable(method = "move", at = @At("HEAD"), argsOnly = true)
    private Vec3 scarlet$mindspaceNoPhysics(Vec3 motion) {
        Entity body = (Entity)(Object)this;
        var bounds = body.noPhysics ? MindspaceBoundary.current(body) : null;
        return bounds == null ? motion : bounds.clip(body.position(),motion);
    }

    @Inject(method = "setPosRaw", at = @At("HEAD"), cancellable = true)
    private void scarlet$mindspaceForcedPosition(double x, double y, double z, CallbackInfo ci) {
        if ((Object)this instanceof ServerPlayer player && player.connection != null) {
            var bounds = MindspaceBoundary.current(player);
            if (bounds != null && !bounds.contains(x,y,z)) ci.cancel();
        }
    }

    @Inject(method = "teleport(Lnet/minecraft/world/level/portal/TeleportTransition;)Lnet/minecraft/world/entity/Entity;", at = @At("HEAD"), cancellable = true)
    private void scarlet$mindspaceVehicleTeleport(TeleportTransition transition, CallbackInfoReturnable<Entity> ci) {
        if (!MindspaceBoundary.allowsTeleport((Entity)(Object)this,transition)) ci.setReturnValue(null);
    }

    @Inject(method = "startRiding(Lnet/minecraft/world/entity/Entity;ZZ)Z", at = @At("HEAD"), cancellable = true)
    private void scarlet$mindspaceMount(Entity vehicle, boolean force, boolean sendEvent, CallbackInfoReturnable<Boolean> ci) {
        var bounds = MindspaceBoundary.current((Entity)(Object)this);
        if (bounds != null && !bounds.contains(vehicle.getX(),vehicle.getY(),vehicle.getZ())) ci.setReturnValue(false);
    }

    @org.spongepowered.asm.mixin.injection.Inject(method="isInWall",at=@org.spongepowered.asm.mixin.injection.At("HEAD"),cancellable=true)
    private void scarlet$phaseBreathing(org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Boolean> ci) {
        if ((Object)this instanceof net.minecraft.world.entity.player.Player p
                && com.yashjit.scarlet.player.VisionPhase.allows(p,net.minecraft.core.BlockPos.containing(p.getEyePosition()))) ci.setReturnValue(false);
    }
    @Inject(method = "setRemoved", at = @At("HEAD"))
    private void scarlet$detachResident(Entity.RemovalReason reason, CallbackInfo ci) {
        if ((Object) this instanceof Mob mob && !mob.level().isClientSide()) {
            com.yashjit.scarlet.hex.Sitcom.detach(mob);
        }
    }

    @Inject(method = "shouldBeSaved", at = @At("HEAD"), cancellable = true)
    private void scarlet$temporarySummon(org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Boolean> ci) {
        if (((Entity)(Object)this).entityTags().contains(com.yashjit.scarlet.magic.AgathaMagic.CONJURED)) ci.setReturnValue(false);
    }

    @Inject(method = "playSound(Lnet/minecraft/sounds/SoundEvent;FF)V", at = @At("HEAD"), cancellable = true)
    private void scarlet$soundLikePeople(SoundEvent sound, float volume, float pitch, CallbackInfo ci) {
        Entity self = (Entity) (Object) this;
        if (self instanceof Mob && !self.level().isClientSide() && Residents.isResident(self) && Residents.voice(self, sound, volume, pitch)) {
            ci.cancel();
        }
    }
}
