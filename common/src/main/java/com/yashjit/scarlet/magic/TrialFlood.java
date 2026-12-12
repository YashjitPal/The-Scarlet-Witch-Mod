package com.yashjit.scarlet.magic;

import com.yashjit.scarlet.registry.ScarletBlocks;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;

/** Water with ordinary swimming and breathing physics. Its spread is driven by the trial clock. */
public final class TrialFlood extends Block {
    public TrialFlood(Properties properties) { super(properties); }
    @Override protected FluidState getFluidState(BlockState state) { return Fluids.WATER.defaultFluidState(); }
    @Override protected RenderShape getRenderShape(BlockState state) { return RenderShape.INVISIBLE; }
    @Override protected net.minecraft.world.phys.shapes.VoxelShape getShape(BlockState state,net.minecraft.world.level.BlockGetter level,
            BlockPos pos,net.minecraft.world.phys.shapes.CollisionContext context) { return net.minecraft.world.phys.shapes.Shapes.empty(); }

    private record Inlet(int x,int z,int dx,int dz,int start) {}
    private static final List<Inlet> WINDOWS=List.of(
            new Inlet(-2,10,0,-1,2),new Inlet(3,1,0,1,4),new Inlet(-4,6,1,0,6),
            new Inlet(11,0,0,1,1),new Inlet(-11,3,0,1,2),new Inlet(15,5,-1,0,6),
            new Inlet(-14,9,0,-1,7),new Inlet(8,9,0,-1,9));
    private static final List<List<BlockPos>> CORE=waves(false), ESTATE=waves(true);
    private static List<List<BlockPos>> waves(boolean wings) {
        List<List<BlockPos>> waves=new ArrayList<>();
        for (int second=0;second<=30;second++) waves.add(new ArrayList<>());
        for (int x=-15;x<=15;x++) for (int z=0;z<=10;z++) {
            int ax=Math.abs(x);
            int roof;
            if (ax<=4 && z>=1) roof=3+(6-ax)/2;
            else if (wings && ax>=7 && z>=(x<0?3:0) && z<=9) roof=4+(6-Math.abs(ax-11))*2/3;
            else if (wings && ax>=5 && ax<=6 && (z==5 || z==6)) roof=3;
            else continue;
            for (int y=1;y<=roof;y++) {
                int at=30;
                for (var w:WINDOWS) {
                    if (!wings && Math.abs(w.x)>4) continue;
                    int distance=Math.abs(w.x-x)+Math.abs(w.z-z);
                    int spread=y==1 ? distance : 7+4*(y-2)+distance/2;
                    at=Math.min(at,w.start+spread);
                    if (distance==0 && y<=3) at=Math.min(at,w.start);
                }
                waves.get(Math.min(at,30)).add(new BlockPos(x,y,z));
            }
        }
        return waves;
    }
    static void rise(ServerLevel level,BlockPos base,boolean wings,int before,int after) {
        var water=ScarletBlocks.TRIAL_FLOOD.get().defaultBlockState();
        for (var w:WINDOWS) {
            if (!wings && Math.abs(w.x)>4) continue;
            var glass=base.offset(w.x-w.dx,3,w.z-w.dz);
            int breaker=-1-WINDOWS.indexOf(w);
            if (!level.getBlockState(glass).is(Blocks.GLASS)) continue;
            if (after>=w.start) {
                level.destroyBlockProgress(breaker,glass,-1);
                level.levelEvent(2001,glass,Block.getId(Blocks.GLASS.defaultBlockState()));
                level.setBlock(glass,water,WaterTrialHouse.FLAGS);
            } else if (after>=w.start-2) level.destroyBlockProgress(breaker,glass,after==w.start-1 ? 8 : 3);
        }
        var waves=wings?ESTATE:CORE;
        for (int s=before+1;s<=after;s++) for (var offset:waves.get(s)) {
            var pos=base.offset(offset);
            if (level.isEmptyBlock(pos)) level.setBlock(pos,water,WaterTrialHouse.FLAGS);
        }
    }
    static void drain(ServerLevel level,BlockPos base,boolean wings) {
        for (var w:WINDOWS) {
            if (!wings && Math.abs(w.x)>4) continue;
            var glass=base.offset(w.x-w.dx,3,w.z-w.dz);
            level.destroyBlockProgress(-1-WINDOWS.indexOf(w),glass,-1);
            if (level.getBlockState(glass).is(ScarletBlocks.TRIAL_FLOOD.get()))
                level.setBlock(glass,Blocks.GLASS.defaultBlockState(),WaterTrialHouse.FLAGS);
        }
        for (var wave:wings?ESTATE:CORE) for (var offset:wave) {
            var pos=base.offset(offset);
            if (level.getBlockState(pos).is(ScarletBlocks.TRIAL_FLOOD.get()))
                level.setBlock(pos,Blocks.AIR.defaultBlockState(),WaterTrialHouse.FLAGS);
        }
    }
    static void surge(ServerLevel level,BlockPos base,boolean wings,int elapsed) {
        for (var w:WINDOWS) {
            if (w.start>elapsed || (!wings && Math.abs(w.x)>4)) continue;
            double x=base.getX()+w.x+.5-w.dx*.38, y=base.getY()+3.2, z=base.getZ()+w.z+.5-w.dz*.38;
            for (int i=0;i<2+elapsed/5;i++)
                level.sendParticles(ParticleTypes.SPLASH,x+level.getRandom().nextGaussian()*.12,y+level.getRandom().nextGaussian()*.12,z,
                        0,w.dx,-.22,w.dz,.18+.007*elapsed);
            if (w.start==elapsed || (elapsed+w.start)%6==0)
                level.playSound(null,base.offset(w.x,3,w.z),SoundEvents.PLAYER_SPLASH,SoundSource.BLOCKS,.35F+elapsed*.02F,.72F);
        }
    }
}
