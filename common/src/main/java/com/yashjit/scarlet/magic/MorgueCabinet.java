package com.yashjit.scarlet.magic;

import com.yashjit.scarlet.registry.ScarletBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.*;

/** The front half only exists while the wall cabinet is extended. */
public final class MorgueCabinet extends GlazedTerracottaBlock {
    public static final IntegerProperty SLIDE=IntegerProperty.create("slide",0,3);
    public static final int CLOSED=0, OPENING=1, LOADED=2, EMPTY=3;
    private final boolean tray;
    public MorgueCabinet(Properties p,boolean tray) {
        super(p); this.tray=tray;
        registerDefaultState(defaultBlockState().setValue(SLIDE,CLOSED));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) {
        super.createBlockStateDefinition(b); b.add(SLIDE);
    }
    @Override protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext c) {
        if(!tray) return Shapes.block();
        return Block.box(0,0,0,16,s.getValue(SLIDE)==EMPTY?5:10,16);
    }
    public static BlockState state(boolean tray,Direction face,int slide) {
        return (tray?ScarletBlocks.MORGUE_CARRIER:ScarletBlocks.MORGUE_CABINET).get().defaultBlockState()
                .setValue(FACING,face).setValue(SLIDE,slide);
    }
    private static boolean matches(BlockState s,boolean tray,Direction face) {
        return s.is((tray?ScarletBlocks.MORGUE_CARRIER:ScarletBlocks.MORGUE_CABINET).get()) && s.getValue(FACING)==face;
    }
    static boolean start(ServerLevel l,BlockPos at,BlockState s) {
        if(s.getValue(SLIDE)!=CLOSED || !clear(l,at.relative(s.getValue(FACING)))) return false;
        l.setBlockAndUpdate(at,s.setValue(SLIDE,OPENING));
        l.playSound(null,at,SoundEvents.IRON_TRAPDOOR_OPEN,SoundSource.BLOCKS,.7F,.72F);
        l.scheduleTick(at,s.getBlock(),7); return true;
    }
    private static boolean clear(ServerLevel l,BlockPos at) {
        return l.isInWorldBounds(at) && l.getWorldBorder().isWithinBounds(at) && l.isEmptyBlock(at)
                && l.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class,new AABB(at).contract(0,.36,0),e->e.isAlive() && !e.isSpectator()).isEmpty();
    }
    @Override protected void tick(BlockState s,ServerLevel l,BlockPos at,RandomSource random) {
        if(tray || s.getValue(SLIDE)!=OPENING) return;
        var face=s.getValue(FACING); var nose=at.relative(face);
        if(!clear(l,nose)) { l.setBlockAndUpdate(at,s.setValue(SLIDE,CLOSED)); return; }
        l.setBlock(at,s.setValue(SLIDE,LOADED),Block.UPDATE_CLIENTS);
        l.setBlockAndUpdate(nose,state(true,face,LOADED));
        l.playSound(null,nose,SoundEvents.PISTON_EXTEND,SoundSource.BLOCKS,.48F,.82F);
    }
    @Override protected BlockState updateShape(BlockState s,LevelReader l,ScheduledTickAccess ticks,BlockPos at,Direction side,
                                             BlockPos other,BlockState neighbor,RandomSource random) {
        var face=s.getValue(FACING);
        if(tray && side==face.getOpposite() && (!matches(neighbor,false,face) || neighbor.getValue(SLIDE)<LOADED))
            return Blocks.AIR.defaultBlockState();
        if(!tray && side==face && s.getValue(SLIDE)>=LOADED && !matches(neighbor,true,face)) return s.setValue(SLIDE,CLOSED);
        return super.updateShape(s,l,ticks,at,side,other,neighbor,random);
    }
    @Override protected InteractionResult useWithoutItem(BlockState s, Level level,BlockPos pos,Player user,BlockHitResult hit) {
        if(!(user instanceof ServerPlayer p)) return InteractionResult.SUCCESS;
        var l=p.level(); var face=s.getValue(FACING);
        var at=tray?pos.relative(face.getOpposite()):pos; var nose=at.relative(face);
        var cabinet=l.getBlockState(at);
        if(!matches(cabinet,false,face)) return InteractionResult.PASS;
        int slide=cabinet.getValue(SLIDE);
        if(slide==CLOSED) { start(l,at,cabinet); return InteractionResult.SUCCESS; }
        if(slide==OPENING) return InteractionResult.SUCCESS;
        if(EarthTrial.useCarrier(p,nose,slide==EMPTY)) return InteractionResult.SUCCESS;
        if(tray && slide==LOADED) {
            l.setBlockAndUpdate(at,state(false,face,EMPTY));
            l.setBlockAndUpdate(nose,state(true,face,EMPTY));
            l.playSound(null,nose,SoundEvents.ARMOR_EQUIP_LEATHER.value(),SoundSource.BLOCKS,.75F,.8F);
        } else {
            l.setBlockAndUpdate(at,state(false,face,CLOSED));
            l.playSound(null,at,SoundEvents.PISTON_CONTRACT,SoundSource.BLOCKS,.5F,.85F);
        }
        return InteractionResult.SUCCESS;
    }
}
