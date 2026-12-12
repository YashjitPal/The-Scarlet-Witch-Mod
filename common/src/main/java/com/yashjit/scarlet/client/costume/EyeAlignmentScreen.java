package com.yashjit.scarlet.client.costume;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import com.yashjit.scarlet.client.render.Pixels;
import com.yashjit.scarlet.config.EyeAlignment;
import com.yashjit.scarlet.config.ScarletClientConfig;
import com.yashjit.scarlet.player.GlowingEyes;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Checkbox;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.item.Item;

final class EyeAlignmentScreen extends Screen {
    private static final int CELL = 16;
    private final Screen wardrobe;
    private final Item focus;
    private final Identifier skin;
    private final Pixels.Ramp ramp;
    private EyeAlignment draft;
    private boolean anchorLeft = true;
    private boolean preview;
    private EyeHandle left, right;
    private Button reset;

    EyeAlignmentScreen(Screen wardrobe, LocalPlayer player) {
        super(Component.translatable("wardrobe.scarlet.align_eyes"));
        this.wardrobe = wardrobe;
        focus = GlowingEyes.focus(player).getItem();
        skin = player.getSkin().body().texturePath();
        ramp = Pixels.Ramp.ofCaster(player);
        draft = ScarletClientConfig.get().eyeAlignment(skin);
    }

    @Override protected void init() {
        preview = false;
        int x = width / 2 + 16, y = faceY();
        left = addRenderableWidget(new EyeHandle(true));
        right = addRenderableWidget(new EyeHandle(false));
        addRenderableWidget(Checkbox.builder(Component.translatable("wardrobe.scarlet.mirror"), font)
                .pos(x, y + 2).selected(draft.mirror()).onValueChange((box, checked) -> {
                    draft = draft.withMirror(checked, anchorLeft);
                    placeHandles();
                }).build());
        addRenderableWidget(new PreviewButton(x, y + 27));
        reset = addRenderableWidget(Button.builder(Component.translatable("wardrobe.scarlet.reset_eyes"), b -> {
            draft = EyeAlignment.DEFAULT.withMirror(draft.mirror(), true);
            placeHandles();
        }).bounds(x, y + 51, 110, 20).build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, b -> onClose()).bounds(x, y + 86, 110, 20).build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> {
            ScarletClientConfig.get().setEyeAlignment(skin, draft);
            onClose();
        }).bounds(x, y + 108, 110, 20).build());
        placeHandles();
    }

    private int faceX() { return width / 2 - 128; }
    private int faceY() { return height / 2 - 54; }

    private void placeHandles() {
        left.setPosition(faceX() + draft.leftX() * CELL, faceY() + draft.leftY() * CELL);
        right.setPosition(faceX() + draft.rightX() * CELL, faceY() + draft.rightY() * CELL);
        reset.active = !draft.equals(EyeAlignment.DEFAULT.withMirror(draft.mirror(), true));
    }

    @Override public void tick() {
        if (minecraft.player == null || !GlowingEyes.focus(minecraft.player).is(focus)) minecraft.gui.setScreen(null);
        else if (!skin.equals(minecraft.player.getSkin().body().texturePath())) onClose();
        if (!minecraft.isWindowActive()) preview = false;
    }

    @Override public void onClose() { minecraft.gui.setScreen(wardrobe); }
    @Override public boolean isPauseScreen() { return false; }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partial) {
        int x = faceX(), y = faceY();
        g.fill(x - 12, y - 32, width / 2 + 140, y + 140, 0xF41E1C24);
        g.fill(x - 12, y - 32, width / 2 + 140, y - 31, ramp.opaque(Pixels.BRIGHT));
        g.centeredText(font, title, width / 2, y - 20, 0xFFF5F0F0);
        boolean hat = minecraft.player != null && minecraft.player.isModelPartShown(PlayerModelPart.HAT);
        PlayerFaceExtractor.extractRenderState(g, skin, x, y, 8 * CELL, hat, false, -1);
        super.extractRenderState(g, mouseX, mouseY, partial);
    }

    private final class EyeHandle extends AbstractWidget {
        final boolean isLeft;
        private double grabX, grabY;

        EyeHandle(boolean isLeft) {
            super(0, 0, CELL * 2, CELL, Component.translatable(isLeft ? "wardrobe.scarlet.left_eye" : "wardrobe.scarlet.right_eye"));
            this.isLeft = isLeft;
        }

        @Override public void onClick(MouseButtonEvent event, boolean doubleClick) {
            anchorLeft = isLeft;
            grabX = event.x() - getX();
            grabY = event.y() - getY();
        }

        @Override protected void onDrag(MouseButtonEvent event, double dx, double dy) {
            moveEye((int)Math.round((event.x() - grabX - faceX()) / CELL), (int)Math.round((event.y() - grabY - faceY()) / CELL));
        }

        @Override public boolean keyPressed(KeyEvent event) {
            int x = draft.x(isLeft), y = draft.y(isLeft);
            switch (event.key()) {
                case InputConstants.KEY_LEFT -> x--;
                case InputConstants.KEY_RIGHT -> x++;
                case InputConstants.KEY_UP -> y--;
                case InputConstants.KEY_DOWN -> y++;
                default -> { return super.keyPressed(event); }
            }
            moveEye(x, y);
            return true;
        }

        private void moveEye(int x, int y) {
            anchorLeft = isLeft;
            draft = draft.move(isLeft, x, y);
            placeHandles();
        }

        @Override protected void extractWidgetRenderState(GuiGraphicsExtractor g, int mx, int my, float partial) {
            int x = getX(), y = getY();
            if (preview) {
                g.fill(x + 1, y + 1, x + getWidth() - 1, y + getHeight() - 1, 0xAE000000 | ramp.color(Pixels.BRIGHT));
                int pupil = x + (isLeft ? 17 : 6);
                g.fill(pupil, y + 2, pupil + 9, y + 14, 0xAE000000 | ramp.color(Pixels.HOT));
            } else {
                g.outline(x - 1, y - 1, getWidth() + 2, getHeight() + 2, 0xDC24212A);
                g.outline(x, y, getWidth(), getHeight(), isHoveredOrFocused() ? -1 : ramp.opaque(Pixels.PINK));
                if (isHovered()) g.requestCursor(CursorTypes.RESIZE_ALL);
            }
        }

        @Override protected void updateWidgetNarration(NarrationElementOutput output) {
            output.add(NarratedElementType.TITLE, Component.translatable("wardrobe.scarlet.eye_position", getMessage(),
                    draft.x(isLeft) + 1, draft.y(isLeft) + 1));
            output.add(NarratedElementType.USAGE, Component.translatable("wardrobe.scarlet.move_eye"));
        }
    }

    private final class PreviewButton extends Button.Plain {
        PreviewButton(int x, int y) {
            super(x, y, 110, 20, Component.translatable("wardrobe.scarlet.preview_eyes"), b -> preview = true, DEFAULT_NARRATION);
        }

        @Override public void onRelease(MouseButtonEvent event) { preview = false; }

        @Override public boolean keyReleased(KeyEvent event) {
            if (!event.isSelection()) return super.keyReleased(event);
            preview = false;
            return true;
        }

        @Override public void setFocused(boolean focused) {
            super.setFocused(focused);
            if (!focused) preview = false;
        }
    }
}
