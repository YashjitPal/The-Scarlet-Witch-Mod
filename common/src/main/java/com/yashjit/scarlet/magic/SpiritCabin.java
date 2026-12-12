package com.yashjit.scarlet.magic;

import com.yashjit.scarlet.registry.ScarletBlocks;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;
import static com.yashjit.scarlet.magic.SpiritProp.Part.*;

/** Distances run west from the ember trail. The camp, flight clearing and cabin share one pocket. */
final class SpiritCabin {
    static final int FLAGS=WaterTrialHouse.FLAGS;
    static final BlockPos POOL=at(6,1,-2), REST=at(6,1,2), BROOM=at(9,1,0),
            GAME=at(37,2,4), TABLE=at(39,2,0), FLOOR=at(42,1,1), GIRL=at(40,1,-3),
            MOTHER=at(44,2,-2), PROTECTOR=at(41,1,3), BOY=at(38,1,-2), TOP=at(46,6,0);
    private final Map<BlockPos,BlockState> cells=new LinkedHashMap<>();
    static BlockPos at(int u,int y,int z) { return new BlockPos(-u,y,z); }
    static BlockPos build(ServerLevel level,BlockPos beyondStudio) {
        var cabin=new SpiritCabin();
        cabin.layout();
        return RoadStretch.CABIN.build(level,beyondStudio,cabin.cells);
    }
    static void restore(ServerLevel l,BlockPos b) {
        var cabin=new SpiritCabin(); cabin.layout();
        RoadStretch.CABIN.restore(l,b,cabin.cells);
        loftPassage(l,b);
    }
    private void fill(int u,int y,int z,int U,int Y,int Z,Block b) {
        for (int x=u;x<=U;x++) for(int h=y;h<=Y;h++) for(int k=z;k<=Z;k++) cells.put(at(x,h,k),b.defaultBlockState());
    }
    private void put(int u,int y,int z,Block b) { cells.put(at(u,y,z),b.defaultBlockState()); }
    private void prop(BlockPos off,SpiritProp.Part part,Direction facing) { cells.put(off,part.state(facing)); }
    private void stair(int u,int y,int z,Block b,Direction facing) {
        cells.put(at(u,y,z),b.defaultBlockState().setValue(StairBlock.FACING,facing));
    }
    private void layout() {
        var canopy=ScarletBlocks.ROAD_CANOPY.get();
        var soil=ScarletBlocks.ROAD_FOREST_SOIL.get();
        var path=ScarletBlocks.ROAD_EMBER_LEAVES.get();
        fill(0,0,-1,0,0,1,path); fill(0,1,-1,0,3,1,Blocks.AIR);
        var rng=new Random(53812);
        for (int u=1;u<=50;u++) for (int z=-10;z<=10;z++) {
            fill(u,-1,z,u,-1,z,soil); put(u,0,z,Math.abs(z-2*Math.sin(u*.16))<2.3?path:soil);
            fill(u,1,z,u,13,z,Blocks.AIR); put(u,14,z,canopy);
            if (Math.abs(z)==10 || u==50 || u==1 && Math.abs(z)>2) fill(u,1,z,u,13,z,canopy);
            else if (Math.abs(z)>=5 && (u<29 || Math.abs(z)>7) && rng.nextInt(9)==0) {
                int h=5+rng.nextInt(5);
                fill(u,1,z,u,h,z,ScarletBlocks.ROAD_ELM.get());
                fill(u,h+1,z,u,13,z,canopy);
                put(u-1,h,z,ScarletBlocks.ROAD_BOUGH.get());
            } else if (Math.abs(z)>3 && rng.nextInt(9)==0) put(u,1,z,ScarletBlocks.ROAD_FERN.get());
        }
        // Leave the main trail clear beside this optional rest stop.
        fill(8,0,4,13,0,7,soil); fill(8,1,3,13,4,7,Blocks.AIR);
        put(11,1,6,Blocks.CAMPFIRE);
        for(int u:new int[]{9,13}) for(int z=5;z<=7;z++)
            cells.put(at(u,1,z),ScarletBlocks.CAMP_LOG.get().defaultBlockState()
                    .setValue(HorizontalDirectionalBlock.FACING,u==9?Direction.WEST:Direction.EAST));
        for(int z=-8;z<=4;z++) {
            for(int u=48;u<=49;u++) prop(at(u,0,z),GOLD_LEAVES,Direction.NORTH);
            fill(48,1,z,49,4,z,Blocks.AIR);
            if(z%3==0) put(49,1,z,Blocks.FERN);
        }
        for(int z:new int[]{-6,-1,4}) {
            fill(49,3,z,49,5,z,Blocks.OAK_LEAVES);
            put(49,4,z,Blocks.OCHRE_FROGLIGHT);
        }
        prop(at(49,2,-6),RETURN_LANTERN,Direction.NORTH);
        put(49,1,-6,Blocks.STRIPPED_SPRUCE_LOG);
        fill(36,3,7,38,6,9,Blocks.AIR);
        prop(at(37,5,9),MOON,Direction.NORTH);
        // East-facing shingled lodge with a covered porch and ridge running front to back.
        fill(30,0,-6,47,0,6,Blocks.SPRUCE_PLANKS);
        fill(30,-1,-6,47,-1,6,Blocks.STONE);
        fill(33,1,-6,47,5,6,Blocks.STRIPPED_SPRUCE_WOOD);
        fill(34,1,-5,46,6,5,Blocks.AIR);
        fill(33,1,0,33,2,0,Blocks.AIR);
        var door=Blocks.SPRUCE_DOOR.defaultBlockState().setValue(DoorBlock.FACING,Direction.WEST);
        cells.put(at(33,1,0),door); cells.put(at(33,2,0),door.setValue(DoorBlock.HALF,DoubleBlockHalf.UPPER));
        for (int z=-7;z<=7;z++) {
            int roof=5+(7-Math.abs(z))/2;
            fill(29,roof,z,48,roof,z,Blocks.DARK_OAK_PLANKS);
            if (z!=0 && Math.abs(z)%2==1) for (int u=29;u<=48;u++)
                stair(u,roof,z,Blocks.DARK_OAK_STAIRS,z<0?Direction.SOUTH:Direction.NORTH);
            if (roof>5) {
                fill(33,5,z,33,roof-1,z,Blocks.SPRUCE_PLANKS);
                fill(47,5,z,47,roof-1,z,Blocks.SPRUCE_PLANKS);
            }
        }
        for (int z:new int[]{-5,5}) {
            fill(30,1,z,30,4,z,Blocks.STRIPPED_DARK_OAK_LOG);
            put(30,3,z>0?4:-4,Blocks.LANTERN);
            fill(34,3,z<0?-6:6,41,4,z<0?-6:6,Blocks.STAINED_GLASS.purple());
            for (int u:new int[]{36,39}) fill(u,3,z<0?-6:6,u,4,z<0?-6:6,Blocks.STRIPPED_SPRUCE_LOG);
        }
        for (int z:new int[]{-4,2}) {
            fill(33,2,z,33,3,z+1,Blocks.STAINED_GLASS.yellow());
            fill(32,1,z,32,1,z+1,Blocks.DARK_OAK_SLAB);
        }
        for (int z:new int[]{-5,5}) for(int u=30;u<=32;u++) {
            cells.put(at(u,1,z),Blocks.SPRUCE_FENCE.defaultBlockState().setValue(FenceBlock.EAST,true).setValue(FenceBlock.WEST,true));
            if(u==30) fill(u,1,z,u,4,z,Blocks.STRIPPED_DARK_OAK_LOG);
        }
        for(int z:new int[]{-4,-3,-2,2,3,4}) cells.put(at(30,1,z),Blocks.SPRUCE_FENCE.defaultBlockState()
                .setValue(FenceBlock.NORTH,z!=2).setValue(FenceBlock.SOUTH,z!=-2));
        for(int z:new int[]{-4,4}) cells.put(at(32,3,z),Blocks.WALL_TORCH.defaultBlockState().setValue(WallTorchBlock.FACING,Direction.EAST));
        fill(33,4,-6,33,4,6,Blocks.STRIPPED_DARK_OAK_WOOD);
        for (int u:new int[]{35,42,45}) {
            for (int z:new int[]{-4,4}) fill(u,1,z,u,5,z,Blocks.STRIPPED_DARK_OAK_LOG);
            fill(u,5,-4,u,5,4,Blocks.STRIPPED_DARK_OAK_WOOD);
            for (int z=-3;z<=3;z++) prop(at(u,4,z),GARLAND,Direction.EAST);
        }
        for(int u:new int[]{35,42}) for(int z:new int[]{-3,3}) {
            for (int y=2;y<=3;y++) prop(at(u,y,z),GARLAND,Direction.NORTH);
        }
        for(int u=36;u<=41;u++) for(int z:new int[]{-5,5})
            prop(at(u,4,z),GARLAND,Direction.NORTH);
        fill(36,1,-2,41,1,2,Blocks.CARPET.brown());
        for(int u:new int[]{35,42}) for(int z:new int[]{-4,4}) for(int y=1;y<=4;y++)
            prop(at(u,y,z),WRAPPED_POST,Direction.NORTH);
        prop(at(39,1,0),BOARD_TABLE,Direction.NORTH);
        cells.put(at(39,3,0),Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL,13));
        for(int[] seat:new int[][]{{38,0},{39,-1},{39,1},{40,0},{38,1},{40,-1}})
            prop(at(seat[0],1,seat[1]),seat[0]%2==0?FLOOR_CUSHION:STRIPED_CUSHION,Direction.NORTH);
        cells.put(at(39,2,-2),Blocks.CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES,3).setValue(CandleBlock.LIT,true));
        prop(at(39,1,-2),SHELF,Direction.SOUTH);
        prop(at(37,1,1),QUILT,Direction.WEST);
        prop(at(40,1,-2),SOFA,Direction.SOUTH);
        cells.put(TABLE,ScarletBlocks.SPIRIT_BOARD.get().defaultBlockState());
        fill(36,1,4,38,1,4,Blocks.SPRUCE_PLANKS);
        prop(GAME,BOX,Direction.NORTH); prop(at(36,2,4),LAMP,Direction.NORTH);
        prop(at(38,2,4),WATCH,Direction.NORTH);
        for (int u=37;u<=40;u++) {
            prop(at(u,1,-4),u%2==0?QUILT:SOFA,Direction.SOUTH);
            if(u>=38) prop(at(u,1,4),u%2==0?SOFA:QUILT,Direction.NORTH);
        }
        prop(at(34,1,-4),SHELF,Direction.EAST); prop(at(34,2,-4),CRT,Direction.WEST);
        prop(at(36,1,-3),SHELF,Direction.SOUTH); prop(at(36,2,-3),LAMP,Direction.SOUTH);
        prop(at(41,1,5),SHELF,Direction.NORTH); prop(at(41,2,5),LAMP,Direction.NORTH);
        prop(at(43,1,-5),SHELF,Direction.SOUTH); prop(at(43,2,-5),LAMP,Direction.SOUTH);
        // The rear stair folds into the ceiling until the session ends.
        fill(45,5,-1,45,6,0,Blocks.AIR);
        cells.put(TOP,Blocks.DARK_OAK_PLANKS.defaultBlockState());
        fill(45,7,-1,46,7,0,Blocks.DARK_OAK_PLANKS);
        fill(46,5,1,46,5,2,Blocks.SPRUCE_PLANKS);
        for(int z:new int[]{-3,3}) {
            fill(46,1,z,46,2,z,Blocks.BOOKSHELF);
            prop(at(46,3,z),SHELF,Direction.EAST);
        }
    }
    static void set(ServerLevel l,BlockPos b,BlockPos at,SpiritProp.Part part,Direction face) {
        l.setBlock(b.offset(at),part.state(face),FLAGS);
    }
    static void clear(ServerLevel l,BlockPos b,BlockPos at) { l.setBlock(b.offset(at),Blocks.AIR.defaultBlockState(),FLAGS); }
    static void lights(ServerLevel l,BlockPos b,boolean on) {
        var bulb=on?GARLAND:GARLAND_DARK;
        for(int u:new int[]{35,42,45}) for(int z=-3;z<=3;z++)
            if(u!=45 || z < -1 || z>0) set(l,b,at(u,4,z),bulb,Direction.EAST);
        for(int u:new int[]{35,42}) for(int z:new int[]{-3,3}) for(int y=2;y<=3;y++)
            set(l,b,at(u,y,z),bulb,Direction.NORTH);
        for(int u=36;u<=41;u++) for(int z:new int[]{-5,5}) set(l,b,at(u,4,z),bulb,Direction.NORTH);
        for(int u:new int[]{35,42}) for(int z:new int[]{-4,4}) for(int y=1;y<=4;y++)
            set(l,b,at(u,y,z),on?WRAPPED_POST:WRAPPED_POST_DARK,Direction.NORTH);
        var candles=b.offset(at(39,2,-2));
        var state=l.getBlockState(candles);
        if(state.is(Blocks.CANDLE)) l.setBlock(candles,state.setValue(CandleBlock.LIT,on),FLAGS);
        l.setBlock(b.offset(at(39,3,0)),on?Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL,13):Blocks.AIR.defaultBlockState(),FLAGS);
    }
    static void loftPassage(ServerLevel l,BlockPos b) {
        for(int u=47;u<=49;u++) for(int z=-1;z<=0;z++) {
            for(int y=6;y<=8;y++) clear(l,b,at(u,y,z));
            l.setBlock(b.offset(at(u,5,z)),Blocks.SPRUCE_PLANKS.defaultBlockState(),FLAGS);
        }
        // At the rear gable the trail turns south and descends around the outside of the cabin.
        var step=Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING,Direction.NORTH);
        for(int z=1;z<=8;z++) for(int u=48;u<=49;u++) {
            int y=Math.max(0,6-z);
            for(int h=1;h<y;h++) l.setBlock(b.offset(at(u,h,z)),Blocks.ROOTED_DIRT.defaultBlockState(),FLAGS);
            var surface=z<6?step:GOLD_LEAVES.state(Direction.SOUTH);
            l.setBlock(b.offset(at(u,y,z)),surface,FLAGS);
            for(int h=y+1;h<=y+3;h++) clear(l,b,at(u,h,z));
        }
        var foliage=Blocks.DARK_OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT,true);
        for(int z=0;z<=10;z++) {
            for(int y=1;y<=11;y++) {
                var margin=b.offset(at(50,y,z));
                if(l.getBlockState(margin).is(ScarletBlocks.ROAD_CANOPY.get())) {
                    var edge=(z==2 || z==7) && y<=8?Blocks.DARK_OAK_WOOD.defaultBlockState():foliage;
                    l.setBlock(margin,edge,FLAGS);
                }
                if(z>=4 && y>Math.max(0,6-z)) for(int u=48;u<=49;u++) {
                    var overhead=b.offset(at(u,y,z));
                    if(l.getBlockState(overhead).is(ScarletBlocks.ROAD_CANOPY.get())) clear(l,b,at(u,y,z));
                }
            }
        }
        l.setBlock(b.offset(at(49,8,0)),Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL,11),FLAGS);
    }
    static void exit(ServerLevel l,BlockPos b,boolean open) {
        loftHatch(l,b,open);
        if(!open) for(int u=42;u<=46;u++) for(int z=-1;z<=0;z++) clear(l,b,at(u,u-41,z));
    }
    static void loftHatch(ServerLevel l,BlockPos b,boolean open) {
        var hatch=Blocks.SPRUCE_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.HALF,Half.TOP)
                .setValue(TrapDoorBlock.OPEN,true);
        for(int u=45;u<=46;u++) for(int z=-1;z<=0;z++)
            l.setBlock(b.offset(at(u,7,z)),open?hatch.setValue(TrapDoorBlock.FACING,z==0?Direction.NORTH:Direction.SOUTH):
                    LOFT_PANEL.state(Direction.NORTH),FLAGS);
        l.setBlock(b.offset(TOP),open?Blocks.AIR.defaultBlockState():LOFT_PANEL.state(Direction.NORTH),FLAGS);
    }
    static void lowerStairs(ServerLevel l,BlockPos b,long elapsed) {
        var tread=Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING,Direction.WEST);
        for(int i=0;i<=4 && i*5<=elapsed;i++) {
            int u=46-i;
            var pos=b.offset(at(u,u-41,0));
            if(l.getBlockState(pos)==tread) continue;
            l.setBlock(pos,tread,FLAGS);
            l.setBlock(pos.north(),tread,FLAGS);
            l.playSound(null,pos,net.minecraft.sounds.SoundEvents.WOODEN_TRAPDOOR_OPEN,net.minecraft.sounds.SoundSource.BLOCKS,.65F,1.12F-i*.08F);
        }
    }
}
