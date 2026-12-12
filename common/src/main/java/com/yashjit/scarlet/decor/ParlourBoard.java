package com.yashjit.scarlet.decor;

import com.yashjit.scarlet.magic.SpiritBoard;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;

public final class ParlourBoard extends StudioFurnishing {
    public ParlourBoard(Properties properties) {
        super(properties, Block.box(0,0,1,16,2,15));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(SpiritBoard.POINTER);
    }
    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide()) level.setBlockAndUpdate(pos, state.cycle(SpiritBoard.POINTER));
        return InteractionResult.SUCCESS;
    }
}
