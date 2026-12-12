package com.yashjit.scarlet.magic;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;

public final class SpiritBoard extends Block {
    // 0 is the rest, 1..26 are the alphabet, 27 is GOOD BYE.
    public static final IntegerProperty POINTER=IntegerProperty.create("pointer",0,27);
    public SpiritBoard(Properties p) { super(p); }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) { b.add(POINTER); }
    @Override protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext c) { return Block.box(0,0,1,16,2,15); }
    @Override protected InteractionResult useWithoutItem(BlockState s,Level level,BlockPos pos,Player who,BlockHitResult hit) {
        var point=hit.getLocation();
        boolean farewell=Math.abs(point.x-pos.getX()-.5)<=.24 && point.z-pos.getZ()>=.70;
        if (who instanceof ServerPlayer p) SpiritTrial.board(p,pos,farewell);
        return InteractionResult.SUCCESS;
    }
}
