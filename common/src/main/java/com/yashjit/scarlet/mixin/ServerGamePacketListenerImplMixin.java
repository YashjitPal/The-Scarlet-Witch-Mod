package com.yashjit.scarlet.mixin;

import com.yashjit.scarlet.darkhold.Dreamwalk;
import com.yashjit.scarlet.player.MindspaceBoundary;
import java.util.Set;
import net.minecraft.network.protocol.game.ClientboundMoveVehiclePacket;
import net.minecraft.network.protocol.game.ServerboundMoveVehiclePacket;
import net.minecraft.network.protocol.game.ServerboundTeleportToEntityPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.PositionMoveRotation;
import net.minecraft.world.entity.Relative;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A dreamwalker's spirit goes about as a spectator, but cannot use a spectator's freedom to go wherever it likes.
 */
@Mixin(ServerGamePacketListenerImpl.class)
abstract class ServerGamePacketListenerImplMixin {

    @Shadow
    public ServerPlayer player;

    @Inject(method = "handlePlayerPositionChange", at = @At("HEAD"), cancellable = true)
    private void scarlet$mindspaceMove(double x, double y, double z, float yaw, float pitch,
                                       boolean onGround, boolean horizontalCollision, CallbackInfo ci) {
        var bounds = MindspaceBoundary.current(player);
        if (bounds != null && !player.isPassenger() && !bounds.contains(x,y,z)) {
            player.connection.teleport(player.getX(),player.getY(),player.getZ(),yaw,pitch);
            ci.cancel();
        }
    }

    @Inject(method = "handleMoveVehicle", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getBoundingBox()Lnet/minecraft/world/phys/AABB;", ordinal = 0), cancellable = true)
    private void scarlet$mindspaceVehicleMove(ServerboundMoveVehiclePacket packet, CallbackInfo ci) {
        Entity vehicle = player.getRootVehicle();
        var bounds = MindspaceBoundary.current(vehicle);
        var at = packet.movingTo().position();
        if (bounds != null && !bounds.contains(at.x,at.y,at.z)) {
            player.connection.send(ClientboundMoveVehiclePacket.fromEntity(vehicle));
            ci.cancel();
        }
    }

    @Inject(method = "teleport(Lnet/minecraft/world/entity/PositionMoveRotation;Ljava/util/Set;)V", at = @At("HEAD"), cancellable = true)
    private void scarlet$mindspaceConnectionTeleport(PositionMoveRotation destination, Set<Relative> relatives, CallbackInfo ci) {
        var bounds = MindspaceBoundary.current(player);
        if (bounds != null && !bounds.allows(player,destination,relatives)) ci.cancel();
    }

    @Inject(method = "noBlocksAround", at = @At("HEAD"), cancellable = true)
    private void scarlet$mindspaceFloorSupport(Entity body, CallbackInfoReturnable<Boolean> ci) {
        var bounds = MindspaceBoundary.current(body);
        if (bounds != null && body.getY() <= bounds.floor()+1e-6) ci.setReturnValue(false);
    }

    @Inject(method = "handleTeleportToEntityPacket", cancellable = true, at = @At(value = "INVOKE", shift = At.Shift.AFTER,
            target = "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/server/level/ServerLevel;)V"))
    private void scarlet$staysInTheCreature(ServerboundTeleportToEntityPacket packet, CallbackInfo ci) {
        if (Dreamwalk.isAway(player)) {
            ci.cancel();
        }
    }
}
