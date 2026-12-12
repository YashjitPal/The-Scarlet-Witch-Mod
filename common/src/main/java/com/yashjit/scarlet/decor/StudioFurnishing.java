package com.yashjit.scarlet.decor;

import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.GlazedTerracottaBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class StudioFurnishing extends GlazedTerracottaBlock {
    private final Map<Direction,VoxelShape> shapes;

    public StudioFurnishing(Properties properties, VoxelShape north) {
        super(properties);
        shapes = Shapes.rotateHorizontal(north);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapes.get(state.getValue(FACING));
    }
}
