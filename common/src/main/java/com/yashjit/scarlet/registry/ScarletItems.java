package com.yashjit.scarlet.registry;

import com.yashjit.scarlet.Scarlet;
import com.yashjit.scarlet.magic.RoadWitch;
import com.yashjit.scarlet.magic.TrialClothing;
import com.yashjit.scarlet.crown.CrownItem;
import com.yashjit.scarlet.crown.CrownStyle;
import com.yashjit.scarlet.darkhold.DarkholdItem;
import com.yashjit.scarlet.entity.ParkedCarItem;
import com.yashjit.scarlet.platform.Services;
import com.yashjit.scarlet.player.VisionForm;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.component.DataComponents;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

public final class ScarletItems {

    public static final java.util.List<Supplier<net.minecraft.world.item.SpawnEggItem>> WITCH_EGGS = new java.util.ArrayList<>();
    static {
        egg("wandering_witch", ScarletEntities.WANDERING_WITCH, null);
        for (RoadWitch witch : RoadWitch.values()) egg(witch.id, ScarletEntities.WANDERING_WITCH, witch);
        ScarletEntities.SALEM.forEach((member, type) -> egg("salem_" + member.id, type, null));
    }

    private static void egg(String id, Supplier<? extends net.minecraft.world.entity.EntityType<?>> type, RoadWitch witch) {
        WITCH_EGGS.add(register(id + "_spawn_egg", net.minecraft.world.item.SpawnEggItem::new,
                () -> new Item.Properties().delayedComponent(DataComponents.ENTITY_DATA, registries -> {
                    var tag = new net.minecraft.nbt.CompoundTag();
                    if (witch != null) tag.putString("RoadWitch", witch.id);
                    return net.minecraft.world.item.component.TypedEntityData.of(type.get(), tag);
                })));
    }

    public static final Supplier<CrownItem> WITCH_TIARA = crown("witch_tiara", CrownStyle.WITCH);
    public static final Supplier<CrownItem> WARLOCK_CROWN = crown("warlock_crown", CrownStyle.WARLOCK);
    public static final Supplier<CrownItem> WICCAN_CROWN = crown("wiccan_crown", CrownStyle.WICCAN);
    public static final Supplier<Item> AGATHA_BROOCH = register("agatha_brooch", Item::new,
            () -> new Item.Properties().stacksTo(1).component(DataComponents.EQUIPPABLE, Equippable.builder(EquipmentSlot.OFFHAND)
                    .setEquipSound(SoundEvents.ARMOR_EQUIP_LEATHER).build()));
    public static final Supplier<Item> MIRROR_LEAF = leaf("mirror_leaf", com.yashjit.scarlet.magic.Spell.GLAMOUR);
    public static final Supplier<Item> STONE_LEAF = leaf("stone_leaf", com.yashjit.scarlet.magic.Spell.TRANSMUTE);
    public static final Supplier<Item> DREAM_LEAF = leaf("dream_leaf", com.yashjit.scarlet.magic.Spell.DREAMBIND);
    public static final Supplier<Item> DANDELION_COMPASS = register("dandelion_compass", Item::new,
            () -> new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.RARE));
    public static final Supplier<Item> ORB_GRIMOIRE = leaf("orb_grimoire", com.yashjit.scarlet.magic.Spell.STARFIRE);
    public static final Supplier<Item> BEAM_GRIMOIRE = leaf("beam_grimoire", com.yashjit.scarlet.magic.Spell.ARC_BEAM);
    public static final Supplier<Item> RUNE_GRIMOIRE = leaf("rune_grimoire", com.yashjit.scarlet.magic.Spell.RUNE_TRAP);

    private static Supplier<Item> leaf(String name, com.yashjit.scarlet.magic.Spell spell) {
        return register(name, p -> new com.yashjit.scarlet.magic.GrimoireLeaf(p, spell), () -> new Item.Properties().stacksTo(16));
    }
    public static final Supplier<Item> SPEED_GOGGLES = register("speed_goggles", Item::new,
            () -> new Item.Properties().stacksTo(1).component(DataComponents.EQUIPPABLE, Equippable.builder(EquipmentSlot.HEAD)
                    .setEquipSound(SoundEvents.ARMOR_EQUIP_LEATHER).build()));
    public static final Supplier<Item> SPEED_SUIT = register("speed_suit", Item::new, () -> new Item.Properties().stacksTo(1));
    public static final Supplier<ParkedCarItem> PARKED_CAR = register("parked_car", ParkedCarItem::new, () -> new Item.Properties().stacksTo(1));
    public static final Supplier<DarkholdItem> DARKHOLD = register("darkhold", DarkholdItem::new, DarkholdItem::properties);
    /** A slice of toast, out of a toaster: a little more filling than the bread it was. */
    public static final Supplier<Item> TOAST = register("toast", Item::new,
            () -> new Item.Properties().food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.7F).build()));

    public static final Supplier<RoadWitch.Focus> WU_AMULET = roadFocus("wu_amulet", RoadWitch.ALICE);
    public static final Supplier<RoadWitch.Focus> KALE_VIAL = roadFocus("kale_vial", RoadWitch.JEN);
    public static final Supplier<RoadWitch.Focus> CALDERU_DECK = roadFocus("calderu_deck", RoadWitch.LILIA);
    public static final Supplier<RoadWitch.Focus> VIDAL_FLOWER = roadFocus("vidal_flower", RoadWitch.RIO);
    public static final Supplier<Item> THORN_BLADE = register("thorn_blade", Item::new,
            () -> new Item.Properties().sword(net.minecraft.world.item.ToolMaterial.IRON, 2.0F, -1.8F));

    public static final Supplier<Item> RAW_VIBRANIUM = material("raw_vibranium");
    public static final Supplier<Item> VIBRANIUM_INGOT = material("vibranium_ingot");
    public static final Supplier<Item> HORTON_SOURCE_CODE = material("horton_source_code");
    public static final Supplier<Item> MIND_STONE = material("mind_stone");
    public static final Supplier<Item> SPACE_STONE = material("space_stone");
    public static final Supplier<Item> REALITY_STONE = material("reality_stone");
    public static final Supplier<Item> POWER_STONE = material("power_stone");
    public static final Supplier<Item> TIME_STONE = material("time_stone");
    public static final Supplier<Item> SOUL_STONE = material("soul_stone");
    public static final Map<VisionForm, Supplier<VisionForm.Suit>> VISION_SUITS = new EnumMap<>(VisionForm.class);
    public static final Map<TrialClothing, Supplier<TrialClothing.Costume>> COSTUMES = new EnumMap<>(TrialClothing.class);

    static {
        for (var look : TrialClothing.CRAFTABLE) {
            COSTUMES.put(look, register(look.getSerializedName()+"_costume", p -> new TrialClothing.Costume(p,look),
                    () -> new Item.Properties().stacksTo(1).component(DataComponents.EQUIPPABLE, Equippable.builder(EquipmentSlot.CHEST)
                            .setEquipSound(SoundEvents.ARMOR_EQUIP_LEATHER).build())));
        }
        for (VisionForm form : VisionForm.values()) {
            VISION_SUITS.put(form, visionSuit(form.id, form));
        }
        // Keep existing Hex suits wearable in the classic wardrobe when loading older worlds.
        visionSuit("hex_vision_suit", VisionForm.MIND);
    }

    private static Supplier<VisionForm.Suit> visionSuit(String id, VisionForm form) {
        return register(id, properties -> new VisionForm.Suit(properties, form),
                () -> new Item.Properties().stacksTo(1).component(DataComponents.EQUIPPABLE,
                        Equippable.builder(EquipmentSlot.CHEST).setEquipSound(SoundEvents.ARMOR_EQUIP_IRON).build()));
    }

    private static Supplier<Item> material(String name) {
        return register(name, Item::new, Item.Properties::new);
    }

    private static Supplier<RoadWitch.Focus> roadFocus(String name, RoadWitch witch) {
        return register(name, p -> new RoadWitch.Focus(p,witch), () -> new Item.Properties().stacksTo(1));
    }

    private ScarletItems() {
    }

    public static void bootstrap() {
    }

    public static CrownItem crown(CrownStyle style) {
        return switch (style) {
            case WITCH -> WITCH_TIARA.get();
            case WARLOCK -> WARLOCK_CROWN.get();
            case WICCAN -> WICCAN_CROWN.get();
        };
    }

    private static Supplier<CrownItem> crown(String name, CrownStyle style) {
        return register(name, properties -> new CrownItem(style, properties), CrownItem::properties);
    }

    /**
     * The item that puts a block down, named after it.
     *
     * @param tall whether the block stands two high, like a door, and needs the space over it too
     */
    static Supplier<Item> blockItem(String name, Supplier<? extends Block> block, boolean tall) {
        return register(name, properties -> tall ? new DoubleHighBlockItem(block.get(), properties) : new BlockItem(block.get(), properties),
                () -> new Item.Properties().useBlockDescriptionPrefix());
    }

    private static <T extends Item> Supplier<T> register(String name, Function<Item.Properties, T> factory, Supplier<Item.Properties> properties) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Scarlet.id(name));
        return Services.REGISTRY.register(BuiltInRegistries.ITEM, name, () -> factory.apply(properties.get().setId(key)));
    }
}
