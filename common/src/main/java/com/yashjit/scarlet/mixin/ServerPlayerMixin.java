package com.yashjit.scarlet.mixin;

import com.yashjit.scarlet.darkhold.Dreamwalk;
import com.yashjit.scarlet.player.MindspaceBoundary;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.yashjit.scarlet.player.Mindspace;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.portal.TeleportTransition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A dreamwalker's spirit carried into another dimension hasn't been there, as far as advancements go.
 */
@Mixin(ServerPlayer.class)
abstract class ServerPlayerMixin {
    @Inject(method="die",at=@At("HEAD"))
    private void scarlet$leaveMindspaceOnDeath(net.minecraft.world.damagesource.DamageSource source,CallbackInfo ci) {
        Mindspace.onDeath((ServerPlayer)(Object)this);
    }
    @ModifyReturnValue(method = "findRespawnPositionAndUseSpawnBlock", at = @At("RETURN"))
    private TeleportTransition scarlet$mindspaceRespawn(TeleportTransition target) {
        return Mindspace.respawn((ServerPlayer)(Object)this,target);
    }
    @Inject(method = "teleport(Lnet/minecraft/world/level/portal/TeleportTransition;)Lnet/minecraft/server/level/ServerPlayer;", at = @At("HEAD"), cancellable = true)
    private void scarlet$mindspaceTeleport(TeleportTransition transition, CallbackInfoReturnable<ServerPlayer> ci) {
        if (!MindspaceBoundary.allowsTeleport((ServerPlayer)(Object)this,transition)) ci.setReturnValue(null);
    }

    @Inject(method = "setCamera", at = @At("HEAD"), cancellable = true)
    private void scarlet$mindspaceSpectatorTarget(Entity camera, CallbackInfo ci) {
        if (!MindspaceBoundary.allowsCamera((ServerPlayer)(Object)this,camera)) ci.cancel();
    }

    @Inject(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;getCamera()Lnet/minecraft/world/entity/Entity;", ordinal = 0))
    private void scarlet$mindspaceSpectatorFollow(CallbackInfo ci) {
        var player = (ServerPlayer)(Object)this;
        if (!MindspaceBoundary.allowsCamera(player,player.getCamera())) player.setCamera(player);
    }

    @org.spongepowered.asm.mixin.injection.ModifyArg(
            method="teleport(Lnet/minecraft/world/level/portal/TeleportTransition;)Lnet/minecraft/server/level/ServerPlayer;",
            slice=@org.spongepowered.asm.mixin.injection.Slice(from=@At(value="NEW",target="net/minecraft/network/protocol/game/ClientboundRespawnPacket"),
                    to=@At(value="NEW",target="net/minecraft/network/protocol/game/ClientboundChangeDifficultyPacket")),
            at=@At(value="INVOKE",target="Lnet/minecraft/server/network/ServerGamePacketListenerImpl;send(Lnet/minecraft/network/protocol/Packet;)V"))
    private net.minecraft.network.protocol.Packet<?> scarlet$roadTransfer(net.minecraft.network.protocol.Packet<?> packet) {
        return com.yashjit.scarlet.magic.RoadPortal.crossingPacket((ServerPlayer)(Object)this,packet);
    }

    @Inject(method="die",at=@At(value="INVOKE",target="Lnet/minecraft/server/level/ServerPlayer;dropAllDeathLoot(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/damagesource/DamageSource;)V"))
    private void scarlet$trialDrowning(net.minecraft.world.damagesource.DamageSource source,CallbackInfo ci) {
        com.yashjit.scarlet.magic.WaterTrial.onDeath((ServerPlayer)(Object)this,source);
    }

    @Inject(method="restoreFrom",at=@At("TAIL"))
    private void scarlet$restoreDrownedInventory(ServerPlayer oldPlayer,boolean restoreAll,CallbackInfo ci) {
        com.yashjit.scarlet.magic.RoadPortal.respawn(oldPlayer,(ServerPlayer)(Object)this);
        com.yashjit.scarlet.magic.WaterTrial.afterRespawn(oldPlayer,(ServerPlayer)(Object)this);
    }
    @Inject(method = "createCommandSourceStack", at = @At("RETURN"), cancellable = true)
    private void scarlet$mindspaceCommands(org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<net.minecraft.commands.CommandSourceStack> ci) {
        var player = (ServerPlayer)(Object)this;
        if (com.yashjit.scarlet.player.Mindspace.privateOwner(player)) {
            ci.setReturnValue(ci.getReturnValue().withMaximumPermission(net.minecraft.server.permissions.LevelBasedPermissionSet.GAMEMASTER));
        }
    }

    @Inject(method = "awardKillScore", at = @At("TAIL"))
    private void scarlet$shareDeath(net.minecraft.world.entity.Entity victim,
            net.minecraft.world.damagesource.DamageSource source, CallbackInfo ci) {
        com.yashjit.scarlet.magic.Mastery.shareDeath((ServerPlayer)(Object)this, victim);
    }

    @Inject(method="addAdditionalSaveData",at=@At("TAIL"))
    private void scarlet$savePhaseEntry(net.minecraft.world.level.storage.ValueOutput output, CallbackInfo ci) {
        com.yashjit.scarlet.player.VisionSystems.savePassage((ServerPlayer)(Object)this,output);
    }

    @Inject(method = "disconnect", at = @At("HEAD"))
    private void scarlet$disperseFamiliars(CallbackInfo ci) {
        Mindspace.discardBody((ServerPlayer)(Object)this);
        com.yashjit.scarlet.magic.RoadPortal.disconnect((ServerPlayer)(Object)this);
        com.yashjit.scarlet.magic.AgathaMagic.disconnect((ServerPlayer)(Object)this);
    }

    @Inject(method = "triggerDimensionChangeTriggers", at = @At("HEAD"), cancellable = true)
    private void scarlet$spiritsTravelUnseen(ServerLevel oldLevel, CallbackInfo ci) {
        if (Dreamwalk.travelling((ServerPlayer) (Object) this)) {
            ci.cancel();
        }
    }
}
