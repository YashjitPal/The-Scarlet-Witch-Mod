package com.yashjit.scarlet.decor;

import com.yashjit.scarlet.registry.ScarletBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class EngineBearing extends Block implements EntityBlock {
    private static final VoxelShape HOUSING = Block.box(0,0,0,16,16,12);
    public EngineBearing(Properties properties) { super(properties); }
    @Override protected VoxelShape getShape(BlockState state,BlockGetter level,BlockPos pos,CollisionContext context) {
        return HOUSING;
    }
    @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state) { return new Bearing(pos,state); }
    public static final class Bearing extends BlockEntity {
        public Bearing(BlockPos pos,BlockState state) { super(ScarletBlockEntities.ENGINE_BEARING.get(),pos,state); }
    }
}
