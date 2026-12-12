package com.yashjit.scarlet.magic;

import com.yashjit.scarlet.registry.ScarletBlocks;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import static com.yashjit.scarlet.magic.WaterTrialBlock.Fixture.*;

/** Coordinates start on the porch floor. The oven tunnel comes out beyond the kitchen. */
final class WaterTrialHouse {
    static final BlockPos DOOR = new BlockPos(0,1,0);
    static final BlockPos OVEN_POS = new BlockPos(3,1,11);
    static final BlockPos BASIN = new BlockPos(0,1,8);
    static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private final Map<BlockPos,BlockState> plan = new LinkedHashMap<>();

    static BlockState prop(WaterTrialBlock.Fixture fixture) {
        return ScarletBlocks.WATER_TRIAL.get().defaultBlockState().setValue(WaterTrialBlock.FIXTURE,fixture);
    }

    static void restoreForest(ServerLevel level, BlockPos heart, BlockPos porch, Map<BlockPos,BlockState> forest) {
        var house = new WaterTrialHouse();
        house.draw();
        house.plan.forEach((offset,old) -> {
            var world = porch.offset(offset);
            var actual=level.getBlockState(world);
            boolean door=offset.getX()==0 && offset.getZ()==0 && (offset.getY()==1 || offset.getY()==2);
            boolean oven=offset.equals(OVEN_POS) || offset.equals(OVEN_POS.above());
            boolean tide=offset.getZ()==12 && offset.getX()>=-4 && offset.getX()<=1 && offset.getY()>=1 && offset.getY()<=4
                    && (actual.is(ScarletBlocks.TRIAL_FLOOD.get()) || actual.is(Blocks.DYED_TERRACOTTA.lightBlue()) || actual.is(Blocks.CONCRETE.blue()) || actual.is(Blocks.STAINED_GLASS.lightBlue()));
            if (actual==old || ((door || oven) && actual.isAir()) || tide || (offset.equals(BASIN) && actual==prop(ANTIDOTE))) {
                var tree=forest.get(world.subtract(heart));
                if (tree!=null) level.setBlock(world,tree,FLAGS);
            }
        });
    }

    static void build(ServerLevel level,BlockPos porch,boolean complete) {
        var house=new WaterTrialHouse();
        house.draw();
        house.wings();
        house.box(-1,5,0,1,6,0,Blocks.GLASS);
        house.box(0,7,0,0,7,0,Blocks.PALE_OAK_PLANKS);
        house.box(-1,5,2,1,5,2,Blocks.OCHRE_FROGLIGHT);
        // Beach sand continues right up to the veranda.
        house.plan.entrySet().removeIf(e -> e.getValue().is(ScarletBlocks.ROAD_EMBER_LEAVES.get()));
        house.plan.forEach((offset,state) -> level.setBlock(porch.offset(offset),state,FLAGS));
        if (complete) {
            door(level,porch,true);
            level.setBlock(porch.offset(BASIN),prop(ANTIDOTE),FLAGS);
            level.setBlock(porch.offset(OVEN_POS),prop(OVEN_OPEN),FLAGS);
        }
    }

    private void box(int x1,int y1,int z1,int x2,int y2,int z2,Block block) {
        for (var p : BlockPos.betweenClosed(x1,y1,z1,x2,y2,z2)) plan.put(p.immutable(),block.defaultBlockState());
    }
    private void fixture(int x,int y,int z,WaterTrialBlock.Fixture fixture) {
        plan.put(new BlockPos(x,y,z),prop(fixture));
    }
    private void draw() {
        box(-6,1,-2,6,8,12,Blocks.AIR);
        box(-5,0,0,5,0,11,Blocks.STRIPPED_OAK_WOOD);
        box(-5,0,-2,5,0,-1,Blocks.BIRCH_PLANKS);
        box(-2,0,-3,2,0,-3,Blocks.SMOOTH_SANDSTONE);
        box(-2,1,-3,2,3,-3,Blocks.AIR);
        for (int z=-6;z<-2;z++) {
            int width=-z;
            box(-width,1,z,width,4,z,Blocks.AIR);
            box(-width,0,z,width,0,z,ScarletBlocks.ROAD_EMBER_LEAVES.get());
        }
        for (int side : new int[]{-1,1}) {
            box(side*4,1,-2,side*4,1,-2,Blocks.POTTED_FERN);
            box(side*5,1,-3,side*5,1,-3,Blocks.FLOWERING_AZALEA);
        }
        // Shingle siding, white corner boards, paneled shutters, and a deep covered front porch.
        for (int x : new int[]{-5,5}) {
            box(x,1,0,x,4,11,Blocks.DYED_TERRACOTTA.cyan());
            for (int z : new int[]{0,4,8,11}) box(x,1,z,x,4,z,Blocks.SMOOTH_QUARTZ);
            for (int z : new int[]{2,6,9}) box(x,2,z,x,3,z+1,Blocks.GLASS);
            box(x,1,-2,x,3,-2,Blocks.SMOOTH_QUARTZ);
            box(x,4,-2,x,4,11,Blocks.BIRCH_PLANKS);
        }
        box(-4,1,0,4,4,0,Blocks.DYED_TERRACOTTA.cyan());
        for (int x : new int[]{-3,3}) {
            box(x,2,0,x,3,0,Blocks.GLASS);
            box(x-1,2,0,x-1,3,0,Blocks.STRIPPED_SPRUCE_WOOD);
            box(x+1,2,0,x+1,3,0,Blocks.STRIPPED_SPRUCE_WOOD);
        }
        plan.put(DOOR,prop(MOON));
        fixture(0,2,0,MOON_TOP);
        for (int x : new int[]{-2,2}) box(x,3,-1,x,3,-1,Blocks.LANTERN);
        box(-5,4,-2,5,4,-1,Blocks.SMOOTH_QUARTZ);
        // Stepped gable with a lit transom facing the forest.
        for (int x=-6;x<=6;x++) {
            int y=5+(6-Math.abs(x))/2;
            box(x,y,-1,x,y,11,Blocks.DEEPSLATE_TILES);
            if (Math.abs(x)<=5) box(x,y-1,0,x,y-1,11,Blocks.BIRCH_PLANKS);
            if (Math.abs(x)<=4) {
                box(x,5,0,x,y-1,0,Math.abs(x)<=1 ? Blocks.OCHRE_FROGLIGHT : Blocks.BIRCH_PLANKS);
                box(x,5,11,x,y-1,11,Blocks.BIRCH_PLANKS);
            }
        }
        // The rising tide is visible through the living room's sea-facing window.
        box(-5,1,11,5,5,11,Blocks.SMOOTH_QUARTZ);
        for (int x=-4;x<=1;x++) {
            int top=(x==-4 || x==1) ? 3 : 4;
            box(x,2,11,x,top,11,Blocks.GLASS);
        }
        box(-4,1,2,-4,1,5,Blocks.WOOL.lightBlue());
        for (int z=2;z<=5;z++) box(-4,2,z,-4,2,z,z%2==0 ? Blocks.CARPET.lightBlue() : Blocks.CARPET.white());
        for (int z=2;z<=5;z++) plan.put(new BlockPos(-3,1,z),Blocks.BIRCH_STAIRS.defaultBlockState().setValue(StairBlock.FACING,Direction.WEST));
        box(-2,1,3,1,1,5,Blocks.CARPET.white());
        box(-1,1,4,0,1,4,Blocks.DARK_OAK_SLAB);
        for (int x : new int[]{-4,4}) {
            box(x,1,1,x,1,1,Blocks.STRIPPED_OAK_WOOD);
            box(x,2,1,x,2,1,Blocks.OCHRE_FROGLIGHT);
        }
        box(2,1,3,4,1,3,Blocks.SMOOTH_SANDSTONE);
        fixture(2,2,3,INVITATION);
        fixture(4,2,3,WINE);
        box(-2,1,8,2,1,8,Blocks.SMOOTH_QUARTZ);
        plan.put(BASIN,prop(SINK));
        box(-4,1,7,-4,1,10,Blocks.BIRCH_PLANKS);
        box(4,1,6,4,1,9,Blocks.BIRCH_PLANKS);
        fixture(-4,2,7,HONEY);
        fixture(-4,2,10,SEED);
        fixture(4,2,6,OIL);
        fixture(4,2,9,JELLY);
        fixture(-2,2,8,VIAL);
        box(0,5,7,0,5,7,Blocks.OCHRE_FROGLIGHT);
        box(-2,5,3,-2,5,3,Blocks.OCHRE_FROGLIGHT);
        plan.put(OVEN_POS,prop(OVEN));
        plan.put(OVEN_POS.above(),prop(OVEN_HOOD));
        box(2,0,12,4,0,14,Blocks.DARK_OAK_PLANKS);
        box(2,1,12,4,3,14,Blocks.STRIPPED_DARK_OAK_WOOD);
        box(3,1,12,3,2,14,Blocks.AIR);
        box(-5,0,15,5,0,15,ScarletBlocks.ROAD_EMBER_LEAVES.get());
        box(-5,1,15,5,3,15,Blocks.AIR);
    }
    private void wings() {
        for (int side : new int[]{-1,1}) {
            int middle=side*11, front=side<0 ? 2 : -1, back=10;
            var siding=Blocks.PALE_OAK_PLANKS;
            box(middle-5,0,front,middle+5,0,back,Blocks.STRIPPED_OAK_WOOD);
            for (int z : new int[]{front,back}) {
                box(middle-5,1,z,middle+5,5,z,siding);
                for (int bay : new int[]{-3,0,3}) {
                    box(middle+bay,2,z,middle+bay+1,3,z,Blocks.GLASS);
                    box(middle+bay,1,z,middle+bay+1,1,z,Blocks.SMOOTH_SANDSTONE);
                }
                for (int x : new int[]{middle-5,middle+5}) box(x,1,z,x,5,z,Blocks.STRIPPED_BIRCH_WOOD);
            }
            for (int x : new int[]{middle-5,middle+5}) {
                box(x,1,front+1,x,5,back-1,siding);
                for (int z=front+2;z<back-2;z+=4) box(x,2,z,x,3,z+1,Blocks.GLASS);
            }
            // Cross gables step forward on either side of the moon door.
            for (int dx=-6;dx<=6;dx++) {
                int eave=6+(6-Math.abs(dx))*2/3, x=middle+dx;
                box(x,eave-1,front-1,x,eave-1,back+1,Blocks.PALE_OAK_PLANKS);
                box(x,eave,front-1,x,eave,back+1,Blocks.DEEPSLATE_TILE_SLAB);
                for (int z : new int[]{front,back}) if (Math.abs(dx)<5)
                    box(x,5,z,x,eave-2,z,Math.abs(dx)<=1 ? Blocks.GLASS : siding);
            }
            int chimney=middle+2*side;
            box(chimney,6,4,chimney+1,14,5,Blocks.BRICKS);
            box(chimney,14,4,chimney+1,14,5,Blocks.POLISHED_ANDESITE_SLAB);
            box(middle-5,0,front-2,middle+5,0,front-1,Blocks.BIRCH_PLANKS);
            box(middle-5,4,front-2,middle+5,4,front-1,Blocks.PALE_OAK_SLAB);
            for (int post : new int[]{-5,0,5}) box(middle+post,1,front-2,middle+post,3,front-2,Blocks.BIRCH_FENCE);
            box(Math.min(side*5,side*6),1,5,Math.max(side*5,side*6),3,6,Blocks.AIR);
            box(middle,5,5,middle,5,5,Blocks.OCHRE_FROGLIGHT);
        }
        // West reading room and east dining room share the original working kitchen.
        box(-15,1,9,-8,2,9,Blocks.BOOKSHELF);
        box(-14,1,5,-11,1,5,Blocks.CARPET.lightBlue());
        for (int z=4;z<=7;z++) plan.put(new BlockPos(-15,1,z),Blocks.BIRCH_STAIRS.defaultBlockState().setValue(StairBlock.FACING,Direction.WEST));
        box(10,1,3,10,1,6,Blocks.OAK_FENCE);
        box(9,2,3,11,2,6,Blocks.DARK_OAK_SLAB);
        for (int z : new int[]{3,5}) for (int x : new int[]{8,12})
            plan.put(new BlockPos(x,1,z),Blocks.BIRCH_STAIRS.defaultBlockState().setValue(StairBlock.FACING,x==8 ? Direction.WEST : Direction.EAST));
        box(13,1,9,15,1,9,Blocks.BIRCH_PLANKS);
        fixture(14,2,9,OIL);
        fixture(-9,2,8,JELLY);
        box(-9,1,8,-9,1,8,Blocks.BIRCH_PLANKS);
        // The oven's steel throat is closed to the exterior. Walking through its far end returns to the Road.
        box(2,0,12,4,0,16,Blocks.SMOOTH_STONE);
        box(2,1,12,4,3,16,Blocks.POLISHED_DEEPSLATE);
        box(3,1,12,3,2,15,Blocks.AIR);
        box(3,1,16,3,2,16,Blocks.TINTED_GLASS);
        box(3,2,17,3,2,17,ScarletBlocks.ROAD_CANOPY.get());
    }
    static void door(ServerLevel level,BlockPos base,boolean open) {
        for (int y=1;y<=2;y++)
            level.setBlock(base.offset(0,y,0),prop(open ? (y==1 ? MOON_OPEN : MOON_TOP_OPEN) : (y==1 ? MOON : MOON_TOP)),FLAGS);
    }
    static void tide(ServerLevel level,BlockPos base,int height) {
        for (int y=1;y<=5;y++) for (int x=-4;x<=1;x++) {
            var pos=base.offset(x,y,12);
            var current=level.getBlockState(pos);
            if (current.isAir() || current.is(ScarletBlocks.TRIAL_FLOOD.get()) || current.is(Blocks.CONCRETE.blue())
                    || current.is(Blocks.STAINED_GLASS.lightBlue()) || current.is(Blocks.DYED_TERRACOTTA.lightBlue())) {
                var block=y<=height ? ScarletBlocks.TRIAL_FLOOD.get() : Blocks.AIR;
                if (!current.is(block)) level.setBlock(pos,block.defaultBlockState(),FLAGS);
            }
        }
    }
}
