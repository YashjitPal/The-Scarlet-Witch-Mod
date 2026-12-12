package com.yashjit.scarlet.magic;

import com.google.common.collect.MapMaker;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** While a visitor straddles the hatch, their feet stand on the actual destination treads. */
public final class RoadThreshold {
    // Collision queries can reach the local player during login, before Entity.hashCode() is usable.
    private static final ThreadLocal<Map<Player,RoadThreshold>> visitors = ThreadLocal.withInitial(() -> new MapMaker().weakKeys().makeMap());
    private final Level source, destination;
    private final BlockPos hatch, landing;
    private final Rotation toRoad;
    private boolean enteredFromAbove;

    public RoadThreshold(Level source, BlockPos hatch, Level destination, BlockPos landing, float yaw) {
        this.source = source;
        this.destination = destination;
        this.hatch = hatch;
        this.landing = landing;
        this.toRoad = switch (Math.floorMod(Math.round((yaw+90)/90),4)) {
            case 1 -> Rotation.COUNTERCLOCKWISE_90;
            case 2 -> Rotation.CLOCKWISE_180;
            case 3 -> Rotation.CLOCKWISE_90;
            default -> Rotation.NONE;
        };
    }

    public static void set(Player player, RoadThreshold threshold) {
        if (player == null) return;
        if (threshold == null) visitors.get().remove(player);
        else visitors.get().put(player,threshold);
    }

    public static RoadThreshold active(Player player, Object level) {
        var threshold = visitors.get().get(player);
        return threshold != null && threshold.source == level && player.level() == level
                && threshold.enteredFromAbove && !player.isSpectator() ? threshold : null;
    }

    public void track(Player player, float yaw) {
        Vec3 offset = RoadHatch.toStairs(player.position().subtract(Vec3.atBottomCenterOf(hatch)),yaw);
        if (!player.isAlive() || Math.abs(offset.y)>4 || !RoadHatch.inOpening(offset.x,offset.z)) {
            enteredFromAbove = false;
        } else if (offset.y >= -0.001) {
            enteredFromAbove = true;
        }
    }
    public void returning() { enteredFromAbove = true; }

    public BlockState collisionState(BlockPos pos, BlockState original) {
        int depth = hatch.getY()-pos.getY();
        if (depth < 1 || depth > 4) return original;
        var offset = pos.subtract(hatch).rotate(toRoad);
        if (!RoadClearance.touchesRim(offset.getX(),offset.getZ())) return original;
        var at = landing.offset(offset);
        if (!destination.getChunkSource().hasChunk(at.getX() >> 4,at.getZ() >> 4)) return original;
        var toSource = switch (toRoad) {
            case CLOCKWISE_90 -> Rotation.COUNTERCLOCKWISE_90;
            case COUNTERCLOCKWISE_90 -> Rotation.CLOCKWISE_90;
            default -> toRoad;
        };
        return destination.getBlockState(at).rotate(toSource);
    }
}
