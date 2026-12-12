package com.yashjit.scarlet.magic;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/** Emissive scenery at the boundary of the enclosed coastal pocket. */
public final class CoastSkyBlock extends Block {
    public static final IntegerProperty TONE = IntegerProperty.create("tone", 0, 31);
    public CoastSkyBlock(Properties properties) { super(properties); }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(TONE);
    }
}
