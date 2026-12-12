package com.yashjit.scarlet.client.costume;

import com.yashjit.scarlet.Scarlet;
import com.yashjit.scarlet.player.RioForm;
import com.yashjit.scarlet.player.RoadAppearance;
import net.minecraft.world.entity.player.Player;
import com.yashjit.scarlet.registry.ScarletItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.*;

public final class RioProps {
    private static final ItemStack FLOWER = prop("death_flower");
    private RioProps() {}

    private static ItemStack prop(String id) {
        var stack = new ItemStack(Items.STICK);
        stack.set(DataComponents.ITEM_MODEL, Scarlet.id(id));
        return stack;
    }

    public static void poseFlower(HumanoidModel<?> model, HumanoidRenderState state) {
        boolean right = state.rightHandItemStack == FLOWER;
        if ((!right && state.leftHandItemStack != FLOWER) || state.isUsingItem || state.isVisuallySwimming
                || state.isFallFlying || state.swingAnimation > 0) return;
        var arm = right ? model.rightArm : model.leftArm;
        float rest = 1 - Math.min(1, state.walkAnimationSpeed);
        arm.xRot -= 0.42F * rest;
        arm.zRot += (right ? 1 : -1) * 0.15F * rest;
    }

    private static boolean hasPaleFlower(LivingEntity wearer) {
        if (wearer instanceof Player player) {
            var look = RoadAppearance.worn(player);
            return look != null && (look.outfit() == RoadAppearance.Outfit.CROWNED || look.outfit() == RoadAppearance.Outfit.VEILED);
        }
        return RioForm.of(wearer) != RioForm.GREEN;
    }

    public static void thirdPerson(LivingEntity wearer, ArmedEntityRenderState state) {
        if (!hasPaleFlower(wearer)) return;
        var resolver = Minecraft.getInstance().getItemModelResolver();
        var held = wearer.getOffhandItem();
        if (!held.isEmpty() && !held.is(ScarletItems.VIDAL_FLOWER.get())) return;
        boolean right = wearer.getMainArm() == HumanoidArm.LEFT;
        resolver.updateForLiving(right ? state.rightHandItemState : state.leftHandItemState, FLOWER,
                right ? ItemDisplayContext.THIRD_PERSON_RIGHT_HAND : ItemDisplayContext.THIRD_PERSON_LEFT_HAND,wearer);
        if (right) state.rightHandItemStack=FLOWER; else state.leftHandItemStack=FLOWER;
    }

    public static void firstPerson(LivingEntity wearer, FirstPersonHandsAndItemsRenderState state) {
        if (wearer.isInvisible() || !hasPaleFlower(wearer)) return;
        boolean right = wearer.getMainArm() == HumanoidArm.RIGHT;
        var resolver = Minecraft.getInstance().getItemModelResolver();
        if (state.offHandItem.is(ScarletItems.VIDAL_FLOWER.get())) {
            state.offHandItem = FLOWER;
            resolver.updateForLiving(state.offHandRenderState, FLOWER,
                    right ? ItemDisplayContext.FIRST_PERSON_LEFT_HAND : ItemDisplayContext.FIRST_PERSON_RIGHT_HAND,wearer);
        }
    }
}
