package com.yashjit.scarlet.magic;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.EntityGetter;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Collision for the pentagonal stonework and the raised leaf, in staircase coordinates. */
public final class RoadFrameCollision {
    public static final double INNER = 0.982, OUTER = 1.105, BOTTOM = -0.115;
    public static final float OPEN_ANGLE = 103;
    private static final double GRID = 0.125;
    private static final List<AABB> RIM = new ArrayList<>(), CEILING = new ArrayList<>(), LID = new ArrayList<>();

    static {
        double wing = RoadHatch.edgeX(1), hinge = RoadHatch.edgeZ(2);
        double angle = Math.toRadians(OPEN_ANGLE);
        for (double x = -5.5; x < 4.5; x += GRID) {
            double mid = Math.abs(x+GRID/2);
            if (mid >= wing * INNER) {
                CEILING.add(new AABB(x,BOTTOM,-4.5,x+GRID,0.037,6.5));
            } else {
                double front = INNER*RoadClearance.nearEdge(mid/INNER), back = INNER*RoadClearance.farEdge(mid/INNER);
                CEILING.add(new AABB(x,BOTTOM,-4.5,x+GRID,0.037,front));
                CEILING.add(new AABB(x,BOTTOM,back,x+GRID,0.037,6.5));
            }
            if (mid < wing * OUTER) {
                double outerFront = OUTER*RoadClearance.nearEdge(mid/OUTER), outerBack = OUTER*RoadClearance.farEdge(mid/OUTER);
                if (mid >= wing * INNER) RIM.add(new AABB(x,0,outerFront,x+GRID,0.096,outerBack));
                else {
                    RIM.add(new AABB(x,0,outerFront,x+GRID,0.096,INNER*RoadClearance.nearEdge(mid/INNER)));
                    RIM.add(new AABB(x,0,INNER*RoadClearance.farEdge(mid/INNER),x+GRID,0.096,outerBack));
                }
            }
            if (mid >= wing) continue;
            // Subdivide the inclined leaf by height so its empty corners remain passable.
            double end = RoadClearance.farEdge(mid);
            for (double z = RoadClearance.nearEdge(mid); z < end; z += 0.25) {
                double next = Math.min(z+0.25,end);
                LID.add(new AABB(x,0.09-(next-hinge)*Math.sin(angle),hinge+(next-hinge)*Math.cos(angle)-0.025,
                        x+GRID,0.09-(z-hinge)*Math.sin(angle),hinge+(z-hinge)*Math.cos(angle)+0.025));
            }
        }
    }

    public static List<VoxelShape> include(EntityGetter level, Player player, AABB area, List<VoxelShape> vanilla) {
        if (player.isSpectator()) return vanilla;
        List<VoxelShape> result = vanilla;
        for (var hatch : level.getEntitiesOfClass(RoadHatch.class,area.inflate(4,7,4))) {
            boolean landing = hatch.isLandingFrame();
            if (!landing && hatch.summonAge(0) < hatch.revealTick()+12) continue;
            var pos = hatch.position();
            int turns = Math.floorMod(Math.round((hatch.getYRot()+90)/90),4);
            var query = rotate(area.move(pos.scale(-1)), turns);
            if (result == vanilla) result = new ArrayList<>(vanilla);
            append(RIM,query,pos,turns,result);
            if (landing) append(CEILING,query,pos,turns,result);
            if (landing || hatch.openAmount(0) >= 1) append(LID,query,pos,turns,result);
        }
        return result;
    }

    private static void append(List<AABB> boxes, AABB query, Vec3 pos, int turns, List<VoxelShape> result) {
        for (var box : boxes) if (box.intersects(query)) {
            result.add(Shapes.create(rotate(box, (4-turns)%4).move(pos)));
        }
    }

    private static AABB rotate(AABB b, int turns) {
        return switch (turns) {
            case 1 -> new AABB(b.minZ,b.minY,-b.maxX,b.maxZ,b.maxY,-b.minX);
            case 2 -> new AABB(-b.maxX,b.minY,-b.maxZ,-b.minX,b.maxY,-b.minZ);
            case 3 -> new AABB(-b.maxZ,b.minY,b.minX,-b.minZ,b.maxY,b.maxX);
            default -> b;
        };
    }
}
