package com.yashjit.scarlet.mixin;

import com.yashjit.scarlet.player.VisionPhase;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(Player.class)
abstract class VisionPhasePlayerMixin implements VisionPhase.State {
    @Unique private BlockPos scarlet$min, scarlet$max;
    @Override public BlockPos scarlet$phaseMin() { return scarlet$min; }
    @Override public BlockPos scarlet$phaseMax() { return scarlet$max; }
    @Override public void scarlet$setPassage(BlockPos min,BlockPos max) {
        scarlet$min=min;
        scarlet$max=max;
    }
}
