package com.yashjit.scarlet.decor;

import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

public final class RibbonGlass extends StudioFurnishing {
    public static final IntegerProperty SECTION = IntegerProperty.create("section", 0, 2);

    public RibbonGlass(Properties properties) {
        super(properties, Block.box(0, 0, 6, 16, 16, 10));
        registerDefaultState(defaultBlockState().setValue(SECTION, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(SECTION);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        var state = super.getStateForPlacement(context);
        var below = context.getLevel().getBlockState(context.getClickedPos().below());
        if (below.is(this)) return state.setValue(FACING, below.getValue(FACING))
                .setValue(SECTION, (below.getValue(SECTION) + 1) % 3);
        var above = context.getLevel().getBlockState(context.getClickedPos().above());
        if (above.is(this)) return state.setValue(FACING, above.getValue(FACING))
                .setValue(SECTION, (above.getValue(SECTION) + 2) % 3);
        return state;
    }
}
