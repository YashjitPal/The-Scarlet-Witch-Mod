package com.yashjit.scarlet.client.dev;

import com.mojang.blaze3d.platform.InputConstants;
import com.yashjit.scarlet.config.EyeAlignment;
import com.yashjit.scarlet.config.ScarletClientConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.network.chat.Component;

final class EyeAlignmentChecks {
    private EyeAlignmentChecks() {}

    static void click(Minecraft mc, String key) {
        var screen = mc.gui.screen();
        var event = at(screen, key);
        screen.mouseClicked(event, false);
        screen.mouseReleased(event);
    }

    static void holdPreview(Minecraft mc, boolean held) {
        var screen = mc.gui.screen();
        var event = at(screen, "wardrobe.scarlet.preview_eyes");
        if (held) screen.mouseClicked(event, false);
        else screen.mouseReleased(event);
    }

    static void drag(Minecraft mc, boolean left, int dx, int dy) {
        var sc = mc.gui.screen();
        var start = at(sc, left ? "wardrobe.scarlet.left_eye" : "wardrobe.scarlet.right_eye");
        var end = new MouseButtonEvent(start.x() + dx, start.y() + dy, start.buttonInfo());
        sc.mouseClicked(start, false);
        sc.mouseDragged(end, dx, dy);
        sc.mouseReleased(end);
    }

    static void saved(Minecraft mc, EyeAlignment expected) {
        ScarletClientConfig.load();
        var actual = ScarletClientConfig.get().eyeAlignment(mc.player.getSkin().body().texturePath());
        if (!expected.equals(actual)) throw new IllegalStateException("Expected saved eyes " + expected + ", found " + actual);
    }

    private static MouseButtonEvent at(Screen screen, String key) {
        var widget = screen.children().stream().filter(AbstractWidget.class::isInstance).map(AbstractWidget.class::cast)
                .filter(w -> w.getMessage().getString().equals(Component.translatable(key).getString())).findFirst().orElseThrow(() ->
                        new IllegalStateException("Missing " + key + " on " + screen.getClass().getSimpleName()
                                + ", controls " + screen.children().stream().filter(AbstractWidget.class::isInstance)
                                .map(AbstractWidget.class::cast).map(w -> w.getMessage().getString()).toList()));
        return new MouseButtonEvent(widget.getX() + widget.getWidth()/2.0, widget.getY() + widget.getHeight()/2.0,
                new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, 0));
    }
}
