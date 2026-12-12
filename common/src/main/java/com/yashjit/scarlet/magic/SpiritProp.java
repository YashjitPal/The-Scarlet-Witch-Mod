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
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;

public final class SpiritProp extends HorizontalDirectionalBlock {
    public enum Part implements StringRepresentable {
        WATER, TEEN_REST, BESOMS, BOX, LAMP, CRT, GARLAND, GARLAND_DARK, QUILT, SOFA, SHELF,
        AGATHA, POSSESSED, EVANORA, ALICE, ALICE_FALLEN, TEEN, JEN, LILIA, RIO, WATCHER, PAPERS, MOON,
        BOARD_TABLE, FLOOR_CUSHION, STRIPED_CUSHION, WRAPPED_POST, WRAPPED_POST_DARK, WATCH, GOLD_LEAVES,
        ALICE_CAST, AGATHA_DRAIN, RETURN_LANTERN, LOFT_PANEL;
        public String getSerializedName() { return name().toLowerCase(Locale.ROOT); }
        BlockState state(net.minecraft.core.Direction direction) {
            return ScarletBlocks.SPIRIT_PROP.get().defaultBlockState().setValue(PART,this).setValue(FACING,direction);
        }
    }
    public static final EnumProperty<Part> PART=EnumProperty.create("part",Part.class);
    public SpiritProp(Properties p) { super(p); }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) { b.add(PART,FACING); }
    @Override protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext c) {
        return switch(s.getValue(PART)) {
            case PAPERS -> Block.box(0,0,0,16,1,16);
            case LOFT_PANEL -> Block.box(0,13,0,16,16,16);
            case RETURN_LANTERN -> Block.box(5,0,5,11,10,11);
            case GOLD_LEAVES, BOARD_TABLE -> Shapes.block();
            case FLOOR_CUSHION, STRIPED_CUSHION, WATCH -> Block.box(1,0,1,15,4,15);
            case BOX,WATER,BESOMS,TEEN_REST,ALICE_FALLEN -> Block.box(0,0,0,16,7,16);
            case GARLAND,GARLAND_DARK -> Block.box(0,4,5,16,15,11);
            case SOFA,QUILT -> Block.box(0,0,0,16,10,16);
            case AGATHA,AGATHA_DRAIN,POSSESSED,EVANORA,ALICE,ALICE_CAST,TEEN,JEN,LILIA,RIO,WATCHER -> Block.box(3,0,3,13,29,13);
            default -> Block.box(1,0,1,15,16,15);
        };
    }
    @Override protected InteractionResult useWithoutItem(BlockState s,Level level,BlockPos pos,Player who,BlockHitResult hit) {
        if (who instanceof ServerPlayer p) SpiritTrial.use(p,pos,s.getValue(PART));
        return InteractionResult.SUCCESS;
    }
}
