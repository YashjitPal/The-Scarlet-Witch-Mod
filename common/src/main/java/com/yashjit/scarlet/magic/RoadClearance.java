package com.yashjit.scarlet.magic;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Offsets are relative to the hatch block, in world axes. */
public record RoadClearance(BlockPos offset, BlockState state, int start) {
    public static final int DISSOLVE_TICKS = 13;
    static final Codec<List<RoadClearance>> CODEC = RecordCodecBuilder.<RoadClearance>create(i -> i.group(
            BlockPos.CODEC.fieldOf("offset").forGetter(RoadClearance::offset),
            BlockState.CODEC.fieldOf("state").forGetter(RoadClearance::state),
            Codec.INT.fieldOf("start").forGetter(RoadClearance::start)
    ).apply(i, RoadClearance::new)).listOf();

    // The lid rotates about its back edge. At each X column its cross-section is a line.
    // Sweep that line against the block, including the overshoot past upright.
    static final List<BlockPos> SWEEP = new ArrayList<>();
    static {
        double hinge = RoadHatch.edgeZ(2), wing = RoadHatch.edgeX(1);
        for (var p : BlockPos.betweenClosed(-4,0,-5,4,7,5)) {
            double x = Math.max(0, Math.abs(p.getX())-0.5);
            double z = p.getZ();
            double sillX = x / 1.105;
            if (sillX > wing) continue;
            if (p.getY() < 2 && z+0.5 >= nearEdge(sillX)*1.105 && z-0.5 <= farEdge(sillX)*1.105) {
                SWEEP.add(p.immutable());
                continue;
            }
            if (x > wing) continue;
            var box = new AABB(-1,p.getY(),z-0.5,1,p.getY()+1,z+0.5).inflate(0.09);
            for (int angle = 0; angle <= 103; angle++) {
                double a = Math.toRadians(angle);
                var tip = rotate(nearEdge(x)-hinge, hinge, a);
                var back = rotate(farEdge(x)-hinge, hinge, a);
                if (box.contains(tip) || box.contains(back) || box.clip(tip,back).isPresent()) {
                    SWEEP.add(p.immutable());
                    break;
                }
            }
        }
    }
    static double nearEdge(double x) {
        return Mth.lerp(x/RoadHatch.edgeX(1),RoadHatch.edgeZ(0),RoadHatch.edgeZ(1));
    }
    public static boolean touchesRim(int x, int z) {
        double nearestX = Math.max(0,Math.abs(x)-0.5)/1.105;
        return nearestX <= RoadHatch.edgeX(1) && z+0.5 >= nearEdge(nearestX)*1.105
                && z-0.5 <= farEdge(nearestX)*1.105;
    }
    static double farEdge(double x) {
        double corner = RoadHatch.edgeX(2);
        return Mth.lerp(Math.max(0,x-corner)/(RoadHatch.edgeX(1)-corner),RoadHatch.edgeZ(2),RoadHatch.edgeZ(1));
    }
    private static Vec3 rotate(double radius, double hinge, double angle) {
        return new Vec3(0,0.102-radius*Math.sin(angle),hinge+radius*Math.cos(angle));
    }

    static String pack(List<RoadClearance> cells) {
        var bytes = ByteBuffer.allocate(8*cells.size());
        for (var c : cells) bytes.put((byte)c.offset.getX()).put((byte)c.offset.getY()).put((byte)c.offset.getZ())
                .put((byte)c.start).putInt(Block.getId(c.state));
        return Base64.getEncoder().encodeToString(bytes.array());
    }

    public static List<RoadClearance> unpack(String data) {
        var bytes = ByteBuffer.wrap(Base64.getDecoder().decode(data));
        var cells = new ArrayList<RoadClearance>();
        while (bytes.hasRemaining()) {
            var offset = new BlockPos(bytes.get(),bytes.get(),bytes.get());
            int start = bytes.get();
            cells.add(new RoadClearance(offset, Block.stateById(bytes.getInt()), start));
        }
        return cells;
    }
}
