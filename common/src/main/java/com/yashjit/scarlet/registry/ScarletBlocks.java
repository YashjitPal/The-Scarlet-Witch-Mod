package com.yashjit.scarlet.registry;

import com.yashjit.scarlet.Scarlet;
import com.yashjit.scarlet.decor.CarBodyBlock;
import com.yashjit.scarlet.decor.ClockBlock;
import com.yashjit.scarlet.decor.CouchBlock;
import com.yashjit.scarlet.decor.DecorBlock;
import com.yashjit.scarlet.decor.EraDecor;
import com.yashjit.scarlet.decor.MoonDialDoor;
import com.yashjit.scarlet.decor.RibbonGlass;
import com.yashjit.scarlet.decor.StudioFurnishing;
import com.yashjit.scarlet.decor.RefrigeratorBlock;
import com.yashjit.scarlet.decor.SeatBlock;
import com.yashjit.scarlet.decor.StoveBlock;
import com.yashjit.scarlet.decor.SwitchedDecorBlock;
import com.yashjit.scarlet.decor.TelephoneBlock;
import com.yashjit.scarlet.decor.ToasterBlock;
import com.yashjit.scarlet.decor.WallDecorBlock;
import com.yashjit.scarlet.platform.Services;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.function.ToIntFunction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The era decorations: furniture that changes model with the Hex's era, which its homes are furnished with.
 */
public final class ScarletBlocks {

    /** Every decoration's item, in the order they show in the creative tab. */
    public static final List<Supplier<Item>> DECOR_ITEMS = new ArrayList<>();
    public static final List<Supplier<Item>> ROAD_ITEMS = new ArrayList<>();
    public static final List<Supplier<Item>> MINDSPACE_ITEMS = new ArrayList<>();

    /** How high the cushion is on each era's couch and armchair, in sixteenths of a block. */
    private static final float[] COUCH_SEATS = {7, 6.5F, 7.5F, 7, 8, 6.5F};
    private static final float[] COUCH_BACKS = {14, 12, 14, 13.5F, 15, 12};
    private static final float[] CHAIR_SEATS = {7, 6, 7.5F, 6, 8, 7};
    private static final float[] CHAIR_BACKS = {15.5F, 14, 15, 16, 15, 14};
    /** How far up into its upper block each era's refrigerator reaches. */
    private static final float[] FRIDGE_TOPS = {13.5F, 14, 14, 14, 14, 15};

    public static final Supplier<Block> TELEVISION = register("television", p -> new SwitchedDecorBlock(p, DecorBlock.byEra(
                    box(1, 0, 3, 15, 14.5, 13), box(2, 0, 4, 14, 15, 13), box(0, 0, 2, 16, 12, 14), box(1, 0, 3, 15, 15, 13),
                    box(0, 0, 3, 16, 15, 13), box(0, 0, 4, 16, 15.5, 13)),
                    SwitchedDecorBlock.Kind.TELEVISION, false, SoundEvents.STONE_BUTTON_CLICK_ON, SoundEvents.STONE_BUTTON_CLICK_OFF),
            decor(MapColor.WOOD, SoundType.WOOD).lightLevel(lit(7)), false);
    public static final Supplier<Block> RADIO = register("radio", p -> new SwitchedDecorBlock(p, DecorBlock.byEra(
                    box(3, 0, 6, 13, 8.5, 11), box(1, 0, 2, 15, 14, 14), box(1, 0, 3, 15, 7, 13), box(1, 0, 6, 15, 11.5, 10),
                    box(0.5, 0, 5, 15.5, 9, 12), box(5, 0, 5, 11, 9.5, 11)),
                    SwitchedDecorBlock.Kind.RADIO, false, SoundEvents.STONE_BUTTON_CLICK_ON, SoundEvents.STONE_BUTTON_CLICK_OFF),
            decor(MapColor.WOOD, SoundType.WOOD).lightLevel(lit(3)), false);
    public static final Supplier<Block> TELEPHONE = register("telephone", p -> new TelephoneBlock(p, DecorBlock.byEra(
                    box(3, 0, 4.5, 13, 7, 11), box(4, 0, 5, 12, 4.5, 11), box(3.5, 0, 5, 12.5, 5, 11), box(4, 0, 5, 12, 5.5, 11),
                    box(5, 0, 6, 11, 10, 11), box(5, 0, 4, 11, 1.5, 12))),
            decor(MapColor.COLOR_BLACK, SoundType.STONE), false);
    public static final Supplier<Block> COUCH = register("couch", p -> new CouchBlock(p, state -> {
                int era = state.getValue(EraDecor.ERA).ordinal();
                return Shapes.or(box(0, 0, 1, 16, COUCH_SEATS[era], 16), box(0, 0, 12.5, 16, COUCH_BACKS[era], 16));
            }, state -> COUCH_SEATS[state.getValue(EraDecor.ERA).ordinal()] / 16.0),
            decor(MapColor.WOOL, SoundType.WOOL), false);
    public static final Supplier<Block> ARMCHAIR = register("armchair", p -> new SeatBlock(p, state -> {
                int era = state.getValue(EraDecor.ERA).ordinal();
                return Shapes.or(box(0, 0, 1, 16, CHAIR_SEATS[era], 16), box(0, 0, 12, 16, CHAIR_BACKS[era], 16));
            }, state -> CHAIR_SEATS[state.getValue(EraDecor.ERA).ordinal()] / 16.0),
            decor(MapColor.WOOL, SoundType.WOOL), false);
    public static final Supplier<Block> LAMP = register("lamp", p -> new SwitchedDecorBlock(p, DecorBlock.byEra(
                    box(4, 0, 4, 12, 13, 12), box(4.5, 0, 4.5, 11.5, 10.25, 11.5), box(6, 0, 6, 10, 12.5, 10), box(5, 0, 5, 11, 12, 11),
                    box(4.5, 0, 4.5, 11.5, 13, 11.5), box(5, 0, 5, 11, 6.5, 11)),
                    SwitchedDecorBlock.Kind.LAMP, true, SoundEvents.STONE_BUTTON_CLICK_ON, SoundEvents.STONE_BUTTON_CLICK_OFF),
            decor(MapColor.WOOL, SoundType.WOOL).lightLevel(lit(14)), false);
    public static final Supplier<Block> REFRIGERATOR = register("refrigerator", p -> new RefrigeratorBlock(p, state -> {
                if (state.getValue(RefrigeratorBlock.HALF) == DoubleBlockHalf.LOWER) {
                    return box(0.5, 0, 2.5, 15.5, 16, 15);
                }
                return box(0.5, 0, 2.5, 15.5, FRIDGE_TOPS[state.getValue(EraDecor.ERA).ordinal()], 15);
            }),
            decor(MapColor.SNOW, SoundType.METAL).strength(1.5F).lightLevel(state -> state.getValue(RefrigeratorBlock.OPEN) ? 6 : 0), true);
    public static final Supplier<Block> STOVE = register("stove", p -> new StoveBlock(p, state -> box(0, 0, 2, 16, 16, 16)),
            decor(MapColor.SNOW, SoundType.METAL).strength(1.5F).lightLevel(lit(6)), false);
    public static final Supplier<Block> TOASTER = register("toaster", p -> new ToasterBlock(p, DecorBlock.byEra(
                    box(4, 0, 6, 12.75, 5.75, 10), box(3.5, 0, 6, 13.25, 5, 10), box(4, 0, 5.9, 12.75, 5, 10.1), box(4, 0, 5.6, 12.75, 5.5, 10),
                    box(3, 0, 4.8, 13.75, 6, 11), box(4, 0, 5.8, 12.75, 6, 10))),
            decor(MapColor.METAL, SoundType.METAL).lightLevel(lit(3)), false);
    public static final Supplier<Block> WALL_CLOCK = register("wall_clock", p -> new ClockBlock(p, DecorBlock.byEra(
                    box(0, 0, 14.75, 16, 16, 16), box(0, 0, 14.75, 16, 16, 16), box(3.5, 1, 13.5, 12.5, 15.5, 16), box(3, 3, 15, 13, 13, 16),
                    box(3, 3, 15, 13, 13, 16), box(1.5, 1.5, 15, 14.5, 14.5, 16))),
            decor(MapColor.WOOD, SoundType.WOOD).noCollision(), false);
    public static final Supplier<Block> PICTURE_FRAME = register("picture_frame", p -> new WallDecorBlock(p, state -> box(2, 3, 15, 14, 13, 16)),
            decor(MapColor.WOOD, SoundType.WOOD).noCollision(), false);
    public static final Supplier<Block> POSTER = register("poster", p -> new WallDecorBlock(p, state -> box(0.5, 0, 15.5, 15.5, 16, 16)),
            decor(MapColor.SNOW, SoundType.WOOL).noCollision().instabreak(), false);

    /** What a parked car is drawn from; never put down, and with no item. */
    public static final Supplier<Block> CAR_BODY = registerHidden("car_body", CarBodyBlock::new,
            BlockBehaviour.Properties.of().noOcclusion().noLootTable().noCollision());

    private ScarletBlocks() {
    }

    public static final Supplier<Block> MINDSPACE_WALLPAPER = mindspace("mindspace_wallpaper",
            net.minecraft.world.level.block.GlazedTerracottaBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_WHITE).strength(1.4F));
    public static final Supplier<Block> PARLOUR_CHAIR = towerChair("parlour_chair");
    public static final Supplier<Block> PARLOUR_TABLE_END = parlourTable("parlour_table_end");
    public static final Supplier<Block> PARLOUR_TABLE_CENTER = parlourTable("parlour_table_center");
    private static Supplier<Block> parlourTable(String id) {
        return mindspace(id,p -> new StudioFurnishing(p,Shapes.or(box(0,8,0,16,10,16),box(4,0,2,9,8,14))),
                decor(MapColor.WOOD,SoundType.WOOD));
    }
    public static final Supplier<Block> DINING_CHAIR = towerChair("dining_chair");
    public static final Supplier<Block> CINEMA_CHAIR = towerChair("cinema_chair");
    public static final Supplier<Block> PARLOUR_SOFA = mindspace("parlour_sofa",
            p -> new CouchBlock(p,s -> Shapes.or(box(0,0,2,16,7,15),box(0,7,12,16,14,15)),s -> 7/16.0),
            decor(MapColor.COLOR_YELLOW,SoundType.WOOL));
    public static final Supplier<Block> TOWER_BANISTER = mindspace("tower_banister",
            p -> new StudioFurnishing(p,Shapes.or(box(5,0,0,11,18,8),box(5,0,8,11,11,16))),
            decor(MapColor.WOOD,SoundType.WOOD));
    public static final Supplier<Block> ENGINE_BEARING = mindspace("engine_bearing",com.yashjit.scarlet.decor.EngineBearing::new,
            decor(MapColor.COLOR_CYAN,SoundType.COPPER).strength(2));
    public static final Supplier<Block> ENGINE_JACKET = mindspace("engine_jacket",
            net.minecraft.world.level.block.GlazedTerracottaBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN).sound(SoundType.COPPER).strength(2));
    public static final Supplier<Block> TOWER_PEDESTAL = mindspace("tower_pedestal",
            p -> new StudioFurnishing(p,box(4,0,4,12,16,12)),decor(MapColor.WOOD,SoundType.WOOD));
    public static final Supplier<Block> TOWER_LAMPSHADE = mindspace("tower_lampshade",
            p -> new StudioFurnishing(p,box(2,0,2,14,12,14)),decor(MapColor.GOLD,SoundType.LANTERN).lightLevel(s -> 15));
    private static Supplier<Block> towerChair(String id) {
        return mindspace(id,p -> new SeatBlock(p,s -> Shapes.or(box(1,0,2,15,7,15),box(1,7,12,15,15,16)),s -> 7/16.0),
                decor(MapColor.WOOD,SoundType.WOOD));
    }
    public static final Supplier<Block> VIBRANIUM_ORE = registerHidden("vibranium_ore", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.DEEPSLATE).sound(SoundType.DEEPSLATE)
                    .strength(5.0F, 6.0F).requiresCorrectToolForDrops());
    public static final Supplier<Block> ROAD_CLEARANCE = registerHidden("road_clearance", net.minecraft.world.level.block.AirBlock::new,
            BlockBehaviour.Properties.of().noCollision().noOcclusion().noLootTable().replaceable()
                    .strength(-1, 3600000).pushReaction(PushReaction.IMMOVEABLE));
    public static final Supplier<Item> VIBRANIUM_ORE_ITEM = ScarletItems.blockItem("vibranium_ore", VIBRANIUM_ORE, false);

    public static final Supplier<Block> ROAD_INDIGO_LEAVES = woodlandFloor("road_indigo_leaves", 8);
    public static final Supplier<Block> ROAD_VIOLET_LEAVES = woodlandFloor("road_violet_leaves", 8);
    public static final Supplier<Block> ROAD_EMBER_LEAVES = woodlandFloor("road_ember_leaves", 7);
    public static final Supplier<Block> ROAD_FERN = road("road_fern", Block::new,
            BlockBehaviour.Properties.of().noCollision().noOcclusion().instabreak().sound(SoundType.GRASS));
    public static final Supplier<Block> ROAD_FOREST_SOIL = woodlandFloor("road_forest_soil", 0);
    public static final Supplier<Block> ROAD_ELM = road("road_elm", net.minecraft.world.level.block.RotatedPillarBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).sound(SoundType.WOOD).strength(2));
    public static final Supplier<Block> ROAD_BOUGH = road("road_bough", com.yashjit.scarlet.magic.RoadBough::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).sound(SoundType.WOOD).strength(1).noOcclusion());
    public static final Supplier<Block> ROAD_STUMP = road("road_stump", com.yashjit.scarlet.magic.RoadStump::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).sound(SoundType.WOOD).strength(2).noOcclusion());
    public static final Supplier<Block> ROAD_CANOPY = road("road_canopy", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLUE).sound(SoundType.AZALEA_LEAVES).strength(0.2F));
    public static final Supplier<Block> TRIAL_FLOOD = registerHidden("trial_flood", com.yashjit.scarlet.magic.TrialFlood::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.WATER).noCollision().noOcclusion().strength(-1,3600000)
                    .noLootTable().pushReaction(PushReaction.IMMOVEABLE));
    public static final Supplier<Block> WATER_TRIAL = registerHidden("water_trial", com.yashjit.scarlet.magic.WaterTrialBlock::new,
            BlockBehaviour.Properties.of().strength(-1, 3600000).noOcclusion().noLootTable().pushReaction(PushReaction.IMMOVEABLE)
                    .lightLevel(s -> s.getValue(com.yashjit.scarlet.magic.WaterTrialBlock.FIXTURE) ==
                            com.yashjit.scarlet.magic.WaterTrialBlock.Fixture.ANTIDOTE ? 13 : 0));
    public static final Supplier<Block> STUDIO = registerHidden("protection_studio", com.yashjit.scarlet.magic.StudioBlock::new,
            BlockBehaviour.Properties.of().strength(-1,3600000).noLootTable().noOcclusion().pushReaction(PushReaction.IMMOVEABLE));
    public static final Supplier<Block> MOON_DIAL_DOOR = road("moon_dial_door", MoonDialDoor::new,
            decor(MapColor.COLOR_CYAN, SoundType.WOOD).strength(2).lightLevel(s -> 12).emissiveRendering(s -> true), true);
    public static final Supplier<Block> CAMP_LOG = road("camp_log",
            p -> new SeatBlock(p,s -> box(0,0,3,16,8,13),s -> .5),decor(MapColor.WOOD,SoundType.WOOD));
    public static final Supplier<Block> SPIRIT_PROP = registerHidden("spirit_cabin", com.yashjit.scarlet.magic.SpiritProp::new,
            BlockBehaviour.Properties.of().strength(-1,3600000).noLootTable().noOcclusion().pushReaction(PushReaction.IMMOVEABLE)
                    .lightLevel(s -> switch (s.getValue(com.yashjit.scarlet.magic.SpiritProp.PART)) {
                        case LAMP, MOON, RETURN_LANTERN -> 14; case GARLAND, WRAPPED_POST, CRT -> 9; case EVANORA, WATER -> 7; default -> 0;
                    }));
    public static final Supplier<Block> DIVINATION = registerHidden("divination_chamber", com.yashjit.scarlet.magic.DivinationBlock::new,
            BlockBehaviour.Properties.of().strength(-1,3600000).noLootTable().noOcclusion().pushReaction(PushReaction.IMMOVEABLE));
    public static final Supplier<Block> SPIRIT_BOARD = registerHidden("spirit_board", com.yashjit.scarlet.magic.SpiritBoard::new,
            BlockBehaviour.Properties.of().strength(-1,3600000).noLootTable().noOcclusion().pushReaction(PushReaction.IMMOVEABLE));
    public static final Supplier<Block> RIBBON_GLASS = road("ribbon_glass", RibbonGlass::new,
            decor(MapColor.TERRACOTTA_ORANGE, SoundType.GLASS).strength(.3F).lightLevel(s -> 12), false);
    public static final Supplier<Block> JEWEL_GLASS = road("jewel_glass",
            p -> new StudioFurnishing(p, box(0, 0, 6, 16, 16, 10)),
            decor(MapColor.TERRACOTTA_ORANGE, SoundType.GLASS).strength(.3F).lightLevel(s -> 8), false);
    public static final Supplier<Block> GLOBE_PENDANT = road("globe_pendant",
            p -> new StudioFurnishing(p, box(0, 1, 1, 16, 16, 15)),
            decor(MapColor.GOLD, SoundType.LANTERN).lightLevel(s -> 15), false);
    public static final Supplier<Block> STUDIO_LOUNGE_CHAIR = road("studio_lounge_chair",
            p -> new SeatBlock(p, s -> Shapes.or(box(0, 0, 2, 16, 7, 15), box(1, 7, 11, 15, 14, 15)), s -> 7 / 16.0),
            decor(MapColor.COLOR_RED, SoundType.WOOL), false);
    public static final Supplier<Block> STUDIO_COCKTAIL_TABLE = road("studio_cocktail_table",
            p -> new StudioFurnishing(p, box(1, 0, 2, 15, 7, 14)), decor(MapColor.WOOD, SoundType.WOOD), false);
    public static final Supplier<Block> STUDIO_FIELDSTONE = road("studio_fieldstone", Block::new,
            BlockBehaviour.Properties.of().strength(1.6F).sound(SoundType.STONE).mapColor(MapColor.TERRACOTTA_ORANGE), false);
    public static final Supplier<Block> COAST_SKY = registerHidden("coast_sky", com.yashjit.scarlet.magic.CoastSkyBlock::new,
            BlockBehaviour.Properties.of().strength(-1,3600000).noLootTable().lightLevel(s -> 15)
                    .emissiveRendering(s -> true));
    public static final Supplier<Block> DUNE_SAND = road("dune_sand", Block::new,
            BlockBehaviour.Properties.of().sound(SoundType.SAND).strength(0.5F).mapColor(MapColor.SAND).lightLevel(s -> 10));

    public static final Supplier<Block> MORGUE_STEEL = road("riveted_steel_panel",Block::new,
            BlockBehaviour.Properties.of().strength(3).sound(SoundType.METAL).mapColor(MapColor.METAL),false);
    public static final Supplier<Block> MORGUE_SLATE = road("slate_floor_tile",Block::new,
            BlockBehaviour.Properties.of().strength(2).sound(SoundType.DEEPSLATE_TILES).mapColor(MapColor.COLOR_GRAY),false);
    public static final Supplier<Block> MORGUE_CABINET = road("morgue_cabinet",p->new com.yashjit.scarlet.magic.MorgueCabinet(p,false),
            decor(MapColor.METAL,SoundType.METAL).strength(3).pushReaction(PushReaction.IMMOVEABLE),false);
    public static final Supplier<Block> MORGUE_CARRIER = registerHidden("morgue_carrier",p->new com.yashjit.scarlet.magic.MorgueCabinet(p,true),
            decor(MapColor.METAL,SoundType.METAL).strength(1).noLootTable().pushReaction(PushReaction.IMMOVEABLE));
    public static final Supplier<Block> GROW_TUBE = road("violet_grow_tube",com.yashjit.scarlet.decor.MorgueLamp::new,
            decor(MapColor.COLOR_PURPLE,SoundType.GLASS),false);
    public static final Supplier<Block> EXAMINATION_TRAY = morgueProp("examination_tray",box(0,0,0,16,6,16));
    public static final Supplier<Block> WASHBOWL = morgueProp("steel_washbowl",box(2,0,2,14,6,14));
    public static final Supplier<Block> STANDING_GLASS = morgueProp("standing_scrying_glass",box(2,0,3,14,13,13));
    public static final Supplier<Block> CHALK = morgueProp("ritual_chalk_dish",box(1,0,2,15,3,14));
    public static final Supplier<Block> ANCHOR = morgueProp("spirit_anchor",box(3,0,3,13,12,13));
    public static final Supplier<Block> LOCKET = morgueProp("keepsake_locket",box(1,0,2,15,3,14));
    private static Supplier<Block> morgueProp(String name,VoxelShape shape) {
        return road(name,p->new StudioFurnishing(p,shape),decor(MapColor.METAL,SoundType.METAL),false);
    }
    private static Supplier<Block> woodlandFloor(String name, int light) {
        return road(name, Block::new, BlockBehaviour.Properties.of().mapColor(MapColor.PODZOL)
                .sound(SoundType.ROOTED_DIRT).strength(0.55F).lightLevel(state -> light));
    }

    private static Supplier<Block> registerHidden(String name, Function<BlockBehaviour.Properties, Block> factory, BlockBehaviour.Properties properties) {
        ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, Scarlet.id(name));
        return Services.REGISTRY.register(BuiltInRegistries.BLOCK, name, () -> factory.apply(properties.setId(key)));
    }


    public static void bootstrap() {
        TrialFurnishings.register();
    }

    public static final Supplier<Block> RADIAL_LIGHT = road("radial_grow_light", com.yashjit.scarlet.decor.RadialGrowLight::new,
            decor(MapColor.COLOR_PURPLE, SoundType.LANTERN));
    public static final Supplier<Block> PARLOUR_BOARD = road("parlour_spirit_board", com.yashjit.scarlet.decor.ParlourBoard::new,
            decor(MapColor.WOOD, SoundType.WOOD));

    private static Supplier<Block> mindspace(String name, Function<BlockBehaviour.Properties, Block> factory, BlockBehaviour.Properties properties) {
        var block = registerHidden(name, factory, properties);
        MINDSPACE_ITEMS.add(ScarletItems.blockItem(name, block, false));
        return block;
    }

    static Supplier<Block> road(String name, Function<BlockBehaviour.Properties, Block> factory, BlockBehaviour.Properties properties) {
        return road(name, factory, properties, false);
    }

    static Supplier<Block> road(String name, Function<BlockBehaviour.Properties, Block> factory, BlockBehaviour.Properties properties, boolean tall) {
        var block = registerHidden(name, factory, properties);
        ROAD_ITEMS.add(ScarletItems.blockItem(name, block, tall));
        return block;
    }

    private static BlockBehaviour.Properties decor(MapColor color, SoundType sound) {
        return BlockBehaviour.Properties.of().mapColor(color).sound(sound).strength(0.8F).noOcclusion().pushReaction(PushReaction.POPPED);
    }

    private static ToIntFunction<BlockState> lit(int light) {
        return state -> state.getValue(SwitchedDecorBlock.LIT) ? light : 0;
    }

    private static VoxelShape box(double x0, double y0, double z0, double x1, double y1, double z1) {
        return Block.box(x0, y0, z0, x1, y1, z1);
    }

    private static Supplier<Block> register(String name, Function<BlockBehaviour.Properties, Block> factory, BlockBehaviour.Properties properties,
                                            boolean tall) {
        ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, Scarlet.id(name));
        Supplier<Block> block = Services.REGISTRY.register(BuiltInRegistries.BLOCK, name, () -> factory.apply(properties.setId(key)));
        DECOR_ITEMS.add(ScarletItems.blockItem(name, block, tall));
        return block;
    }
}
