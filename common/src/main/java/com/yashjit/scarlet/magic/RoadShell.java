package com.yashjit.scarlet.magic;

import com.yashjit.scarlet.Scarlet;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.saveddata.*;

/** Build the two outer faces of the union. Overlapping rooms and galleries share open doorways. */
final class RoadShell extends SavedData {
    private static final SavedDataType<RoadShell> TYPE=new SavedDataType<>(Scarlet.id("road_shell"),
            ()->new RoadShell(List.of()),BoundingBox.CODEC.listOf().xmap(RoadShell::new,s->s.rooms),DataFixTypes.SAVED_DATA_COMMAND_STORAGE);
    private List<BoundingBox> rooms;
    private RoadShell(List<BoundingBox> rooms) { this.rooms=rooms; }

    static void update(ServerLevel level,BlockPos heart,int end) {
        var saved=level.getDataStorage().computeIfAbsent(TYPE);
        List<BoundingBox> next=new ArrayList<>();
        box(next,heart,-9,-2,-9,9,22,5);
        int radius=end==30?8:RoadForest.RADIUS;
        box(next,heart,-radius-1,-2,5,radius+1,20,end+1);
        var coast=heart.south(end);
        if (WaterTrial.hasCoast(level)) box(next,coast,-TrialCoast.WIDTH,-2,TrialCoast.START,TrialCoast.WIDTH,TrialCoast.HEIGHT,TrialCoast.DEPTH);
        var studio=ProtectionTrial.site(level);
        var cabin=SpiritTrial.site(level);
        studio.ifPresent(b->{
            box(next,b,-26,-2,-47,-2,20,5);
            box(next,b,-3,-1,-7,19,8,7);
            gallery(next,coast.offset(3,0,TrialCoast.PORCH+15),b.offset(-14,0,-44));
        });
        cabin.ifPresent(b->{
            box(next,b,2,-2,-55,26,20,5);
            box(next,b,-50,-1,-10,3,14,10);
            studio.ifPresent(s->gallery(next,s.offset(9,0,3),b.offset(14,0,-52)));
        });
        cabin.ifPresent(entrance->DivinationTrial.site(level).ifPresent(b->box(next,b,-DivinationValley.WIDTH,-16,
                entrance.getZ()+4-b.getZ(),DivinationValley.WIDTH,49,DivinationValley.BACK)));
        if (next.equals(saved.rooms)) return;
        var old=faces(saved.rooms);
        var target=faces(next);
        old.forEach((p,rock)->{
            if (!target.containsKey(p) && level.getBlockState(p).is(rock?Blocks.BEDROCK:Blocks.DEEPSLATE))
                level.setBlock(p,Blocks.AIR.defaultBlockState(),WaterTrialHouse.FLAGS);
        });
        target.forEach((p,rock)->{
            if (level.isEmptyBlock(p) || old.containsKey(p) && old.get(p)!=rock)
                level.setBlock(p,(rock?Blocks.BEDROCK:Blocks.DEEPSLATE).defaultBlockState(),WaterTrialHouse.FLAGS);
        });
        lineEntrance(level,heart,radius);
        if(WaterTrial.hasCoast(level)) TrialCoast.coverEntrance(level,coast,radius);
        studio.ifPresent(b->RoadStretch.STUDIO.recolor(level,b,coast.offset(3,0,TrialCoast.PORCH+15)));
        cabin.ifPresent(b->studio.ifPresent(s->RoadStretch.CABIN.recolor(level,b,s.offset(9,0,3))));
        saved.rooms=List.copyOf(next);
        saved.setDirty();
    }

    // These original faces sit inside the new outer shell and can be seen from the stairwell.
    static void lineEntrance(ServerLevel level,BlockPos heart,int radius) {
        for(var p:BlockPos.betweenClosed(heart.offset(-9,-2,-9),heart.offset(9,22,4))) {
            if(level.getBlockState(p).is(Blocks.BEDROCK))
                level.setBlock(p,Blocks.DEEPSLATE.defaultBlockState(),WaterTrialHouse.FLAGS);
        }
        var canopy=com.yashjit.scarlet.registry.ScarletBlocks.ROAD_CANOPY.get().defaultBlockState();
        for(var p:BlockPos.betweenClosed(heart.offset(-radius,0,5),heart.offset(radius,19,5))) {
            if(Math.abs(p.getX()-heart.getX())>=8 && level.getBlockState(p).is(Blocks.BEDROCK))
                level.setBlock(p,canopy,WaterTrialHouse.FLAGS);
        }
    }

    static boolean inside(ServerLevel level,BlockPos pos) {
        for (var room:level.getDataStorage().computeIfAbsent(TYPE).rooms) {
            if (room.isInside(pos) && pos.getY()>room.minY()) return true;
        }
        return false;
    }

    private static void gallery(List<BoundingBox> boxes,BlockPos shaft,BlockPos end) {
        int x=end.getX()-shaft.getX(),z=end.getZ()-shaft.getZ();
        box(boxes,shaft,Math.min(0,x)-2,-7,-1,Math.max(0,x)+2,0,4);
        box(boxes,shaft,x-2,-7,2,x+2,4,z+1);
    }
    private static void box(List<BoundingBox> boxes,BlockPos b,int x,int y,int z,int X,int Y,int Z) {
        boxes.add(new BoundingBox(b.getX()+x,b.getY()+y,b.getZ()+z,b.getX()+X,b.getY()+Y,b.getZ()+Z));
    }
    private static Map<BlockPos,Boolean> faces(List<BoundingBox> regions) {
        Map<BlockPos,Boolean> result=new HashMap<>();
        for (int depth=2;depth>=1;depth--) {
            var inner=depth==1 ? regions : regions.stream().map(b->b.inflatedBy(1)).toList();
            // The second course surrounds the first, including corners at changes of width.
            for(var box:regions) {
                var b=box.inflatedBy(depth);
                for(int x=b.minX();x<=b.maxX();x++) for(int z=b.minZ();z<=b.maxZ();z++) {
                    boolean wall=x==b.minX() || x==b.maxX() || z==b.minZ() || z==b.maxZ();
                    int step=wall?1:Math.max(1,b.maxY()-b.minY());
                    for(int y=b.minY();y<=b.maxY();y+=step) {
                        var pos=new BlockPos(x,y,z);
                        if(inner.stream().noneMatch(r->r.isInside(pos))) result.put(pos,depth==2);
                    }
                }
            }
        }
        return result;
    }

    static boolean existingShell(ServerLevel l,BlockPos p) {
        if (!l.getBlockState(p).is(Blocks.BEDROCK)) return false;
        var rooms=l.getDataStorage().computeIfAbsent(TYPE).rooms;
        return rooms.stream().noneMatch(b->b.inflatedBy(1).isInside(p))
                && rooms.stream().anyMatch(b->b.inflatedBy(2).isInside(p));
    }
}
