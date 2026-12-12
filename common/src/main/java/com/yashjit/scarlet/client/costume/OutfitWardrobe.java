package com.yashjit.scarlet.client.costume;

import net.minecraft.util.StringRepresentable;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Checkbox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

abstract class OutfitWardrobe<T extends Enum<T> & StringRepresentable> extends Screen {
    private final String prefix;
    private final int accent;
    private T selected;
    private boolean hair;
    private final @Nullable EyeGlowOption eyes;

    OutfitWardrobe(String prefix, int accent, T outfit, boolean hair, @Nullable EyeGlowOption eyes) {
        super(Component.translatable(prefix + ".wardrobe"));
        this.prefix = prefix;
        this.accent = accent;
        this.selected = outfit;
        this.hair = hair;
        this.eyes = eyes;
    }

    abstract void apply(T outfit, boolean hair);
    abstract boolean worn(Player player);
    abstract void preview(AvatarRenderState state, T outfit, boolean hair);

    @Override protected void init() {
        int x = width / 2 - 7, y = height / 2 - 58;
        for (T outfit : outfits()) {
            var label = Component.translatable(prefix + ".outfit." + outfit.getSerializedName());
            Button button = addRenderableWidget(Button.builder(label, b -> {
                selected = outfit;
                apply(selected, hair);
                rebuildWidgets();
            }).bounds(x, y, 136, 20).build());
            button.active = outfit != selected;
            configureButton(outfit, button);
            y += 22;
        }
        if (hasHairOption()) {
            addRenderableWidget(Checkbox.builder(headOptionLabel(), font)
                .pos(x, y + 2).selected(hair).onValueChange((box, checked) -> {
                    hair = checked;
                    apply(selected, hair);
                }).build());
            y += 22;
        }
        if (eyes != null) {
            addRenderableWidget(eyes.checkbox(font, x, y + 2));
            addRenderableWidget(eyes.alignButton(this, x + 136, y + 1));
            y += 22;
        }
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> onClose()).bounds(x, y + 4, 136, 20).build());
    }

    boolean hasHairOption() { return true; }
    Component headOptionLabel() { return Component.translatable(prefix + ".hair"); }
    java.util.List<T> outfits() { return java.util.List.of(selected.getDeclaringClass().getEnumConstants()); }
    void configureButton(T outfit, Button button) {}

    @Override public boolean isPauseScreen() { return false; }

    @Override public void tick() {
        if (minecraft.player == null || !worn(minecraft.player)) onClose();
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partial) {
        int cx = width / 2, cy = height / 2;
        g.fill(cx - 140, cy - 84, cx + 140, cy + (eyes == null ? 86 : 108), 0xF0241921);
        g.fill(cx - 139, cy - 84, cx + 139, cy - 83, accent);
        g.centeredText(font, title, cx, cy - 76, 0xFFFFE8DF);
        if (minecraft.player != null) {
            // Pose a private GUI render state so browsing also works before the first suit-up.
            var player = minecraft.player;
            var state = (AvatarRenderState) minecraft.getEntityRenderDispatcher().getRenderer(player).createRenderState(player, 1);
            preview(state, selected, hair);
            state.chestEquipment = state.legsEquipment = state.feetEquipment = ItemStack.EMPTY;
            state.rightHandItemState.clear();
            state.leftHandItemState.clear();
            state.shadowPieces.clear();
            state.outlineColor = 0;
            float yaw = (float) Math.atan((cx - 73 - mouseX) / 55f);
            state.bodyRot = 180 + 22 * yaw;
            state.yRot = 9 * yaw;
            state.xRot = 0;
            float height = state.boundingBoxHeight / state.scale;
            state.scale = 1;
            var tilt = new Quaternionf().rotateX(-0.06f);
            g.entity(state, 63, new Vector3f(0, height / 2 + 0.035f, 0),
                    new Quaternionf().rotateZ((float)Math.PI).mul(tilt), tilt,
                    cx - 137, cy - 61, cx - 12, cy + 81);
        }
        super.extractRenderState(g, mouseX, mouseY, partial);
    }
}
