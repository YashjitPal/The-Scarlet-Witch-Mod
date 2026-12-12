package com.yashjit.scarlet.magic;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import com.yashjit.scarlet.registry.ScarletBlocks;
import static com.yashjit.scarlet.magic.DivinationBlock.Part.*;

final class EarthChamber {
    static final BlockPos CHALK_POS=new BlockPos(-7,2,0), BOWL=new BlockPos(7,2,0), GLASS=new BlockPos(4,2,5),
            BED=new BlockPos(0,1,1), LOCKET=new BlockPos(-7,2,4), THREAD=new BlockPos(-5,2,-7),
            MEMORY=new BlockPos(0,1,-7), ARRIVAL=new BlockPos(0,1,-5);
    static final BlockPos[] ANCHORS={new BlockPos(-6,2,-7),new BlockPos(0,2,-8),new BlockPos(6,2,-7)};
    static final int CIRCUIT=600;
    static final BlockPos HATCH=new BlockPos(0,8,9);
    private EarthChamber() {}
    static AABB bounds(BlockPos b) { return AABB.encapsulatingFullBlocks(b.offset(-10,0,-10),b.offset(10,9,10)); }
    static BlockPos build(ServerLevel l,BlockPos heart) {
        for(int shift:new int[]{0,48,-48,96,-96}) {
            var b=heart.offset(shift,3,-64);
            var min=b.offset(-10,-1,-10); var max=b.offset(10,9,10);
            if(!l.isInWorldBounds(min) || !l.isInWorldBounds(max) || !l.getWorldBorder().isWithinBounds(min)
                    || !l.getWorldBorder().isWithinBounds(max) || !BlockPos.betweenClosedStream(min,max).allMatch(l::isEmptyBlock)) continue;
            furnish(l,b); return b;
        }
        return null;
    }
    static void furnish(ServerLevel l,BlockPos b) {
        for(int x=-10;x<=10;x++) for(int z=-10;z<=10;z++) {
            put(l,b,x,-1,z,Blocks.BEDROCK.defaultBlockState());
            put(l,b,x,0,z,ScarletBlocks.MORGUE_SLATE.get().defaultBlockState());
            for(int y=1;y<=9;y++) {
                boolean wall=Math.abs(x)>=9 || Math.abs(z)>=9;
                int horizontal=Math.abs(x)>=9?z:x;
                boolean joint=y%2==1;
                var panel=switch(Math.floorMod(horizontal,4)) {
                    case 0 -> joint?STEEL_CORNER:STEEL_EDGE;
                    case 1 -> joint?STEEL_LIT_JOINT:STEEL_LIT;
                    case 2 -> joint?STEEL_FADE_JOINT:STEEL_FADE;
                    default -> joint?STEEL_JOINT:STEEL;
                };
                var state=wall?(panel==STEEL?ScarletBlocks.MORGUE_STEEL.get().defaultBlockState():panel.state()):Blocks.AIR.defaultBlockState();
                if(y>=7) state=Blocks.CONCRETE.black().defaultBlockState();
                put(l,b,x,y,z,state);
            }
        }
        for(int x:new int[]{-5,0,5}) {
            for(int side:new int[]{-1,1}) for(int y=1;y<=3;y++)
                put(l,b,x+side,y,-8,ScarletBlocks.MORGUE_STEEL.get().defaultBlockState());
            for(int y=2;y<=3;y++) put(l,b,x,y,-8,DRAWER.state());
            put(l,b,x,4,-8,Blocks.POLISHED_DEEPSLATE_SLAB.defaultBlockState());
        }
        bags(l,b,false);
        gate(l,b,false);
        station(l,b,CHALK_POS,CHALK);
        for(int x:new int[]{-7,7}) for(int z:new int[]{-5,3}) {
            put(l,b,x,4,z,Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL,8));
        }
        ceiling(l,b);
        lights(l,b,0);
    }
    static void bags(ServerLevel l,BlockPos b,boolean open) {
        for(int x:new int[]{-5,0,5}) {
            int mode=open?MorgueCabinet.EMPTY:MorgueCabinet.CLOSED;
            put(l,b,x,1,-8,MorgueCabinet.state(false,Direction.SOUTH,mode));
            put(l,b,x,1,-7,open?MorgueCabinet.state(true,Direction.SOUTH,mode):Blocks.AIR.defaultBlockState());
        }
    }
    static void deliver(ServerLevel l,BlockPos b) {
        for(int x:new int[]{-5,0,5}) {
            var p=b.offset(x,1,-8); var s=l.getBlockState(p);
            if(s.is(ScarletBlocks.MORGUE_CABINET.get())) MorgueCabinet.start(l,p,s);
        }
    }
    static void ritual(ServerLevel l,BlockPos b) {
        for(var p:ANCHORS) station(l,b,p,SPIRIT_ANCHOR);
        station(l,b,BOWL,WASHBOWL); station(l,b,GLASS,SCRYING_GLASS);
    }
    static void crack(ServerLevel l,BlockPos b) {
        for(var p:new BlockPos[]{BED.west(),BED.east(),BED.east(2).north(),BED.west(2).south()})
            DivinationCastle.set(l,b.offset(p),FISSURE.state());
        DivinationCastle.set(l,b.offset(BED),EARTH_BED.state());
        station(l,b,LOCKET,SEED_LOCKET);
    }
    static void station(ServerLevel l,BlockPos b,BlockPos p,DivinationBlock.Part part) {
        DivinationCastle.set(l,b.offset(p).below(),STEEL.state());
        DivinationCastle.set(l,b.offset(p),part.state());
    }
    static final int TUBES=48;
    static void ceiling(ServerLevel l,BlockPos b) {
        // A pair of mounting tracks surrounds the recessed, copper-faced hub.
        for(int x=-8;x<=8;x++) for(int z=-8;z<=8;z++) {
            int dz=z+1, radius=x*x+dz*dz;
            var tile=Blocks.SMOOTH_BASALT;
            if(radius<=2) tile=Blocks.CHISELED_COPPER.weathering().unaffected();
            else if(radius<=5 || radius>=16 && radius<=22 || radius>=48 && radius<=60)
                tile=Blocks.POLISHED_BLACKSTONE_BRICKS;
            else if(x%4==0 || dz%4==0) tile=Blocks.POLISHED_DEEPSLATE;
            put(l,b,x,7,z,tile.defaultBlockState());
        }
    }
    static int spent(int time) { return Math.clamp(time*TUBES/(5*CIRCUIT),0,TUBES); }
    static void lights(ServerLevel l,BlockPos b,int extinguished) {
        // Both wheels face downward. The outer wheel has twice as many tubes as the inner.
        for(int ring=0;ring<2;ring++) {
            int count=ring==0?16:32;
            double radius=ring==0?3:6.65;
            for(int i=0;i<count;i++) {
                double angle=2*Math.PI*i/count;
                int x=(int)Math.round(radius*Math.sin(angle)), z=(int)Math.round(radius*Math.cos(angle))-1;
                int axis=(int)Math.round(i*16.0/count)%8;
                int order=((ring==0?i:16+i)*17)%TUBES;
                put(l,b,x,6,z,ScarletBlocks.RADIAL_LIGHT.get().defaultBlockState()
                        .setValue(com.yashjit.scarlet.decor.RadialGrowLight.ANGLE,axis)
                        .setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT,order>=extinguished));
            }
        }
    }
    static void gate(ServerLevel l,BlockPos b,boolean open) {
        if(open) for(int i=0;i<5;i++) for(int x=-1;x<=1;x++) {
            for(int y=1;y<=i;y++) put(l,b,x,y,5+i,STEEL.state());
            put(l,b,x,i+1,5+i,Blocks.POLISHED_ANDESITE_STAIRS.defaultBlockState().setValue(StairBlock.FACING,Direction.SOUTH));
            for(int y=i+2;y<=i+4;y++) put(l,b,x,y,5+i,Blocks.AIR.defaultBlockState());
        }
        // Preserve two blocks of headroom over the last tread.
        for(int x=-1;x<=1;x++) for(int y=6;y<=8;y++)
            put(l,b,x,y,9,open?Blocks.AIR.defaultBlockState():STEEL.state());
        for(int y=6;y<=8;y++) for(int x=-1;x<=1;x++) put(l,b,x,y,10,open?Blocks.OCHRE_FROGLIGHT.defaultBlockState():STEEL.state());
        if(open) {
            put(l,b,0,9,9,Blocks.LIGHT.defaultBlockState());
            var ladder=Blocks.LADDER.defaultBlockState().setValue(net.minecraft.world.level.block.LadderBlock.FACING,Direction.NORTH);
            for(int y=6;y<=7;y++) put(l,b,0,y,9,ladder);
            DivinationCastle.set(l,b.offset(HATCH),RETURN_HATCH.state());
        }
    }
    private static void put(ServerLevel l,BlockPos b,int x,int y,int z,BlockState s) {
        var at=b.offset(x,y,z);
        if(l.getBlockState(at)!=s && l.getBlockEntity(at)==null) DivinationCastle.set(l,at,s);
    }
}
