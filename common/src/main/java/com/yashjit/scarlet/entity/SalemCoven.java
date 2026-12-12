package com.yashjit.scarlet.entity;

import com.yashjit.scarlet.registry.ScarletEntities;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

public final class SalemCoven {
    private SalemCoven() {}

    public static void tick(ServerLevel level) {
        if (level.getGameTime() % 2400 != 0 || !level.isDarkOutside() || level.getDifficulty() == Difficulty.PEACEFUL
                || !level.getGameRules().get(GameRules.SPAWN_MOBS) || level.getRandom().nextInt(4) != 0) return;
        var players = level.players().stream().filter(p -> p.isAlive() && !p.isSpectator()).toList();
        if (players.isEmpty()) return;
        var player = players.get(level.getRandom().nextInt(players.size()));
        if (!level.getEntitiesOfClass(SalemWitch.class, player.getBoundingBox().inflate(112)).isEmpty()) return;
        for (int attempt = 0; attempt < 8; attempt++) {
            double bearing = level.getRandom().nextDouble() * Math.PI * 2;
            int radius = 40 + level.getRandom().nextInt(21);
            var center = player.blockPosition().offset((int)(radius*Math.cos(bearing)), 0, (int)(radius*Math.sin(bearing)));
            if (!spawn(level, center).isEmpty()) return;
        }
    }

    public static List<SalemWitch> spawn(ServerLevel level, BlockPos center) {
        if (!level.hasChunksAt(center.offset(-5,0,-5), center.offset(5,0,5))) return List.of();
        var group = new ArrayList<SalemWitch>();
        var coven = UUID.randomUUID();
        for (var entry : ScarletEntities.SALEM.entrySet()) {
            var witch = entry.getValue().get().create(level, EntitySpawnReason.EVENT);
            if (witch == null) return List.of();
            for (int i = 0; i < 24; i++) {
                var pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        center.offset(level.getRandom().nextInt(11)-5, 0, level.getRandom().nextInt(11)-5));
                var feet = Vec3.atBottomCenterOf(pos);
                if (!level.getWorldBorder().isWithinBounds(pos) || !level.getFluidState(pos).isEmpty()
                        || !level.getBlockState(pos.below()).isFaceSturdy(level,pos.below(),Direction.UP)
                        || !Monster.isDarkEnoughToSpawn(level,pos,level.getRandom())
                        || group.stream().anyMatch(other -> other.distanceToSqr(feet) < 2)) continue;
                witch.snapTo(feet, level.getRandom().nextInt(360), 0);
                if (!level.noCollision(witch) || !level.isUnobstructed(witch)) continue;
                witch.join(coven);
                group.add(witch);
                break;
            }
            if (group.isEmpty() || group.getLast() != witch) return List.of();
        }
        for (var witch : group) if (!level.addFreshEntity(witch)) {
            group.forEach(SalemWitch::discard);
            return List.of();
        }
        return group;
    }
}
