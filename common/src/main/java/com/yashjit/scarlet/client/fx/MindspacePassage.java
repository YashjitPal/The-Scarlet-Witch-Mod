package com.yashjit.scarlet.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.yashjit.scarlet.network.MindspaceEntryPayload;
import com.yashjit.scarlet.platform.Services;
import com.yashjit.scarlet.player.Mindspace;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** One continuous presentation across two ClientLevels and vanilla's terrain-loading screen. */
public final class MindspacePassage extends Screen {
    public record Shot(Vec3 position, float yaw, float pitch) {}
    private static final double COVERED = 3.50, REVEAL = 1.85;
    private static @Nullable MindspacePassage current;
    private final MindspaceEntryPayload entry;
    private final ClientLevel origin;
    private final MindspaceCircuit circuit;
    private final MindspaceScenery scenery = new MindspaceScenery();
    private long previousFrame = Util.getMillis();
    private double age, revealAt = -1;
    private boolean covered, sent, resonated;
    private Vec3 core = Vec3.ZERO;

    private MindspacePassage(MindspaceEntryPayload entry, ClientLevel origin) {
        super(Component.translatable("mindspace.passage"));
        this.entry = entry;
        this.origin = origin;
        circuit = new MindspaceCircuit(entry.outfit(), entry.blank());
    }

    public static void receive(MindspaceEntryPayload entry) {
        var mc = Minecraft.getInstance();
        if (entry.cancelled()) {
            if (current != null && current.entry.ticket() == entry.ticket()) current.finish(mc);
            return;
        }
        if (mc.player == null || mc.level == null || mc.level.dimension() == Mindspace.LEVEL) return;
        if (current != null) current.finish(mc);
        current = new MindspacePassage(entry, mc.level);
        mc.gui.setScreen(current);
        sound(SoundEvents.BEACON_POWER_SELECT, 0.68F, 0.38F);
    }

    public static boolean active() { return current != null; }
    public static void submitFace(PoseStack stack, SubmitNodeCollector collector, PlayerModel model, Player player, boolean mask) {
        var film = current;
        if (film == null || player.level() != film.origin || film.age <= 0.25 || film.age >= COVERED) return;
        MindspaceFace.submit(stack, collector, model, film.entry.outfit(), mask, film.age);
    }
    public static double elapsed() { return current == null ? -1 : current.age; }
    public static double revealTime() {
        return current == null || current.revealAt < 0 ? -1 : current.age - current.revealAt;
    }

    public static void renderScenery(RenderTarget world) {
        var film = current;
        if (film != null && film.revealAt >= 0 && loading()) {
            film.scenery.render(world, (float)Math.clamp(revealTime()/REVEAL, 0, 1), film.entry.outfit().color);
        }
    }

    public static boolean loading() {
        var level = Minecraft.getInstance().level;
        return current != null && current.sent && level != null && level.dimension() == Mindspace.LEVEL;
    }

    public static void update(Minecraft mc) {
        var film = current;
        if (film == null) return;
        var screen = mc.gui.screen();
        if (mc.level == null || mc.player == null || !mc.player.isAlive() ||
                mc.level != film.origin && !loading() || screen != null && screen != film &&
                !(screen instanceof LevelLoadingScreen && loading())) {
            if (mc.getConnection() != null && mc.level == film.origin) film.reply(false);
            film.finish(mc);
            return;
        }
        if (!film.resonated && film.age >= 2.2) {
            sound(SoundEvents.AMETHYST_BLOCK_RESONATE, 1.35F, 0.63F);
            film.resonated = true;
        }
        if (film.covered && !film.sent) {
            film.sent = true;
            film.reply(true);
            sound(SoundEvents.BEACON_ACTIVATE, 0.72F, 0.62F);
        }
        if (loading() && screen == null) mc.gui.setScreen(film);
        if (loading() && mc.gui.screen() == film && film.age >= COVERED + 1.45 && film.revealAt < 0) {
            film.revealAt = film.age;
            sound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.86F, 0.62F);
        }
        if (revealTime() >= REVEAL) film.finish(mc);
    }

    private void finish(Minecraft mc) {
        current = null;
        circuit.close();
        scenery.close();
        if (mc.gui.screen() == this && mc.level != null && mc.player != null) mc.gui.setScreen(null);
    }

    private void reply(boolean proceed) {
        Services.NETWORK.sendToServer(new MindspaceEntryPayload.Reply(entry.ticket(), proceed));
    }

    @Override public void onClose() {
        // Escape advances the camera into the tunnel. Travel still waits for the real destination.
        if (revealAt >= 0) finish(minecraft);
        else age = Math.max(age, COVERED);
    }
    @Override public boolean isPauseScreen() { return false; }
    @Override public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float partial) {}
    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float partial) { draw(g); }

    public static @Nullable Shot shot(Entity cameraEntity, float partial) {
        var film = current;
        var mc = Minecraft.getInstance();
        if (film == null || mc.level != film.origin || cameraEntity != mc.player || mc.player == null) return null;
        var player = mc.player;
        float yaw = Mth.rotLerp(partial, player.yHeadRotO, player.yHeadRot);
        float pitch = player.getXRot(partial);
        Vec3 front = Vec3.directionFromRotation(pitch, yaw);
        Vec3 up = Vec3.directionFromRotation(pitch - 90, yaw);
        Vec3 side = Vec3.directionFromRotation(0, yaw + 90);
        var eye = player.getEyePosition(partial);
        double scale = player.getScale();
        var pivot = eye.add(0, -0.21 * scale, 0);
        film.core = pivot.add(up.scale(0.325 * scale)).add(front.scale(0.266 * scale));
        double t = smooth(film.age / 3.24);
        var target = eye.add(0, -0.58 * scale, 0).lerp(film.core, smooth(film.age / 2.28));
        double distance = (0.12 + 3.15 * Math.pow(1 - t, 1.12)) * scale;
        var camera = film.core.add(front.scale(distance)).add(side.scale((1-t)*(1-t)*1.16*scale))
                .add(up.scale((1-t)*(-0.23)*scale));
        var hit = mc.level.clip(new ClipContext(film.core, camera, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, player));
        if (hit.getType() != HitResult.Type.MISS) {
            double room = Math.max(0.065, film.core.distanceTo(hit.getLocation()) - 0.12);
            camera = film.core.add(camera.subtract(film.core).normalize().scale(room));
        }
        var look = target.subtract(camera);
        return new Shot(camera, (float)Math.toDegrees(Math.atan2(-look.x,look.z)),
                (float)-Math.toDegrees(Math.atan2(look.y,look.horizontalDistance())));
    }

    public static void draw(GuiGraphicsExtractor g) {
        var film = current;
        if (film == null) return;
        long now = Util.getMillis();
        // Cap dropped frames so a heavy chunk upload can't jump over the forehead or the reveal.
        film.age += Math.clamp((now - film.previousFrame) / 1000.0, 0, 0.10);
        film.previousFrame = now;
        var mc = Minecraft.getInstance();
        double cx = 0.5, cy = 0.5, distance = 0.12;
        if (film.age < COVERED) {
            var projected = mc.gameRenderer.projectPointToScreen(film.core);
            cx = (1 + projected.x) / 2;
            cy = (1 - projected.y) / 2;
            distance = Math.max(0.09, film.core.distanceTo(mc.gameRenderer.mainCamera().position()));
        }
        film.circuit.draw(g, film.age, cx, cy, distance, Math.clamp(revealTime()/REVEAL, 0, 1), COVERED);
        if (film.age >= COVERED) film.covered = true;
    }

    private static void sound(SoundEvent event, float pitch, float volume) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(event, pitch, volume));
    }
    static double smooth(double value) {
        double t = Math.clamp(value, 0, 1);
        return t * t * (3 - 2*t);
    }
}
