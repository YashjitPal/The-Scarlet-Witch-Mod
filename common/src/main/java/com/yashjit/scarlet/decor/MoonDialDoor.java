package com.yashjit.scarlet.decor;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.phys.BlockHitResult;

public final class MoonDialDoor extends DoorBlock {
    public MoonDialDoor(Properties properties) {
        super(BlockSetType.DARK_OAK, properties);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        Direction facing = state.getValue(FACING);
        Direction across = state.getValue(HINGE) == DoorHingeSide.LEFT ? facing.getClockWise() : facing.getCounterClockWise();
        BlockPos other = pos.relative(across);
        BlockState mate = level.getBlockState(other);
        var result = super.useWithoutItem(state, level, pos, player, hit);
        if (mate.is(this) && mate.getValue(FACING) == facing && mate.getValue(HALF) == state.getValue(HALF)
                && mate.getValue(HINGE) != state.getValue(HINGE)) {
            setOpen(player, level, mate, other, !state.getValue(OPEN));
        }
        return result;
    }
}
