package com.yashjit.scarlet.player;

import java.util.Set;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.PositionMoveRotation;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;

/** The allowed positions of a body, measured from its feet. */
public record MindspaceBoundary(int x, int z, double radius, double floor, double ceiling) {
    private static MindspaceBoundary forBody(Entity body, Player player) {
        int cx, cz;
        if (player instanceof ServerPlayer owner) {
            var room = MindspaceData.get(owner).rooms.get(owner.getUUID());
            if (room == null || room.origin().isEmpty()) return null;
            cx = room.x();
            cz = room.z();
        } else {
            // Client prediction uses the current room. Only the server authorizes room transfers.
            cx = Mindspace.cell(player.getX());
            cz = Mindspace.cell(player.getZ());
        }
        double halfWidth = body.getBbWidth() / 2.0;
        double horizontal = Math.hypot(halfWidth, halfWidth);
        double below = 0, above = body.getBbHeight();
        if (body != player) {
            for (Entity rider : body.getIndirectPassengers()) {
                if (!(rider instanceof Player)) continue;
                double half = rider.getBbWidth() / 2.0;
                horizontal = Math.max(horizontal, Math.hypot(Math.abs(rider.getX()-body.getX())+half,
                        Math.abs(rider.getZ()-body.getZ())+half));
                double offsetY = rider.getY()-body.getY();
                below = Math.min(below, offsetY);
                above = Math.max(above, offsetY+rider.getBbHeight());
            }
        }
        return new MindspaceBoundary(cx, cz, Mindspace.RADIUS-horizontal, Mindspace.BOTTOM-below, Mindspace.TOP-above);
    }

    private static Player occupant(Entity body) {
        if (body instanceof Player player) return player;
        if (body.isVehicle()) {
            for (Entity rider : body.getIndirectPassengers()) if (rider instanceof Player player) return player;
        }
        return null;
    }

    public static MindspaceBoundary current(Entity body) {
        if (body.level().dimension() != Mindspace.LEVEL) return null;
        Player player = occupant(body);
        return player == null ? null : forBody(body, player);
    }

    public boolean contains(double px, double py, double pz) {
        double dx = px-x, dz = pz-z;
        return py >= floor && py <= ceiling && radius >= 0 && dx*dx+dz*dz <= radius*radius;
    }

    public Vec3 clip(Vec3 from, Vec3 movement) {
        double dx = (from.x-x)+movement.x, dz = (from.z-z)+movement.z;
        double mx = movement.x, mz = movement.z;
        if (dx*dx+dz*dz > radius*radius) {
            // Project onto the circle so a glancing approach can slide along the wall.
            double scale = Math.max(0, radius-1e-6)/Math.hypot(dx,dz);
            mx = x+dx*scale-from.x;
            mz = z+dz*scale-from.z;
        }
        double my = Math.max(floor-from.y, Math.min(ceiling-from.y, movement.y));
        return mx == movement.x && my == movement.y && mz == movement.z ? movement : new Vec3(mx,my,mz);
    }

    public static boolean allowsTeleport(Entity body, TeleportTransition transition) {
        if (body.level().dimension() != Mindspace.LEVEL && transition.newLevel().dimension() != Mindspace.LEVEL) return true;
        if (!(occupant(body) instanceof ServerPlayer player)) return true;
        var bounds = forBody(body,player);
        if (transition.newLevel().dimension() != Mindspace.LEVEL) return bounds == null;
        return bounds != null && bounds.allows(body, PositionMoveRotation.of(transition), transition.relatives());
    }

    public boolean allows(Entity body, PositionMoveRotation destination, Set<Relative> relatives) {
        var at = PositionMoveRotation.calculateAbsolute(PositionMoveRotation.of(body),destination,relatives).position();
        return contains(at.x,at.y,at.z);
    }

    public static boolean allowsCamera(ServerPlayer player, Entity camera) {
        if (camera == null || camera == player) return true;
        if (player.level().dimension() != Mindspace.LEVEL) return camera.level().dimension() != Mindspace.LEVEL;
        var bounds = current(player);
        return camera.level() == player.level() && bounds != null && bounds.contains(camera.getX(),camera.getY(),camera.getZ());
    }
}
