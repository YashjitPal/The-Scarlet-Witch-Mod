package com.yashjit.scarlet.client.magic;

import com.yashjit.scarlet.Scarlet;
import com.yashjit.scarlet.client.ScarletKeyMappings;
import com.yashjit.scarlet.network.VisionPowerPayload;
import com.yashjit.scarlet.platform.Services;
import com.yashjit.scarlet.player.VisionAppearance;
import com.yashjit.scarlet.player.VisionAppearance.Outfit;
import com.yashjit.scarlet.player.VisionForm;
import com.yashjit.scarlet.player.VisionPower;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;

public final class VisionPanel {
    private static final VisionPower[] MODULES = VisionPower.values();
    private static final float RADIUS = 54, DEAD_ZONE = 10;
    private static final double SECTOR = Math.PI * 2 / MODULES.length;
    private static final Identifier DIAL = Scarlet.id("vision/dial"), FOCUS = Scarlet.id("vision/focus"),
            ACTIVE = Scarlet.id("vision/active"), STONE = Scarlet.id("vision/stone"),
            OPTIC = Scarlet.id("vision/optic"), CHIP = Scarlet.id("vision/chip"),
            SYNTH = Scarlet.id("vision/synthezoid"), STATION = Scarlet.id("vision/station"),
            LIT_STATION = Scarlet.id("vision/station_lit");
    private static final Identifier[] ICONS = java.util.Arrays.stream(MODULES)
            .map(power -> Scarlet.id("vision/" + power.id)).toArray(Identifier[]::new);
    private static @Nullable Outfit open;
    private static @Nullable LocalPlayer wearer;
    private static float x, y;
    private static int openedAt;

    private VisionPanel() {}

    public static void tick(Minecraft mc) {
        var player = mc.player;
        var form = player == null ? null : VisionForm.worn(player);
        var outfit = form == null ? null : VisionAppearance.of(player, form).outfit();
        if (open != null && (outfit != open || player != wearer || mc.gui.screen() != null || !player.isAlive())) {
            open = null;
            wearer = null;
        }
        if (outfit == null || mc.gui.screen() != null || !player.isAlive()) return;
        if (ScarletKeyMappings.SPELL_WHEEL.isDown()) {
            if (open == null) {
                open = outfit;
                wearer = player;
                x = y = 0;
                openedAt = player.tickCount;
                player.playSound(SoundEvents.NOTE_BLOCK_BIT.value(), 0.32F, 1.55F);
            }
        } else if (open != null) {
            var power = hovered();
            if (power != null) {
                Services.NETWORK.sendToServer(new VisionPowerPayload(outfit, power, false));
                player.playSound(SoundEvents.NOTE_BLOCK_BIT.value(), 0.28F, 1.9F);
            }
            open = null;
            wearer = null;
        }
    }

    public static boolean move(double dx, double dy) {
        if (open == null) return false;
        float scale = 0.6F / Math.max(1, Minecraft.getInstance().getWindow().getGuiScale());
        x += (float) dx * scale;
        y += (float) dy * scale;
        float length = (float) Math.hypot(x, y);
        if (length > RADIUS) {
            x *= RADIUS / length;
            y *= RADIUS / length;
        }
        return true;
    }

    private static @Nullable VisionPower hovered() {
        if (Math.hypot(x, y) <= DEAD_ZONE) return null;
        int sector = (int) Math.round(Math.atan2(x, -y) / SECTOR);
        return MODULES[Math.floorMod(sector, MODULES.length)];
    }

    public static boolean use(Minecraft mc) {
        var p = mc.player;
        if (open != null) return true;
        if (p == null || !p.getMainHandItem().isEmpty() || !p.getOffhandItem().isEmpty()) return false;
        var form = VisionForm.worn(p);
        if (form == null) return false;
        Services.NETWORK.sendToServer(new VisionPowerPayload(VisionAppearance.of(p, form).outfit(), VisionPower.armed(p), true));
        return true;
    }

    public static void render(GuiGraphicsExtractor g, Minecraft mc) {
        if (open == null) {
            com.yashjit.scarlet.client.fx.VisionFx.optics(g, mc);
            return;
        }
        var player = mc.player;
        if (player == null || player != wearer) return;
        int accent = 0xFF000000 | open.color;
        var hover = hovered();
        var armed = VisionPower.armed(player);
        float age = player.tickCount - openedAt + mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        float progress = Mth.clamp(age / 4F, 0F, 1F);
        int centerY = g.guiHeight() / 2 - 10;
        float verticalFit = Math.min((centerY - 4F) / 111F, (g.guiHeight() - 48F - centerY) / 114F);
        float fit = Math.min(1F, Math.min(verticalFit, (g.guiWidth() - 8F) / 208F));
        int shade = Math.round(118 * progress);
        g.fill(0, 0, g.guiWidth(), g.guiHeight(), shade << 24 | 0x08121B);
        var pose = g.pose();
        pose.pushMatrix();
        pose.translate(g.guiWidth() / 2, centerY);
        pose.scale(fit * (1F - .12F * (1F - progress) * (1F - progress)));
        MagicHud.sprite(g, DIAL, 0, 0, 200, -1);
        for (int i = 0; i < MODULES.length; i++) {
            VisionPower power = MODULES[i];
            float angle = (float)(i * SECTOR);
            boolean active = power == armed
                    || power == VisionPower.GUARD && com.yashjit.scarlet.client.fx.VisionFx.visiblePulse(player,com.yashjit.scarlet.network.VisionPulsePayload.Kind.GUARD)
                    || power == VisionPower.MINDSPACE && player.level().dimension() == com.yashjit.scarlet.player.Mindspace.LEVEL;
            pose.pushMatrix();
            pose.rotate(angle);
            boolean selected = power == hover;
            if (selected) {
                MagicHud.sprite(g, FOCUS, 0, 0, 200, accent);
                float pulse = (age % 17) / 17F;
                MagicHud.bead(g, 0, -39 - 9 * pulse, 1.8F, accent);
            }
            pose.popMatrix();
            float distance = 71 - 5 * (1 - progress);
            int px = Math.round(Mth.sin(angle) * distance);
            int py = -Math.round(Mth.cos(angle) * distance);
            MagicHud.sprite(g, selected ? LIT_STATION : STATION, px, py, selected ? 41 : 38, -1);
            if (active) MagicHud.sprite(g, ACTIVE, px, py, selected ? 41 : 38, accent);
            MagicHud.sprite(g, ICONS[i], px, py - 1, selected ? 25 : 23,
                    selected || active ? accent : 0xFFF4FAFC);
            label(g, mc, Component.translatable("vision.power." + power.id), px, py + 16, .91F, 55,
                    selected ? 0xFFFFF9E9 : 0xFFE5EBE8);
        }
        var core = switch (open) {
            case WHITE -> OPTIC;
            case QUEST -> CHIP;
            case SYNTHEZOID -> SYNTH;
            default -> STONE;
        };
        MagicHud.sprite(g, core, 0, -6, 57, -1);
        label(g, mc, Component.translatable("vision.profile." + open.id), 0, 19, .9F, 50, accent);
        label(g, mc, Component.translatable(hover == null ? "vision.passives" : "vision.tip." + hover.id),
                0, 103, .95F, 196, 0xFFF1F5F1);
        label(g, mc, Component.translatable("vision.stats", open.bonusHealth / 2, open.strength, open.repairTicks / 20.0),
                0, -107, .8F, 196, 0xFFD6E1DB);
        pose.popMatrix();
    }

    private static void label(GuiGraphicsExtractor g, Minecraft mc, Component text, int x, int y,
                              float scale, int maxWidth, int color) {
        var pose = g.pose();
        pose.pushMatrix();
        pose.translate(x, y);
        pose.scale(Math.min(scale, (float)maxWidth / Math.max(1, mc.font.width(text))));
        g.centeredText(mc.font, text, 0, 0, color);
        pose.popMatrix();
    }
}
