package com.yashjit.scarlet.client.costume;

import com.yashjit.scarlet.network.GlowingEyesPayload;
import com.yashjit.scarlet.platform.Services;
import com.yashjit.scarlet.player.GlowingEyes;
import net.minecraft.client.gui.Font;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.Checkbox;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;

final class EyeGlowOption {
    private final Identifier focusItem;
    private boolean enabled;

    EyeGlowOption(Player player) {
        var focus = GlowingEyes.focus(player);
        focusItem = BuiltInRegistries.ITEM.getKey(focus.getItem());
        enabled = GlowingEyes.enabled(focus);
    }

    Checkbox checkbox(Font font, int x, int y) {
        return Checkbox.builder(Component.translatable("wardrobe.scarlet.glowing_eyes"), font)
                .pos(x, y).selected(enabled).onValueChange((box, checked) -> {
                    enabled = checked;
                    Services.NETWORK.sendToServer(new GlowingEyesPayload(focusItem, checked));
                }).build();
    }

    Button alignButton(Screen wardrobe, int right, int y) {
        var mc = Minecraft.getInstance();
        var label = Component.translatable("wardrobe.scarlet.align");
        int width = mc.font.width(label) + 12;
        return Button.builder(label, b -> {
            if (mc.player != null) mc.gui.setScreen(new EyeAlignmentScreen(wardrobe, mc.player));
        }).bounds(right - width, y, width, 18)
                .tooltip(Tooltip.create(Component.translatable("wardrobe.scarlet.align_eyes"))).build();
    }
}
