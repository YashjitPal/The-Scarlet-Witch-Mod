package com.yashjit.scarlet.magic;

import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class WaterTrialBlock extends Block {
    public enum Fixture implements StringRepresentable {
        MOON, MOON_TOP, MOON_OPEN, MOON_TOP_OPEN, INVITATION, WINE, HONEY, SEED, JELLY, OIL, SINK, ANTIDOTE, VIAL, OVEN,
        OVEN_OPEN, OVEN_HOOD;
        public String getSerializedName() { return name().toLowerCase(Locale.ROOT); }
    }

    public static final EnumProperty<Fixture> FIXTURE = EnumProperty.create("fixture", Fixture.class);
    public WaterTrialBlock(Properties properties) { super(properties); }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
        builder.add(FIXTURE);
    }
    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FIXTURE)) {
            case MOON, MOON_TOP -> Block.box(0,0,4,16,16,10);
            case MOON_OPEN, MOON_TOP_OPEN -> Block.box(0,0,0,2.8,16,16);
            case OVEN, SINK, ANTIDOTE -> Block.box(0,0,0,16,16,16);
            case OVEN_OPEN -> net.minecraft.world.phys.shapes.Shapes.or(Block.box(0,0,0,1,16,16),Block.box(15,0,0,16,16,16));
            case OVEN_HOOD -> net.minecraft.world.phys.shapes.Shapes.or(Block.box(0,0,0,1,16,16),
                    Block.box(15,0,0,16,16,16),Block.box(1,15,0,15,16,16));
            case INVITATION -> Block.box(2,0,3,14,3,13);
            case WINE -> Block.box(1,0,2,15,14,14);
            default -> Block.box(3,0,3,13,9,13);
        };
    }
    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer visitor) WaterTrial.use(visitor,pos,state.getValue(FIXTURE));
        return InteractionResult.SUCCESS;
    }
}
