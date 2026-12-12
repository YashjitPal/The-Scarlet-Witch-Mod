package com.yashjit.scarlet.magic;

import com.yashjit.scarlet.entity.WanderingWitch;
import com.yashjit.scarlet.registry.ScarletBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.spider.Spider;
import net.minecraft.world.level.block.Blocks;

public final class RoadRules {
    private RoadRules() {}

    public static boolean protectedBlock(ServerLevel level,BlockPos pos) {
        if (level.dimension()!=WiccanMagic.ROAD) return false;
        var state=level.getBlockState(pos);
        if (state.isAir()) return false;
        boolean tree=state.is(BlockTags.LOGS) || state.is(BlockTags.LEAVES) || state.is(BlockTags.PLANKS)
                || state.is(ScarletBlocks.ROAD_ELM.get()) || state.is(ScarletBlocks.ROAD_BOUGH.get())
                || state.is(ScarletBlocks.ROAD_STUMP.get()) || state.is(ScarletBlocks.ROAD_CANOPY.get());
        return !tree || WaterTrial.protects(level,pos) || ProtectionTrial.protects(level,pos)
                || SpiritTrial.protects(level,pos) || DivinationTrial.protects(level,pos);
    }

    public static void spark(ServerLevel level,BlockPos pos) {
        level.sendParticles(new DustParticleOptions(0x479aff,1.1F),pos.getX()+.5,pos.getY()+.6,pos.getZ()+.5,
                16,.42,.42,.42,.025);
    }

    public static boolean excludedMob(ServerLevel level,Entity entity) {
        if (level.dimension()!=WiccanMagic.ROAD || !(entity instanceof Mob)) return false;
        if (entity instanceof WuCurse || entity instanceof WanderingWitch witch && witch.recruited()) return false;
        return !(entity instanceof Spider) || !RoadShell.inside(level,entity.blockPosition())
                || level.getBlockState(entity.blockPosition().below()).is(Blocks.BEDROCK);
    }
}
