package com.yashjit.scarlet.magic;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.phys.AABB;
import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

final class TrialDoors {
    private final Set<ServerPlayer> inside=Collections.newSetFromMap(new WeakHashMap<>());

    void check(ServerPlayer player,boolean entered,BlockPos first,int leaves) {
        if(!entered || !player.isAlive() || player.isSpectator()) {
            inside.remove(player);
            return;
        }
        if(inside.contains(player)) return;
        ServerLevel level=player.level();
        var threshold=new AABB(first).expandTowards(0,1,leaves-1).inflate(.2,0,.2);
        if(level.players().stream().anyMatch(p->p.isAlive() && !p.isSpectator() && threshold.intersects(p.getBoundingBox()))) return;
        inside.add(player);
        for(int i=0;i<leaves;i++) {
            var pos=first.south(i);
            var state=level.getBlockState(pos);
            if(state.getBlock() instanceof DoorBlock door && state.getValue(DoorBlock.OPEN))
                door.setOpen(null,level,state,pos,false);
        }
    }
}
