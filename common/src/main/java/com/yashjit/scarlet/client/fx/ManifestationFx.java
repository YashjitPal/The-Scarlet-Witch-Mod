package com.yashjit.scarlet.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.yashjit.scarlet.client.anim.Ease;
import com.yashjit.scarlet.client.costume.CostumeView;
import com.yashjit.scarlet.client.hex.HexClient;
import com.yashjit.scarlet.client.magic.MagicVisuals;
import com.yashjit.scarlet.client.render.Glow;
import com.yashjit.scarlet.client.render.GlowPass;
import com.yashjit.scarlet.client.render.PixelSprite;
import com.yashjit.scarlet.client.render.Pixels;
import com.yashjit.scarlet.client.render.ScarletRenderTypes;
import com.yashjit.scarlet.config.ScarletClientConfig;
import com.yashjit.scarlet.config.EyeAlignment;
import com.yashjit.scarlet.client.entity.ClientDreamBody;
import com.yashjit.scarlet.crown.CrownItem;
import com.yashjit.scarlet.magic.Magic;
import com.yashjit.scarlet.magic.Spell;
import com.yashjit.scarlet.magic.WiccanSpells;
import com.yashjit.scarlet.player.AgathaForm;
import com.yashjit.scarlet.player.GlowingEyes;
import com.yashjit.scarlet.crown.CrownStyle;
import net.minecraft.world.entity.LivingEntity;
import com.google.common.collect.MapMaker;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public final class ManifestationFx {
    private static final Vector3f X = new Vector3f(1, 0, 0), Z = new Vector3f(0, 0, 1);
    private record Wardrobe(AgathaForm form, long changed) {}
    private static final Map<Player, Wardrobe> AGATHA = new MapMaker().weakKeys().makeMap();
    private static final Map<Player, Long> SOUNDED = new MapMaker().weakKeys().makeMap();
    private static float storm;
    private static Vec3 stormCenter = Vec3.ZERO;
    private static boolean blueStorm;
    private ManifestationFx() {}

    public static float storm() { return storm; }
    public static Vec3 stormCenter() { return stormCenter; }
    public static float signedStorm() { return blueStorm ? storm : -storm; }

    private static long eventStart(Player p) {
        if (CrownItem.isWiccan(p)) {
            return Magic.state(p).readyAt(Spell.DEMIURGE) - Spell.DEMIURGE.cooldown();
        }
        return HexClient.castAt(p);
    }

    public static void tick(Minecraft mc) {
        if (mc.level == null) { storm = 0; AGATHA.clear(); SOUNDED.clear(); return; }
        if (mc.isPaused()) return;
        long now = mc.level.getGameTime();
        Vec3 camera = mc.gameRenderer.mainCamera().position();
        float strength = 0;
        for (Player p : mc.level.players()) {
            if (p.isInvisible() || p.distanceToSqr(camera) > 72 * 72) continue;
            if (AgathaForm.worn(p)) {
                Wardrobe previous = AGATHA.get(p);
                AgathaForm form = AgathaForm.of(p);
                if (previous == null || previous.form != form) {
                    AGATHA.put(p, new Wardrobe(form, previous == null ? now - 40 : now));
                }
            } else AGATHA.remove(p);
            if (!CrownItem.isWearingCrown(p)) continue;
            long start = eventStart(p);
            long age = now - start;
            if (start < 0 || age < 0 || age >= HexClient.CAST_EFFECT_TICKS || (!WiccanSpells.ascended(p) && CrownItem.isWiccan(p))) continue;
            float local = (float)Math.max(0, 1 - p.distanceToSqr(camera) / (48 * 48));
            float intensity = local * Ease.pulse(age / (float) HexClient.CAST_EFFECT_TICKS, 0, 1);
            if (intensity > strength) {
                strength = intensity;
                stormCenter = p.position().add(0, 1, 0);
                blueStorm = CrownItem.isWiccan(p);
            }
            if (age < 6 && !Long.valueOf(start).equals(SOUNDED.get(p))) {
                SOUNDED.put(p, start);
                mc.level.playLocalSound(p.getX(), p.getY(), p.getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS,
                        0.75F, CrownItem.isWiccan(p) ? 1.45F : 0.65F, false);
                mc.level.playLocalSound(p.getX(), p.getY(), p.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS,
                        0.85F, CrownItem.isWiccan(p) ? 1.7F : 0.82F, false);
            }
        }
        storm = ScarletClientConfig.get().reduceScreenEffects ? 0 : strength;
    }

    public static void submit(SubmitNodeCollector collector, PoseStack stack) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        double now = mc.level.getGameTime() + partial;
        Vec3 camera = mc.gameRenderer.mainCamera().position();
        for (Player p : mc.level.players()) {
            if (p.isInvisible() || p.distanceToSqr(camera) > 64 * 64) continue;
            CostumeView view = CostumeView.of(p, partial);
            boolean billy = CrownItem.isWiccan(p);
            boolean agatha = AgathaForm.worn(p);
            Wardrobe wardrobe = agatha ? AGATHA.get(p) : null;
            float phase = view != null && view.transforming() ? view.progress() : -1;
            if (wardrobe != null && now - wardrobe.changed < 27 && !ScarletClientConfig.get().instantTransformations)
                phase = Ease.inOutCubic((float)(now - wardrobe.changed) / 27);
            long start = eventStart(p);
            float age = (float)(now - start);
            boolean event = start >= 0 && CrownItem.isWearingCrown(p) && (!billy || WiccanSpells.ascended(p)) && age >= 0 && age < 48;
            boolean idle = (billy && view != null && view.suited()) || (agatha && AgathaForm.of(p) == AgathaForm.FINALE);
            if (phase < 0 && !idle && !event) continue;
            Vector3f foot = p.getPosition(partial).subtract(camera).toVector3f();
            float t = p.tickCount + partial;
            float front = phase;
            boolean own = ScarletFx.isFirstPersonViewOf(p);
            Pixels.Ramp ramp = Pixels.Ramp.ofCaster(p);
            GlowPass.submitPixels(collector, stack, (pose, buffer) -> {
                PixelSprite s = PixelSprite.inWorld(pose, foot.x, foot.y + 0.65F, foot.z);
                if (front >= 0) {
                    Vector3f c = new Vector3f(foot).add(0, 0.10F + front * 1.83F, 0);
                    if (!agatha)
                        HexSigil.draw(s, c, X, Z, 0.56F + 0.08F * Mth.sin(front * Mth.PI), t, 0.83F, 1, ramp);
                    for (int i = 0; i < 6; i++) {
                        float a = t * 0.19F + i * Mth.PI / 3;
                        Vector3f stitch = new Vector3f(c).add(0.46F * Mth.cos(a), -0.16F, 0.46F * Mth.sin(a));
                        if (agatha) {
                            AgathaFx.moth(s, stitch, 0.14F + 0.10F * Mth.sin(front * Mth.PI),
                                    t * 0.57F + i, 0.9F * Mth.sin(front * Mth.PI));
                        }
                        s.line(stitch, new Vector3f(stitch).add(0.06F * Mth.sin(a), 0.32F, -0.06F * Mth.cos(a)),
                                ramp.opaque(Pixels.PINK), 2, 1);
                    }
                }
                if (idle && !own) {
                    for (int i = 0; i < 3; i++) {
                        float rise = ((t + 19 * i) % 57) / 57F;
                        float a = t * 0.037F + i * 2.1F;
                        Vector3f c = new Vector3f(foot).add(0.48F * Mth.cos(a), 0.34F + rise * 1.5F, 0.48F * Mth.sin(a));
                        if (agatha) {
                            if (i < 2) AgathaFx.moth(s, c, 0.13F, t * 0.34F + i, 0.60F * Mth.sin(rise * Mth.PI));
                        } else HexSigil.rune(s, c, s.right(), s.up(), 0.068F + rise * 0.025F, i, ramp, 0.65F * Mth.sin(rise * Mth.PI));
                    }
                }
                if (event) {
                    float progress = age / 48F;
                    float fade = Ease.pulse(progress, 0, 1);
                    Vector3f c = new Vector3f(foot).add(0, 0.10F, 0);
                    HexSigil.draw(s, c, X, Z, 0.80F + 4.2F * Ease.outCubic(progress), t * 0.35F, fade, 2, ramp);
                    for (int i = 0; i < 6; i++) {
                        float a = i * Mth.PI / 3 + progress;
                        float radius = 2.7F - progress;
                        Vector3f point = new Vector3f(c).add(radius * Mth.cos(a), 0, radius * Mth.sin(a));
                        Vector3f bend = new Vector3f(point).add(0.24F * Mth.cos(a + 1), 1.3F * fade, 0.24F * Mth.sin(a + 1));
                        s.line(point, bend, Glow.withAlpha(ramp.color(Pixels.BRIGHT), fade * 0.65F), 2, 1);
                        s.line(bend, new Vector3f(bend).add(-0.31F, 0.75F * fade, 0.16F), Glow.withAlpha(ramp.color(Pixels.PINK), fade * 0.55F), 2, 1);
                    }
                }
                s.draw(buffer);
            });
        }
    }

    public static void face(PoseStack stack, SubmitNodeCollector collector, PlayerModel model, LivingEntity wearer, float partial) {
        var focus = GlowingEyes.focus(wearer);
        CrownStyle style = CrownItem.wornStyle(wearer);
        if (wearer.isSpectator() || (focus.isEmpty() && style != CrownStyle.WARLOCK)) return;
        Player player = wearer instanceof Player p ? p : null;
        boolean divine = player != null && WiccanSpells.ascended(player);
        CostumeView view = player != null && style != null ? CostumeView.of(player, partial) : null;
        boolean crown = view != null && view.suited() && view.progress() >= 0.84F;
        float spellLight = player == null ? 0 : MagicVisuals.casting(player, partial);
        if (divine || (view != null && view.transforming())) spellLight = Math.max(spellLight, 0.82F);
        float light = style == CrownStyle.WARLOCK ? spellLight : GlowingEyes.enabled(focus) ? Math.max(0.68F, spellLight) : 0;
        if (!crown && light <= 0.04F) return;
        Pixels.Ramp ramp = style == null ? Pixels.Ramp.AGATHA : Pixels.Ramp.of(style);
        float time = wearer.tickCount + partial;
        stack.pushPose();
        model.root().translateAndRotate(stack);
        model.head.translateAndRotate(stack);
        // Submit with the entity so the wardrobe portrait and the world use the same eye geometry.
        if (light > 0.04F) {
            EyeAlignment alignment = style == CrownStyle.WARLOCK ? EyeAlignment.DEFAULT : localAlignment(wearer);
            collector.submitCustomGeometry(stack, ScarletRenderTypes.pixel(), (pose, b) -> {
                for (int side = -1; side <= 1; side += 2) {
                    float x = (alignment.x(side < 0) - 3f) / 16f;
                    float y = (alignment.y(side < 0) - 7.5f) / 16f, z = -4.055F / 16F;
                    facePixel(b, pose, x, y, z, 0.059F, 0.029F, Glow.withAlpha(ramp.color(Pixels.BRIGHT), light));
                    facePixel(b, pose, x - side * 0.022F, y, z - 0.001F, 0.018F, 0.025F, Glow.withAlpha(ramp.color(Pixels.HOT), light));
                }
            });
        }
        if (crown) {
            GlowPass.submitPixels(collector, stack, (pose, b) -> {
                for (int side = -1; side <= 1; side += 2) {
                    float phase = (time * 0.028F + (side > 0 ? 0.5F : 0)) % 1;
                    float x = side * (0.16F + 0.09F * phase), y = -0.48F - 0.16F * phase;
                    float glow = Mth.sin(phase * Mth.PI);
                    facePixel(b, pose, x, y, -0.284F, 0.014F, divine ? 0.033F : 0.018F, Glow.withAlpha(ramp.color(Pixels.PINK), glow));
                    if (divine) facePixel(b, pose, x, y, -0.285F, 0.038F, 0.011F, Glow.withAlpha(ramp.color(Pixels.HOT), glow));
                }
            });
        }
        stack.popPose();
    }

    private static EyeAlignment localAlignment(LivingEntity wearer) {
        var local = Minecraft.getInstance().player;
        if (local != null) {
            if (wearer == local) return ScarletClientConfig.get().eyeAlignment(local.getSkin().body().texturePath());
            if (wearer instanceof ClientDreamBody body && body.getProfile().partialProfile().id().equals(local.getUUID()))
                return ScarletClientConfig.get().eyeAlignment(body.getSkin().body().texturePath());
        }
        return EyeAlignment.DEFAULT;
    }

    private static void facePixel(com.mojang.blaze3d.vertex.VertexConsumer b, PoseStack.Pose pose, float x, float y,
                                  float z, float w, float h, int color) {
        b.addVertex(pose, x-w, y-h, z).setColor(color);
        b.addVertex(pose, x+w, y-h, z).setColor(color);
        b.addVertex(pose, x+w, y+h, z).setColor(color);
        b.addVertex(pose, x-w, y+h, z).setColor(color);
    }
}
