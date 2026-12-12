package com.yashjit.scarlet.player;

import com.yashjit.scarlet.hex.HexRipples;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Personal, one-layer passage. Vanilla movement still resolves every other collision. */
public record VisionPhase(BlockPos min, BlockPos max, Vec3 entry, Direction direction, int expires) {
    public interface State {
        BlockPos scarlet$phaseMin();
        BlockPos scarlet$phaseMax();
        void scarlet$setPassage(BlockPos min,BlockPos max);
    }

    public static boolean active(Player p) { return ((State)p).scarlet$phaseMin()!=null; }
    public static boolean allows(Player p, BlockPos pos) {
        var bounds=(State)p;
        var low=bounds.scarlet$phaseMin();
        if (low==null) return false;
        var high=bounds.scarlet$phaseMax();
        return pos.getX()>=low.getX() && pos.getX()<=high.getX() && pos.getY()>=low.getY() && pos.getY()<=high.getY()
                && pos.getZ()>=low.getZ() && pos.getZ()<=high.getZ() && !p.level().getBlockState(pos).is(Blocks.BEDROCK);
    }

    public static VisionPhase find(ServerPlayer p,Direction dir) {
        var level=p.level();
        var axis=dir.getAxis();
        int sign=dir.getAxisDirection().getStep();
        var motion=Vec3.atLowerCornerOf(dir.getUnitVec3i());
        var body=p.getBoundingBox().deflate(.00001);
        if (!level.noBlockCollision(p,body)) return null;
        double leading=sign>0 ? body.max(axis) : body.min(axis);
        double trailing=sign>0 ? body.min(axis) : body.max(axis);
        // A small lead covers one enhanced sprint step and the clientbound collision update.
        for (int i=0;i<=1;i++) {
            int layer=(int)Math.floor(leading)+i*sign;
            double near=sign>0 ? layer : layer+1;
            if ((near-leading)*sign>.65) return null;
            var low=BlockPos.containing(body.getMinPosition());
            var high=BlockPos.containing(body.getMaxPosition());
            low=onLayer(low,axis,layer);
            high=onLayer(high,axis,layer);
            var slice=new AABB(low.getX(),low.getY(),low.getZ(),high.getX()+1,high.getY()+1,high.getZ()+1);
            double far=sign>0 ? layer+1 : layer;
            double distance=(far-trailing)*sign+.002;
            if (distance<=0) continue;
            var exit=body.move(motion.scale(distance));
            var corridor=body.minmax(exit);
            if (corridor.minY<level.getMinY() || corridor.maxY>level.getMaxY()+1 || !level.getWorldBorder().isWithinBounds(corridor)
                    || !level.hasChunksAt(BlockPos.containing(corridor.getMinPosition()),BlockPos.containing(corridor.getMaxPosition()))) return null;
            if (!corridor.intersects(slice) || level.noBlockCollision(p,corridor.intersect(slice).deflate(.00001))) continue;
            for (var pos : BlockPos.betweenClosed(low,high)) {
                if (level.getBlockState(pos).is(Blocks.BEDROCK)) return null;
            }
            if (!level.noCollision(p,exit) || HexRipples.crossing(level,p.position(),p.position().add(motion.scale(distance)))!=null) return null;
            return new VisionPhase(low,high,p.position(),dir,p.tickCount+70);
        }
        return null;
    }

    private static BlockPos onLayer(BlockPos p,Direction.Axis axis,int layer) {
        return switch (axis) {
            case X -> new BlockPos(layer,p.getY(),p.getZ());
            case Y -> p.atY(layer);
            case Z -> new BlockPos(p.getX(),p.getY(),layer);
        };
    }

    boolean crossed(Player p) {
        var box=p.getBoundingBox();
        var axis=direction.getAxis();
        return direction.getAxisDirection().getStep()>0 ? box.min(axis)>=axis.choose(max.getX(),max.getY(),max.getZ())+1
                : box.max(axis)<=axis.choose(min.getX(),min.getY(),min.getZ());
    }
}
