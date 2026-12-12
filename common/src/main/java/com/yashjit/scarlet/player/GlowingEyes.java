package com.yashjit.scarlet.player;

import com.yashjit.scarlet.crown.CrownItem;
import com.yashjit.scarlet.crown.CrownStyle;
import com.yashjit.scarlet.registry.ScarletDataComponents;
import com.yashjit.scarlet.registry.ScarletItems;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

public final class GlowingEyes {
    private GlowingEyes() {}

    public static ItemStack focus(LivingEntity wearer) {
        if (wearer.isSpectator()) return ItemStack.EMPTY;
        CrownStyle style = CrownItem.wornStyle(wearer);
        if (style == CrownStyle.WITCH || style == CrownStyle.WICCAN) return wearer.getItemBySlot(EquipmentSlot.HEAD);
        ItemStack brooch = wearer.getOffhandItem();
        return style == null && !Speed.wearsGoggles(wearer) && brooch.is(ScarletItems.AGATHA_BROOCH.get()) ? brooch : ItemStack.EMPTY;
    }

    public static boolean enabled(ItemStack focus) {
        return focus.getOrDefault(ScarletDataComponents.GLOWING_EYES.get(), false);
    }
}
