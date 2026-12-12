package com.yashjit.scarlet.decor;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;

public final class MorgueLamp extends StudioFurnishing {
    public MorgueLamp(Properties p) {
        super(p.lightLevel(s->s.getValue(BlockStateProperties.LIT)?14:0),Block.box(5,13,0,11,16,16));
        registerDefaultState(defaultBlockState().setValue(BlockStateProperties.LIT,true));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) {
        super.createBlockStateDefinition(b); b.add(BlockStateProperties.LIT);
    }
    @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos pos,Player p,BlockHitResult hit) {
        if(!l.isClientSide()) {
            l.setBlockAndUpdate(pos,s.cycle(BlockStateProperties.LIT));
            l.playSound(null,pos,SoundEvents.LEVER_CLICK,SoundSource.BLOCKS,.5F,.8F);
        }
        return InteractionResult.SUCCESS;
    }
}
