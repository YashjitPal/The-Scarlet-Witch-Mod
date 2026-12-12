package com.yashjit.scarlet.magic;

import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** One quarter of the clearing's stump. The four cut faces make one set of growth rings. */
public final class RoadStump extends HorizontalDirectionalBlock {
    private static final Map<Direction, VoxelShape> QUARTERS = Shapes.rotateHorizontal(Shapes.or(
            Block.box(0,0,6,16,14,16), Block.box(3,0,2,16,14,6), Block.box(7,0,0,16,14,2)));

    public RoadStump(Properties properties) { super(properties); }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return QUARTERS.get(state.getValue(FACING));
    }
}
