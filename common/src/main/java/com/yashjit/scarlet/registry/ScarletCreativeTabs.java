package com.yashjit.scarlet.registry;

import com.yashjit.scarlet.platform.Services;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class ScarletCreativeTabs {

    public static final Supplier<CreativeModeTab> MAIN = Services.REGISTRY.register(BuiltInRegistries.CREATIVE_MODE_TAB, "main",
            () -> Services.PLATFORM.createCreativeTab(
                    Component.translatable("itemGroup.scarlet"),
                    () -> new ItemStack(ScarletItems.WITCH_TIARA.get()),
                    () -> {
                        List<ItemStack> stacks = new ArrayList<>();
                        stacks.add(new ItemStack(ScarletItems.WITCH_TIARA.get()));
                        stacks.add(new ItemStack(ScarletItems.WARLOCK_CROWN.get()));
                        stacks.add(new ItemStack(ScarletItems.WICCAN_CROWN.get()));
                        stacks.add(new ItemStack(ScarletItems.AGATHA_BROOCH.get()));
                        stacks.add(new ItemStack(ScarletItems.WU_AMULET.get()));
                        stacks.add(new ItemStack(ScarletItems.KALE_VIAL.get()));
                        stacks.add(new ItemStack(ScarletItems.CALDERU_DECK.get()));
                        stacks.add(new ItemStack(ScarletItems.VIDAL_FLOWER.get()));
                        stacks.add(new ItemStack(ScarletItems.THORN_BLADE.get()));
                        ScarletItems.WITCH_EGGS.forEach(egg -> stacks.add(new ItemStack(egg.get())));
                        ScarletItems.VISION_SUITS.values().forEach(suit -> stacks.add(new ItemStack(suit.get())));
                        for (var material : List.of(ScarletBlocks.VIBRANIUM_ORE_ITEM, ScarletItems.RAW_VIBRANIUM,
                                ScarletItems.VIBRANIUM_INGOT, ScarletItems.HORTON_SOURCE_CODE, ScarletItems.MIND_STONE,
                                ScarletItems.SPACE_STONE, ScarletItems.REALITY_STONE, ScarletItems.POWER_STONE,
                                ScarletItems.TIME_STONE, ScarletItems.SOUL_STONE)) stacks.add(new ItemStack(material.get()));
                        stacks.add(new ItemStack(ScarletItems.MIRROR_LEAF.get()));
                        stacks.add(new ItemStack(ScarletItems.STONE_LEAF.get()));
                        stacks.add(new ItemStack(ScarletItems.DREAM_LEAF.get()));
                        stacks.add(new ItemStack(ScarletItems.ORB_GRIMOIRE.get()));
                        stacks.add(new ItemStack(ScarletItems.BEAM_GRIMOIRE.get()));
                        stacks.add(new ItemStack(ScarletItems.RUNE_GRIMOIRE.get()));
                        stacks.add(new ItemStack(ScarletItems.SPEED_GOGGLES.get()));
                        stacks.add(new ItemStack(ScarletItems.SPEED_SUIT.get()));
                        stacks.add(new ItemStack(ScarletItems.DARKHOLD.get()));
                        for (Supplier<Item> decor : ScarletBlocks.DECOR_ITEMS) {
                            stacks.add(new ItemStack(decor.get()));
                        }
                        stacks.add(new ItemStack(ScarletItems.PARKED_CAR.get()));
                        stacks.add(new ItemStack(ScarletItems.TOAST.get()));
                        return stacks;
                    }));

    public static final Supplier<CreativeModeTab> COSTUMES = Services.REGISTRY.register(BuiltInRegistries.CREATIVE_MODE_TAB, "costumes",
            () -> Services.PLATFORM.createCreativeTab(Component.translatable("itemGroup.scarlet.costumes"),
                    () -> ScarletItems.COSTUMES.get(com.yashjit.scarlet.magic.TrialClothing.GLINDA).get().getDefaultInstance(),
                    () -> ScarletItems.COSTUMES.values().stream().map(item -> item.get().getDefaultInstance()).toList()));

    public static final Supplier<CreativeModeTab> ROAD = Services.REGISTRY.register(BuiltInRegistries.CREATIVE_MODE_TAB, "witches_road",
            () -> Services.PLATFORM.createCreativeTab(Component.translatable("itemGroup.scarlet.road"),
                    () -> ScarletBlocks.GLOBE_PENDANT.get().asItem().getDefaultInstance(), parameters -> {
                        List<ItemStack> stacks = new ArrayList<>();
                        ScarletBlocks.ROAD_ITEMS.forEach(item -> stacks.add(item.get().getDefaultInstance()));
                        var paintings=parameters.holders().lookupOrThrow(net.minecraft.core.registries.Registries.PAINTING_VARIANT);
                        for (String id : List.of("the_binding","the_summons","the_singer","the_watchfire")) {
                            var key=net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.PAINTING_VARIANT,
                                    com.yashjit.scarlet.Scarlet.id(id));
                            paintings.get(key).ifPresent(variant -> {
                                var stack=net.minecraft.world.item.Items.PAINTING.getDefaultInstance();
                                stack.set(net.minecraft.core.component.DataComponents.PAINTING_VARIANT,variant);
                                stacks.add(stack);
                            });
                        }
                        return stacks;
                    }));
    public static final Supplier<CreativeModeTab> MINDSPACE = Services.REGISTRY.register(BuiltInRegistries.CREATIVE_MODE_TAB, "mindspace",
            () -> Services.PLATFORM.createCreativeTab(Component.translatable("itemGroup.scarlet.mindspace"),
                    () -> ScarletBlocks.PARLOUR_CHAIR.get().asItem().getDefaultInstance(),
                    () -> ScarletBlocks.MINDSPACE_ITEMS.stream().map(item -> item.get().getDefaultInstance()).toList()));

    private ScarletCreativeTabs() {
    }

    public static void bootstrap() {
    }
}
