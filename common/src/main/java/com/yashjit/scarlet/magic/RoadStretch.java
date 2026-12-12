package com.yashjit.scarlet.magic;

import com.yashjit.scarlet.registry.ScarletBlocks;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** A house exit delivers the coven to the start of its own section of woodland. */
enum RoadStretch {
    STUDIO(1,56), CABIN(-1,64);

    private static final int RADIUS=11;
    private final int side,length;

    RoadStretch(int side,int length) {
        this.side=side;
        this.length=length;
    }

    private BlockPos origin(BlockPos house) {
        return house.offset(-side*(RADIUS+3),0,4-length);
    }

    BlockPos build(ServerLevel level,BlockPos previousEnd,Map<BlockPos,BlockState> house) {
        var plan=plan(house);
        var start=previousEnd.south(length+8);
        for(int shift:new int[]{0,64,-64,128,-128,192,-192}) {
            var base=start.offset(shift,0,0);
            if(!level.getWorldBorder().isWithinBounds(base.offset(-51,0,-length)) ||
                    !level.getWorldBorder().isWithinBounds(base.offset(32,19,11))) continue;
            if(plan.keySet().stream().map(base::offset).anyMatch(p->!TrialCoast.natural(level.getBlockState(p)) && !RoadShell.existingShell(level,p))) continue;
            plan.forEach((offset,state)->level.setBlock(base.offset(offset),state,WaterTrialHouse.FLAGS));
            return base;
        }
        return null;
    }

    void restore(ServerLevel l,BlockPos b,Map<BlockPos,BlockState> house) {
        plan(house).forEach((p,s)->l.setBlock(b.offset(p),s,WaterTrialHouse.FLAGS));
    }

    private Map<BlockPos,BlockState> plan(Map<BlockPos,BlockState> house) {
        var plan=new HashMap<BlockPos,BlockState>();
        var woods=origin(BlockPos.ZERO);
        RoadForest.generate(RADIUS,length,(p,s)->plan.put(woods.offset(p),s));
        var canopy=ScarletBlocks.ROAD_CANOPY.get().defaultBlockState();
        var leaf=trailFloor();
        plan.replaceAll((pos,state)->isTrail(state)?leaf:state);
        // Seal the back of the arrival clearing. The last bend opens onto the house porch.
        for(int x=-RADIUS;x<=RADIUS;x++) for(int y=0;y<19;y++)
            plan.put(woods.offset(x,y,5),canopy);
        for(int x=-RADIUS;x<=RADIUS+3;x++) {
            int localX=side*x;
            if(x<0 && !isTrail(plan.get(woods.offset(localX,0,length-4)))) continue;
            for(int dz=-1;dz<=1;dz++) {
                var floor=woods.offset(localX,0,length-4+dz);
                plan.put(floor,leaf);
                for(int y=1;y<=3;y++) plan.put(floor.above(y),Blocks.AIR.defaultBlockState());
            }
        }
        plan.putAll(house);
        if (this==CABIN) plan.replaceAll((pos,state)->isTrail(state)?leaf:state);
        return plan;
    }
    private BlockState trailFloor() {
        return (this==CABIN ? ScarletBlocks.ROAD_VIOLET_LEAVES : ScarletBlocks.ROAD_EMBER_LEAVES).get().defaultBlockState();
    }

    private static boolean isTrail(BlockState s) {
        return s!=null && (s.is(ScarletBlocks.ROAD_INDIGO_LEAVES.get()) || s.is(ScarletBlocks.ROAD_EMBER_LEAVES.get())
                || s.is(ScarletBlocks.ROAD_VIOLET_LEAVES.get()));
    }

    void recolor(ServerLevel l,BlockPos house,BlockPos shaft) {
        var woods=origin(house);
        for (var p:BlockPos.betweenClosed(woods.offset(-RADIUS-3,0,4),woods.offset(RADIUS+3,3,length+1))) recolor(l,p);
        if(this==CABIN) for(var p:BlockPos.betweenClosed(house.offset(-50,0,-10),house.offset(0,0,10))) recolor(l,p);
        var arrival=woods.south(8);
        for(var p:BlockPos.betweenClosed(Math.min(shaft.getX(),arrival.getX())-1,shaft.getY()-6,shaft.getZ(),
                Math.max(shaft.getX(),arrival.getX())+1,shaft.getY(),arrival.getZ())) recolor(l,p);
    }
    private void recolor(ServerLevel l,BlockPos p) {
        var s=l.getBlockState(p);
        if(isTrail(s) && s!=trailFloor()) l.setBlock(p,trailFloor(),WaterTrialHouse.FLAGS);
    }

    /** The shaft starts inside the old house. Its low gallery rises into the next forest. */
    void connect(ServerLevel level,BlockPos shaft,BlockPos house) {
        var arrival=origin(house).south(8);
        int low=shaft.getY()-6;
        int bend=shaft.getZ()+3;
        var floors=new java.util.LinkedHashMap<BlockPos,Boolean>();
        for(int z=shaft.getZ();z<=bend;z++) floors.put(new BlockPos(shaft.getX(),low,z),false);
        for(int x=Math.min(shaft.getX(),arrival.getX());x<=Math.max(shaft.getX(),arrival.getX());x++)
            floors.put(new BlockPos(x,low,bend),false);
        for(int z=bend;z<=arrival.getZ();z++) {
            int rise=Math.clamp(z-arrival.getZ()+8,0,6);
            floors.put(new BlockPos(arrival.getX(),low+rise,z),rise>0 && z<=arrival.getZ()-2);
        }
        var shell=Blocks.DEEPSLATE_BRICKS.defaultBlockState();
        var leaf=trailFloor();
        var air=Blocks.AIR.defaultBlockState();
        var plan=new HashMap<BlockPos,BlockState>();
        for(var floor:floors.keySet()) {
            if(floor.getZ()>=arrival.getZ()-1) continue;
            for(int x=-2;x<=2;x++) for(int z=-1;z<=1;z++) for(int y=0;y<=4;y++)
                plan.put(floor.offset(x,y,z),shell);
        }
        for(var floor:floors.keySet()) for(int x=-1;x<=1;x++) {
            var tile=floor.offset(x,0,0);
            plan.put(tile,leaf);
            for(int y=1;y<=3;y++) plan.put(tile.above(y),air);
            if(floors.get(floor)) plan.put(tile,Blocks.DEEPSLATE_BRICK_STAIRS.defaultBlockState()
                    .setValue(net.minecraft.world.level.block.StairBlock.FACING,net.minecraft.core.Direction.SOUTH));
            if(Math.floorMod(tile.getZ(),7)==0) plan.put(tile.above(3),Blocks.LIGHT.defaultBlockState());
        }
        // The cabin has a five-wide, full-height opening in its first row of trees.
        // Continue the shell through that row. The studio's actual facade starts at x=0.
        int last=this==CABIN ? -1 : 1;
        var canopy=ScarletBlocks.ROAD_CANOPY.get().defaultBlockState();
        for(int i=3;i>=last;i--) for(int z=-2;z<=2;z++) {
            var sill=house.offset(-side*i,0,z);
            plan.put(sill.below(),shell);
            if(this==CABIN || i>=2) plan.put(sill,leaf);
            int height=this==CABIN && i==-1 ? 13 : 5;
            for(int y=1;y<=height;y++) {
                if(Math.abs(z)==2 || y>=4) plan.put(sill.above(y),canopy);
            }
        }
        for(int y=low+1;y<=shaft.getY();y++) {
            var center=new BlockPos(shaft.getX(),y,shaft.getZ());
            if(y>low+3) for(var direction:net.minecraft.core.Direction.Plane.HORIZONTAL)
                plan.put(center.relative(direction),shell);
            plan.put(center,air);
        }
        plan.forEach((pos,state)->level.setBlock(pos,state,WaterTrialHouse.FLAGS));
        level.setBlock(shaft.below(7),Blocks.POLISHED_DEEPSLATE.defaultBlockState(),WaterTrialHouse.FLAGS);
    }

    static void closeOldBranch(ServerLevel level,BlockPos heart,int end,BlockPos old,int side) {
        int radius=end==30?8:RoadForest.RADIUS;
        int fork=old.getZ()-heart.getZ();
        RoadForest.generate(radius,end,(off,original)->{
            if(Math.abs(off.getZ()-fork)>1 || off.getY()<0 || off.getY()>3 || off.getX()*side<0) return;
            var pos=heart.offset(off);
            var actual=level.getBlockState(pos);
            if(actual.isAir() || isTrail(actual) || actual.is(Blocks.DARK_OAK_PLANKS))
                level.setBlock(pos,original,WaterTrialHouse.FLAGS);
        });
    }
}
