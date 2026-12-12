package com.yashjit.scarlet.decor;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

public final class RadialGrowLight extends Block {
    public static final IntegerProperty ANGLE = IntegerProperty.create("angle", 0, 7);
    private static final VoxelShape[] OUTLINES = new VoxelShape[8];
    static {
        for (int a = 0; a < 8; a++) {
            VoxelShape shape = Shapes.empty();
            double angle = a * Math.PI / 8;
            for (int step = -7; step <= 7; step++) {
                double x = 8 + Math.sin(angle) * step;
                double z = 8 + Math.cos(angle) * step;
                shape = Shapes.or(shape, Block.box(x-2, 12, z-2, x+2, 16, z+2));
            }
            OUTLINES[a] = shape.optimize();
        }
    }
    public RadialGrowLight(Properties properties) {
        super(properties.lightLevel(s -> s.getValue(BlockStateProperties.LIT) ? 14 : 0));
        registerDefaultState(defaultBlockState().setValue(ANGLE, 0).setValue(BlockStateProperties.LIT, true));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(ANGLE, BlockStateProperties.LIT);
    }
    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(ANGLE, Math.floorMod(-Math.round(ctx.getRotation()/22.5F), 8));
    }
    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return OUTLINES[state.getValue(ANGLE)];
    }
    @Override protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(ANGLE, (state.getValue(ANGLE) + rotation.rotate(0,16)) % 8);
    }
    @Override protected BlockState mirror(BlockState state, Mirror mirror) {
        return mirror == Mirror.NONE ? state : state.setValue(ANGLE, Math.floorMod(-state.getValue(ANGLE),8));
    }
    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide()) {
            level.setBlockAndUpdate(pos, state.cycle(BlockStateProperties.LIT));
            level.playSound(null, pos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, .45F, .85F);
        }
        return InteractionResult.SUCCESS;
    }
}
