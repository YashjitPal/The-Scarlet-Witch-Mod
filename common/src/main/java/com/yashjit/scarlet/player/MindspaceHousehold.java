package com.yashjit.scarlet.player;

import com.yashjit.scarlet.entity.StarkAI;
import com.yashjit.scarlet.registry.ScarletEntities;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

final class MindspaceHousehold {
    static final int LOFT=32;
    static final int COMPLETE=LOFT | java.util.Arrays.stream(StarkAI.Identity.values()).mapToInt(ai->ai.installed).reduce(0,(a,b)->a|b);

    static int install(ServerLevel level,MindspaceData.Room room) {
        int built=room.built();
        var base=new BlockPos(room.x(),0,room.z());
        for (var ai : StarkAI.Identity.values()) {
            if ((built & ai.installed)!=0) continue;
            var station=base.offset(ai.x,ai.y,ai.z);
            if (!level.areEntitiesLoaded(ChunkPos.containing(station).pack())) continue;
            if (ai==StarkAI.Identity.ULTRON && (built & LOFT)==0) {
                sealLoft(level,base);
                built|=LOFT;
            }
            var uuid=UUID.nameUUIDFromBytes(("scarlet:mindspace/"+room.owner()+"/"+ai.id).getBytes(StandardCharsets.UTF_8));
            if (level.getEntity(uuid) instanceof StarkAI || spawn(level,station,ai,uuid)) built|=ai.installed;
        }
        return built;
    }
    private static boolean spawn(ServerLevel level,BlockPos station,StarkAI.Identity ai,UUID id) {
        var resident=new StarkAI(ScarletEntities.STARK_AI.get(ai).get(),level,ai);
        for (var p : BlockPos.spiralAround(station,2,net.minecraft.core.Direction.EAST,net.minecraft.core.Direction.SOUTH)) {
            if (ai==StarkAI.Identity.ULTRON && (p.getZ()>station.getZ()+1 || p.getX()<station.getX()-1)) continue;
            double floor=level.getBlockFloorHeight(p);
            if (floor<0 || floor>.25) continue;
            var feet=Vec3.atBottomCenterOf(p).add(0,floor,0);
            if (!level.noCollision(resident,resident.getDimensions(resident.getPose()).makeBoundingBox(feet))) continue;
            resident.setUUID(id);
            resident.snapTo(feet.x,feet.y,feet.z,ai==StarkAI.Identity.ULTRON ? 0 : 30,0);
            resident.settle(p.immutable());
            return level.addFreshEntity(resident);
        }
        return false;
    }
    private static void sealLoft(ServerLevel level,BlockPos base) {
        // The original studio's monitors face into this bay. Leave the lift and its landing outside.
        for (int y=98;y<106;y++) {
            for (int x=-10;x<=-2;x++) {
                panel(level,base.offset(x,y,-2),x<-2,x>-10,x==-10 || x==-2,false,x==-6 || x==-5);
                panel(level,base.offset(x,y,-15),x<-2,x>-10,false,x==-10 || x==-2,false);
            }
            for (int z=-14;z<=-3;z++) {
                panel(level,base.offset(-2,y,z),false,false,true,true,false);
                panel(level,base.offset(-10,y,z),false,false,true,true,false);
            }
        }
    }
    private static void panel(ServerLevel level,BlockPos p,boolean east,boolean west,boolean north,boolean south,boolean gate) {
        if (!level.isEmptyBlock(p)) return;
        var frame=Blocks.COPPER_BARS.waxed().exposed();
        var material=gate ? frame : Blocks.STAINED_GLASS_PANE.lightGray();
        var state=material.defaultBlockState()
                .setValue(BlockStateProperties.EAST,east).setValue(BlockStateProperties.WEST,west)
                .setValue(BlockStateProperties.NORTH,north).setValue(BlockStateProperties.SOUTH,south);
        level.setBlock(p,state,net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
    }
    private MindspaceHousehold() {}
}
