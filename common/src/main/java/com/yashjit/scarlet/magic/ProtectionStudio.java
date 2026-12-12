package com.yashjit.scarlet.magic;

import com.yashjit.scarlet.registry.ScarletBlocks;
import com.yashjit.scarlet.Scarlet;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.decoration.painting.Painting;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

final class ProtectionStudio {
    static final int LENGTH=16;
    static final int DECOR_VERSION=1;
    private final Map<BlockPos,BlockState> blocks=new LinkedHashMap<>();

    static BlockPos build(ServerLevel level,BlockPos coastEnd) {
        var studio=new ProtectionStudio();
        studio.layout(-3);
        studio.furnish();
        var base=RoadStretch.STUDIO.build(level,coastEnd,studio.blocks);
        if(base!=null) hangGallery(level,base);
        return base;
    }
    static void restore(ServerLevel l,BlockPos b) {
        var studio=new ProtectionStudio();
        studio.layout(-3); studio.furnish();
        RoadStretch.STUDIO.restore(l,b,studio.blocks);
        hangGallery(l,b);
    }
    private void fill(int x,int y,int z,int endX,int endY,int endZ,Block block) {
        for (var p:BlockPos.betweenClosed(x,y,z,endX,endY,endZ)) blocks.put(p.immutable(),block.defaultBlockState());
    }
    private void layout(int join) {
        fill(join,0,-1,-1,0,1,ScarletBlocks.ROAD_EMBER_LEAVES.get());
        fill(join,1,-1,-1,3,1,Blocks.AIR);
        fill(-3,0,-3,-1,0,3,Blocks.DARK_OAK_PLANKS);
        fill(-3,1,-3,-1,5,3,Blocks.AIR);
        for (int side:new int[]{-3,3}) {
            fill(-2,1,side,-2,3,side,Blocks.STRIPPED_SPRUCE_LOG);
            fill(-2,4,side,-2,4,side,Blocks.LANTERN);
        }
        fill(0,0,-6,LENGTH,7,6,Blocks.DARK_OAK_PLANKS);
        fill(1,1,-5,LENGTH-1,6,5,Blocks.AIR);
        fill(-1,5,-4,1,5,4,Blocks.POLISHED_BLACKSTONE_SLAB);
        fill(0,1,-1,0,2,1,Blocks.AIR);
        for (int side:new int[]{-1,1}) {
            int wall=6*side;
            fill(1,2,wall,15,4,wall,Blocks.DYED_TERRACOTTA.orange());
            for (int x=2;x<=14;x+=4) {
                fill(x,2,wall,x,4,wall,Blocks.STRIPPED_SPRUCE_WOOD);
                fill(x,4,5*side,x,4,5*side,Blocks.OCHRE_FROGLIGHT);
            }
            fill(0,1,3*side,0,3,3*side,Blocks.STAINED_GLASS.orange());
        }
        // The glass booth overlooks the live room through a wide mixing window.
        fill(3,1,-5,3,4,-2,Blocks.STRIPPED_SPRUCE_WOOD);
        fill(3,2,-5,3,3,-2,Blocks.GLASS);
        fill(1,1,-4,2,1,-2,Blocks.POLISHED_BLACKSTONE);
        fill(7,1,-4,13,1,4,Blocks.CARPET.red());
        for (int z:new int[]{-4,4}) {
            fill(14,1,z,14,3,z,Blocks.BLACKSTONE);
            fill(13,2,z,13,2,z,Blocks.NOTE_BLOCK);
        }
        fill(8,6,-4,12,6,4,Blocks.DYED_TERRACOTTA.yellow());
        for (int x:new int[]{7,13}) fill(x,5,-5,x,5,5,Blocks.STRIPPED_DARK_OAK_WOOD);
        for (int z:new int[]{-3,0,3}) fill(10,5,z,10,5,z,Blocks.SHROOMLIGHT);
        for (var part:StudioBlock.Part.values()) blocks.put(part.offset,part.state());
        fill(LENGTH,1,0,LENGTH,2,0,Blocks.CHISELED_POLISHED_BLACKSTONE);
        fill(LENGTH+1,0,-1,LENGTH+2,3,1,ScarletBlocks.ROAD_CANOPY.get());
        fill(LENGTH+1,1,0,LENGTH+1,2,0,Blocks.AIR);
        fill(LENGTH+1,0,0,LENGTH+1,0,0,ScarletBlocks.ROAD_EMBER_LEAVES.get());
    }
    static void openExit(ServerLevel level,BlockPos porch) {
        pianoLid(level,porch,true);
    }
    static void closeExit(ServerLevel level,BlockPos porch) {
        pianoLid(level,porch,false);
        for (int y=1;y<=2;y++) level.setBlock(porch.offset(LENGTH,y,0),Blocks.CHISELED_POLISHED_BLACKSTONE.defaultBlockState(),WaterTrialHouse.FLAGS);
    }
    static void pianoLid(ServerLevel level,BlockPos porch,boolean open) {
        var piano=StudioBlock.Part.PIANO;
        var pos=porch.offset(piano.offset);
        var state=level.getBlockState(pos);
        if (state.is(piano.state().getBlock()) && state.getValue(StudioBlock.PART)==piano && state.getValue(StudioBlock.OPEN)!=open)
            level.setBlock(pos,state.setValue(StudioBlock.OPEN,open),WaterTrialHouse.FLAGS);
    }

    private void face(int x,int y,int z,Block block,Direction facing) {
        blocks.put(new BlockPos(x,y,z),block.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING,facing));
    }

    private void furnish() {
        var stone=ScarletBlocks.STUDIO_FIELDSTONE.get();
        var pendant=ScarletBlocks.GLOBE_PENDANT.get();
        for (int z=-5;z<=5;z++) {
            if (z < -2 || z > 1) fill(0,1,z,0,4,z,stone);
        }
        for (int z:new int[]{-2,1}) {
            for (int y=1;y<=3;y++) blocks.put(new BlockPos(0,y,z),ScarletBlocks.RIBBON_GLASS.get().defaultBlockState()
                    .setValue(HorizontalDirectionalBlock.FACING,z<0 ? Direction.WEST : Direction.EAST)
                    .setValue(com.yashjit.scarlet.decor.RibbonGlass.SECTION,y-1));
        }
        for (int z=-1;z<=0;z++) {
            var leaf=ScarletBlocks.MOON_DIAL_DOOR.get().defaultBlockState().setValue(DoorBlock.FACING,Direction.EAST)
                    .setValue(DoorBlock.HINGE,z==-1 ? DoorHingeSide.LEFT : DoorHingeSide.RIGHT);
            blocks.put(new BlockPos(0,1,z),leaf.setValue(DoorBlock.HALF,DoubleBlockHalf.LOWER));
            blocks.put(new BlockPos(0,2,z),leaf.setValue(DoorBlock.HALF,DoubleBlockHalf.UPPER));
            fill(0,3,z,0,3,z,Blocks.STRIPPED_DARK_OAK_WOOD);
        }
        for (int x=2;x<=14;x+=4) {
            fill(x,4,-5,x,4,-5,Blocks.AIR);
            fill(x,4,5,x,4,5,Blocks.AIR);
        }
        fill(4,1,-6,15,5,-6,stone);
        fill(16,1,2,16,4,5,stone);
        for (int x=4;x<=13;x++) {
            for (int y=2;y<=4;y++) face(x,y,6,ScarletBlocks.JEWEL_GLASS.get(),Direction.NORTH);
        }
        for (int z:new int[]{-3,0,3}) fill(10,5,z,10,5,z,Blocks.AIR);
        // Lower the central pendants on timber rails beneath the taller ceiling.
        for (int x:new int[]{5,10,14}) {
            fill(x,6,-4,x,6,4,Blocks.STRIPPED_DARK_OAK_WOOD);
            for (int z:new int[]{-3,0,3}) face(x,5,z,pendant,(x+z)%2==0 ? Direction.NORTH : Direction.EAST);
        }
        for (int x:new int[]{3,4,7,8,11,12}) face(x,1,5,ScarletBlocks.STUDIO_LOUNGE_CHAIR.get(),Direction.NORTH);
        for (int x:new int[]{5,9}) face(x,1,4,ScarletBlocks.STUDIO_COCKTAIL_TABLE.get(),Direction.NORTH);
    }

    private static void hangGallery(ServerLevel level,BlockPos porch) {
        hang(level,porch.offset(5,3,-5),Direction.SOUTH,"the_summons");
        hang(level,porch.offset(8,3,-5),Direction.SOUTH,"the_singer");
        hang(level,porch.offset(11,3,-5),Direction.SOUTH,"the_binding");
        hang(level,porch.offset(15,3,2),Direction.WEST,"the_watchfire");
    }

    private static void hang(ServerLevel level,BlockPos pos,Direction face,String name) {
        var key=ResourceKey.create(Registries.PAINTING_VARIANT,Scarlet.id(name));
        level.registryAccess().lookupOrThrow(Registries.PAINTING_VARIANT).get(key).ifPresent(variant -> {
            var painting=new Painting(level,pos,face,variant);
            if (painting.survives()) level.addFreshEntity(painting);
        });
    }

    static void upgrade(ServerLevel level,BlockPos porch) {
        var studio=new ProtectionStudio();
        studio.layout(-3);
        var original=Map.copyOf(studio.blocks);
        studio.furnish();
        boolean doorwayIntact=true;
        for (int z=-1;z<=0;z++) for (int y=1;y<=2;y++)
            doorwayIntact &= level.isEmptyBlock(porch.offset(0,y,z)) && level.getBlockState(porch.offset(0,0,z)).isFaceSturdy(level,porch.offset(0,0,z),Direction.UP);
        for (var entry:studio.blocks.entrySet()) {
            var offset=entry.getKey();
            var state=entry.getValue();
            var old=original.get(offset);
            if (state==old || (!doorwayIntact && state.is(ScarletBlocks.MOON_DIAL_DOOR.get()))) continue;
            var pos=porch.offset(offset);
            if (level.getBlockState(pos)==old) level.setBlock(pos,state,WaterTrialHouse.FLAGS);
        }
        hangGallery(level,porch);
    }
}
