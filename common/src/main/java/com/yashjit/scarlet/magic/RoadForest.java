package com.yashjit.scarlet.magic;

import com.yashjit.scarlet.registry.ScarletBlocks;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

final class RoadForest {
    static final int RADIUS=14, END=80;
    private final int radius, end, height;
    private final Map<BlockPos,BlockState> cells = new HashMap<>();
    private final Random random = new Random(47832);
    private final BlockState bark=ScarletBlocks.ROAD_ELM.get().defaultBlockState();
    private final BlockState canopy=ScarletBlocks.ROAD_CANOPY.get().defaultBlockState();
    private final BlockState soil=ScarletBlocks.ROAD_FOREST_SOIL.get().defaultBlockState();
    private final BlockState blue=ScarletBlocks.ROAD_INDIGO_LEAVES.get().defaultBlockState();
    private final BlockState ember=ScarletBlocks.ROAD_EMBER_LEAVES.get().defaultBlockState();
    private final BlockState moonlight=Blocks.LIGHT.defaultBlockState().setValue(BlockStateProperties.LEVEL,12);

    private RoadForest(int radius,int end) {
        this.radius=radius;
        this.end=end;
        height=radius==8 ? 10 : 17;
    }

    static void generate(int radius,int end,BiConsumer<BlockPos,BlockState> write) {
        var forest=new RoadForest(radius,end);
        forest.landscape();
        forest.trees();
        forest.clearing();
        forest.cells.forEach(write);
    }

    private double path(int z) {
        return Math.sin((z-5)*0.135)*(radius-4)*0.58 + Math.sin((z-5)*0.24)*0.85;
    }

    private void landscape() {
        var seal=Blocks.BEDROCK.defaultBlockState();
        for (int z=5;z<=end+1;z++) for (int x=-radius-1;x<=radius+1;x++) {
            int distance=radius-Math.abs(x);
            boolean boundary=distance<0 || z==end+1;
            double trail=Math.abs(x-path(z));
            double fringe=random.nextDouble();
            int bank=Math.min(3,Math.max(0,(int)((trail-3.5)*0.48+fringe*0.75)));
            if (z<9 && Math.abs(x)<=2) bank=0;
            int roof=height-Math.max(0,2-distance)+(int)Math.round(Math.sin(x*.69+z*.33));
            boolean copper=z > end*.61 + 2*Math.sin(x*0.7);
            for (int y=-2;y<=height+2;y++) {
                var pos=new BlockPos(x,y,z);
                BlockState state;
                if (boundary || y==-2 || y==height+2 || (z==5 && Math.abs(x)>=8)) state=seal;
                else if (y<bank) state=soil;
                else if (y==bank) state=trail < 1.8 + fringe*1.2 || trail<4.1 && fringe<0.26 ? (copper ? ember : blue) : soil;
                else if (distance==0 || z==end || y>=roof) state=canopy;
                else state=Blocks.AIR.defaultBlockState();
                cells.put(pos,state);
            }
            if (!boundary && distance>0 && trail>3.3 && bank<3 && fringe<0.12)
                put(x,bank+1,z,ScarletBlocks.ROAD_FERN.get().defaultBlockState());
        }
    }

    private void trees() {
        for (int side : new int[]{-1,1}) {
            int index=0;
            for (int z=7+(side>0 ? 3 : 0);z<end-2;z+=5+random.nextInt(4)) {
                int x=(int)Math.round(path(z))+side*(4+random.nextInt(2));
                x=Math.clamp(x,-radius+2,radius-2);
                tree(x,z,side,index++);
            }
            // Rear ranks appear between the foreground limbs and break up the outline of the bank.
            for (int z=6+(side>0 ? 1 : 3);z<end;z+=3+random.nextInt(4))
                tree(side*(radius-1),z,side,index++);
        }
    }

    private void tree(int x,int z,int side,int index) {
        var inward=side<0 ? Direction.EAST : Direction.WEST;
        var along=index%2==0 ? Direction.SOUTH : Direction.NORTH;
        int fork=4+random.nextInt(3);
        int bend=index%3==1 ? -side : side;
        for (int y=1;y<fork;y++) {
            put(x,y,z,bark);
            if (y<=3) put(x+side,y,z,bark);
        }
        for (var dir : new Direction[]{inward,along,along.getOpposite()}) {
            var root=new BlockPos(x,1,z).relative(dir);
            if (Math.abs(root.getX()-path(root.getZ()))>1.8)
                put(root.getX(),1,root.getZ(),bough(dir.getOpposite()));
        }
        int tx=x;
        for (int y=fork;y<height;y++) {
            if (y==fork || y==fork+3) {
                put(tx,y,z,bark.setValue(RotatedPillarBlock.AXIS,Direction.Axis.X));
                tx+=bend;
            }
            put(tx,y,z,bark);
        }
        int reach=3+random.nextInt(3);
        int elbow=x-side*(reach-2);
        for (int k=1;k<=reach-2;k++) {
            put(x-side*k,fork,z,bark.setValue(RotatedPillarBlock.AXIS,Direction.Axis.X));
        }
        put(elbow-side,fork,z,bough(inward).setValue(RoadBough.LIMB,true));
        put(elbow-side*2,fork,z,bough(inward));
        put(elbow,fork,z+along.getStepZ(),bough(along));
        put(tx,fork+3,z-along.getStepZ(),bough(along.getOpposite()).setValue(RoadBough.LIMB,true));
        put(tx,fork+3,z-along.getStepZ()*2,bough(along.getOpposite()));
        // Lower lobes of foliage catch the light between the bare branches and the high roof.
        for (int k=-2;k<=2;k++) {
            int drop=Math.abs(k-index%3+1);
            put(tx+k,height-3+drop/2,z,canopy);
            put(tx+k,height-2+drop/2,z+along.getStepZ(),canopy);
        }
    }

    private BlockState bough(Direction dir) {
        return ScarletBlocks.ROAD_BOUGH.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING,dir);
    }

    private void clearing() {
        int cz=radius==8 ? 19 : 37;
        int sx=(int)Math.round(path(cz))+3;
        var stump=ScarletBlocks.ROAD_STUMP.get().defaultBlockState();
        for (int dx=0;dx<=1;dx++) for (int dz=0;dz<=1;dz++) {
            var facing=dx==0 ? (dz==0 ? Direction.NORTH : Direction.WEST) : (dz==0 ? Direction.EAST : Direction.SOUTH);
            for (int y=2;y<=5;y++) put(sx+dx,y,cz+dz,Blocks.AIR.defaultBlockState());
            put(sx+dx,1,cz+dz,stump.setValue(HorizontalDirectionalBlock.FACING,facing));
        }
        put(sx-1,1,cz+1,bough(Direction.EAST));
        put(sx+2,1,cz,bough(Direction.WEST));
        put(sx,1,cz-1,bough(Direction.SOUTH));
        put(sx+1,1,cz+2,bough(Direction.NORTH));
        for (int z=8;z<end;z+=8) {
            int x=(int)Math.round(path(z))+(z%3-1);
            put(x,4,z,moonlight);
            put(x+2,7,z+1,moonlight);
        }
        put(sx,4,cz,moonlight);
    }

    private void put(int x,int y,int z,BlockState state) {
        if (Math.abs(x)<radius && z>=5 && z<end && y<height)
            cells.put(new BlockPos(x,y,z),state);
    }
}
