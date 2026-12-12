package com.yashjit.scarlet.magic;

import com.yashjit.scarlet.registry.ScarletBlocks;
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
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class StudioBlock extends Block {
    public enum Part implements StringRepresentable {
        RECORD(2,2,-3), CHALK(5,1,0), DRUMS(9,1,-3), BASS(12,1,0), PIANO(9,1,3), MOON(0,3,0);

        public final BlockPos offset;
        Part(int x,int y,int z) { offset=new BlockPos(x,y,z); }
        public String getSerializedName() { return name().toLowerCase(Locale.ROOT); }
        BlockState state() { return ScarletBlocks.STUDIO.get().defaultBlockState().setValue(PART,this); }
    }
    public static final EnumProperty<Part> PART=EnumProperty.create("part",Part.class);
    public static final BooleanProperty OPEN=BooleanProperty.create("open");
    public StudioBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(OPEN,false));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) { builder.add(PART,OPEN); }
    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(PART)) {
            case RECORD -> Block.box(0,0,0,16,5,16);
            case CHALK -> Block.box(0,0,0,16,1,16);
            case DRUMS -> Block.box(0,0,0,16,15,16);
            case PIANO -> state.getValue(OPEN) ? net.minecraft.world.phys.shapes.Shapes.or(
                    Block.box(0,0,0,16,12,3), Block.box(14,0,3,16,24,16))
                    : Block.box(0,0,0,16,15,16);
            case BASS -> Block.box(3,0,3,13,22,12);
            case MOON -> Block.box(1,0,0,16,16,16);
        };
    }
    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer visitor) ProtectionTrial.use(visitor,pos,state.getValue(PART));
        return InteractionResult.SUCCESS;
    }
}
