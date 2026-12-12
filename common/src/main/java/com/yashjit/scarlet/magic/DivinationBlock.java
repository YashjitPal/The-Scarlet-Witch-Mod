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
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;

public final class DivinationBlock extends Block {
    public enum Part implements StringRepresentable {
        DECK, SPACE, QUEEN, PENTACLES, KNIGHT, PRIESTESS, SWORDS, TOWER, REVERSED, DEATH,
        READER, VISITOR, MEMORY, BLADE, EMBEDDED, MAIDEN, MAIDEN_HEAD, OPEN, OPEN_HEAD,
        SHELF, SHELF_OPEN, SHADOW, MIRE, SEALED_DOOR, SEALED_DOOR_TOP,
        ROAD_SHOES, CHALK, WASHBOWL, SCRYING_GLASS, SPIRIT_ANCHOR, SEED_LOCKET, EARTH_BED, BLOSSOM,
        STEEL, STEEL_EDGE, STEEL_JOINT, STEEL_CORNER, SLATE, SLATE_EDGE, SLATE_JOINT, SLATE_CORNER,
        DRAWER, BODY_BAG, EMPTY_TRAY, WRIST_BINDING, OPEN_LOCKET, WITHERED, FISSURE,
        TUBE_0,TUBE_1,TUBE_2,TUBE_3,TUBE_4,TUBE_5,TUBE_6,TUBE_7,
        SPENT_0,SPENT_1,SPENT_2,SPENT_3,SPENT_4,SPENT_5,SPENT_6,SPENT_7,
        STEEL_LIT,STEEL_LIT_JOINT,STEEL_FADE,STEEL_FADE_JOINT,RETURN_HATCH,RETURN_HATCH_OPEN;
        public String getSerializedName() { return name().toLowerCase(Locale.ROOT); }
        public BlockState state() { return ScarletBlocks.DIVINATION.get().defaultBlockState().setValue(PART,this); }
    }
    static final EnumProperty<Part> PART=EnumProperty.create("part",Part.class);
    public DivinationBlock(Properties p) { super(p.lightLevel(s->{
        var part=s.getValue(PART);
        return part.ordinal()>=Part.TUBE_0.ordinal() && part.ordinal()<=Part.TUBE_7.ordinal()?14:0;
    })); }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) { b.add(PART); }
    @Override protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext c) {
        return switch(s.getValue(PART)) {
            case DECK,MEMORY -> Block.box(3,0,2,13,4,14);
            case SPACE,QUEEN,PENTACLES,KNIGHT,PRIESTESS,SWORDS,TOWER,REVERSED,DEATH -> Block.box(2,0,1,14,1,15);
            case READER,VISITOR -> Block.box(2,0,2,14,8,14);
            case BLADE,EMBEDDED -> Block.box(7,1,6,9,16,10);
            case OPEN,OPEN_HEAD -> Block.box(0,0,0,2,16,16);
            case SHELF_OPEN -> Block.box(0,0,0,16,16,2);
            case SEALED_DOOR,SEALED_DOOR_TOP -> Block.box(0,0,0,16,16,3);
            case SHADOW, MIRE -> Shapes.empty();
            case ROAD_SHOES -> Block.box(1,0,2,15,5,14);
            case CHALK,SEED_LOCKET -> Block.box(2,0,2,14,3,14);
            case WASHBOWL,SCRYING_GLASS,SPIRIT_ANCHOR -> Block.box(2,0,2,14,10,14);
            case EARTH_BED,BLOSSOM -> Block.box(0,0,0,16,5,16);
            case BODY_BAG,EMPTY_TRAY -> Block.box(0,0,0,16,9,16);
            case WITHERED,FISSURE,OPEN_LOCKET,WRIST_BINDING -> Block.box(1,0,1,15,3,15);
            case RETURN_HATCH -> Block.box(0,13,0,16,16,16);
            case RETURN_HATCH_OPEN -> Block.box(0,0,13,16,16,16);
            default -> Shapes.block();
        };
    }
    @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos p,Player who,BlockHitResult hit) {
        if(who instanceof ServerPlayer player) {
            var part=s.getValue(PART);
            switch(part) {
                case ROAD_SHOES,CHALK,WASHBOWL,SCRYING_GLASS,SPIRIT_ANCHOR,SEED_LOCKET,EARTH_BED,BLOSSOM,
                     BODY_BAG,EMPTY_TRAY,WRIST_BINDING,OPEN_LOCKET,WITHERED,FISSURE,RETURN_HATCH,RETURN_HATCH_OPEN -> EarthTrial.use(player,p,part);
                default -> { if(part.ordinal()<Part.ROAD_SHOES.ordinal()) DivinationTrial.use(player,p,part); }
            }
        }
        return InteractionResult.SUCCESS;
    }
}
