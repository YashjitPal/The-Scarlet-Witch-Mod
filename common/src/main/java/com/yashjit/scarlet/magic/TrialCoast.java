package com.yashjit.scarlet.magic;

import com.yashjit.scarlet.registry.ScarletBlocks;
import java.util.Map;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** A sunset beach beyond the last trees. All offsets here are relative to the end of the forest. */
public final class TrialCoast {
    public static final int START=-6, WIDTH=33, DEPTH=57, HEIGHT=25, PORCH=27;

    static void build(ServerLevel level,BlockPos heart,int end,Map<BlockPos,BlockState> forest) {
        build(level,heart,end,forest,false);
    }
    static void build(ServerLevel level,BlockPos heart,int end,Map<BlockPos,BlockState> forest,boolean restore) {
        var sand=ScarletBlocks.DUNE_SAND.get().defaultBlockState();
        var air=Blocks.AIR.defaultBlockState();
        var shore=heart.south(end);
        var random=new Random(527941);
        var sample=new BlockPos.MutableBlockPos();
        var local=new BlockPos.MutableBlockPos();
        for (int z=START;z<=DEPTH;z++) {
            int width=width(z);
            for (int x=-width;x<=width;x++) {
                double track=Math.sin((z+4)*.16)*2.3;
                double fromTrack=Math.abs(x-track);
                double ripple=Math.sin(x*.37+z*.22)+Math.sin(z*.4-x*.19)*.72+Math.sin(x*.15-z*.31)*.54;
                double bank=Math.min(1,Math.max(0,(fromTrack-2.6)/5));
                int dune=(int)Math.floor(bank*Math.max(0,1.25+ripple*.7));
                if (z>=PORCH-3 && z<=PORCH+17 && Math.abs(x)<=18) dune=0;
                boolean sea=z>=49+(int)Math.round(Math.sin(x*.22)*1.6);
                boolean plant=!sea && fromTrack>2.5 && random.nextFloat()<(dune>=2 ? .33 : .115);
                boolean innerForest=z==START && Math.abs(x)<width;
                for (int y=-2;y<=HEIGHT;y++) {
                    sample.set(shore.getX()+x,shore.getY()+y,shore.getZ()+z);
                    local.set(x,y,end+z);
                    BlockState before=level.getBlockState(sample);
                    BlockState expected=forest.get(local);
                    if (!restore && (expected!=null ? before!=expected : !natural(before))) continue;
                    BlockState state;
                    if (innerForest && y>6) state=ScarletBlocks.ROAD_CANOPY.get().defaultBlockState();
                    else if (y==-2) state=Blocks.BEDROCK.defaultBlockState();
                    else if (y==HEIGHT || Math.abs(x)==width || z==DEPTH ||
                            (z>START && Math.abs(x)>width(z-1) && y>0)) {
                        if (y<=dune) state=sand;
                        else if (z<1 && y<8) state=ScarletBlocks.ROAD_CANOPY.get().defaultBlockState();
                        else state=sky(x,y,z);
                    } else if (sea && y==0) state=Blocks.WATER.defaultBlockState();
                    else if (y<=dune && (!sea || y<0)) state=sand;
                    else if (y==dune+1 && plant) state=(random.nextFloat()<.18 ? Blocks.DEAD_BUSH : Blocks.SHORT_DRY_GRASS).defaultBlockState();
                    else if (y==6 && Math.floorMod(x,7)==0 && Math.floorMod(z,7)==0)
                        state=Blocks.LIGHT.defaultBlockState().setValue(BlockStateProperties.LEVEL,15);
                    else state=air;
                    if (state!=before) level.setBlock(sample,state,WaterTrialHouse.FLAGS);
                }
            }
        }
    }
    public static int width(int z) {
        return Math.min(WIDTH,6+(z-START)*3);
    }
    static void coverEntrance(ServerLevel l,BlockPos shore,int radius) {
        var canopy=ScarletBlocks.ROAD_CANOPY.get().defaultBlockState();
        for(int z=START-2;z<=START;z++) for(int x=-radius;x<=radius;x++) {
            int sill=Math.abs(x)<=3 ? 7 : Math.abs(x)<=5 ? 6 : 3;
            for(int y=sill;y<=HEIGHT;y++) {
                var p=shore.offset(x,y,z);
                var s=l.getBlockState(p);
                if(s.isAir() || s.is(ScarletBlocks.COAST_SKY.get()) || s.is(Blocks.LIGHT))
                    l.setBlock(p,canopy,WaterTrialHouse.FLAGS);
            }
        }
    }
    static boolean natural(BlockState state) {
        return state.isAir() || state.is(BlockTags.BASE_STONE_OVERWORLD) || state.is(BlockTags.ORES) || state.is(BlockTags.BASE_STONE_NETHER)
                || state.is(Blocks.END_STONE) || state.is(Blocks.WATER) || state.is(Blocks.LAVA)
                || state.is(BlockTags.DIRT) || state.is(BlockTags.SAND) || state.is(Blocks.GRAVEL)
                || state.is(Blocks.RAW_COPPER_BLOCK) || state.is(Blocks.RAW_IRON_BLOCK);
    }
    private static BlockState sky(int x,int y,int z) {
        // Elevation and azimuth are continuous across the walls and ceiling.
        double azimuth=Math.atan2(x,z-18.0);
        double elevation=Math.atan2(y-2.0,Math.hypot(x,z-18.0));
        double sunAngle=Math.abs(azimuth+.56);
        double haze=Math.exp(-sunAngle*sunAngle*2.5);
        double clouds=Math.sin(azimuth*8+elevation*13)+.6*Math.sin(azimuth*19-elevation*31);
        double tone=20-21*elevation+6*haze+Math.min(0,clouds)*2.6;
        if (sunAngle<.057 && Math.abs(elevation-.19)<.057) tone=31;
        else tone+=3*Math.exp(-11*Math.hypot(sunAngle,elevation-.19));
        return ScarletBlocks.COAST_SKY.get().defaultBlockState().setValue(CoastSkyBlock.TONE,(int)Math.clamp(Math.round(tone),0,31));
    }
    private TrialCoast() {}
}
