package com.yashjit.scarlet.magic;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class RoadBough extends HorizontalDirectionalBlock {
    public static final BooleanProperty LIMB = BooleanProperty.create("limb");
    private static final java.util.Map<Direction,VoxelShape> SHAPES = Shapes.rotateHorizontal(Shapes.or(
            Block.box(3,0,9,13,6,16), Block.box(4,4,5,12,11,13), Block.box(5,9,0,11,16,8)));
    private static final java.util.Map<Direction,VoxelShape> LIMBS = Shapes.rotateHorizontal(Shapes.or(
            Block.box(3,3,9,13,12,16), Block.box(5,5,3,12,12,11), Block.box(6,8,0,10,13,5)));

    public RoadBough(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(LIMB, false));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) { builder.add(FACING, LIMB); }
    @Override protected VoxelShape getShape(BlockState state,BlockGetter level,BlockPos pos,CollisionContext context) {
        return (state.getValue(LIMB) ? LIMBS : SHAPES).get(state.getValue(FACING));
    }
}
