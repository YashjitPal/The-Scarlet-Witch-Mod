package com.yashjit.scarlet.client;

import com.yashjit.scarlet.Scarlet;
import com.yashjit.scarlet.client.config.SettingsScreen;
import com.yashjit.scarlet.client.costume.CostumeLayer;
import com.yashjit.scarlet.client.costume.CostumeModels;
import com.yashjit.scarlet.client.costume.WandaWardrobe;
import com.yashjit.scarlet.client.costume.SpeedWardrobe;
import com.yashjit.scarlet.client.costume.VisionWardrobe;
import com.yashjit.scarlet.player.VisionForm;
import com.yashjit.scarlet.client.costume.WiccanWardrobe;
import com.yashjit.scarlet.player.SpeedAppearance;
import com.yashjit.scarlet.player.WandaAppearance;
import com.yashjit.scarlet.client.darkhold.CorruptionClient;
import com.yashjit.scarlet.client.darkhold.DreamwalkClient;
import com.yashjit.scarlet.client.dev.Showcase;
import com.yashjit.scarlet.client.entity.CarEngine;
import com.yashjit.scarlet.client.entity.ChaosBoltRenderer;
import com.yashjit.scarlet.client.entity.ClientDreamBody;
import com.yashjit.scarlet.client.fx.BoltFx;
import com.yashjit.scarlet.client.fx.CastFx;
import com.yashjit.scarlet.client.fx.DreamFx;
import com.yashjit.scarlet.client.fx.LevitationFx;
import com.yashjit.scarlet.client.fx.MindControlFx;
import com.yashjit.scarlet.client.fx.MistFx;
import com.yashjit.scarlet.client.fx.RoadMoonlight;
import com.yashjit.scarlet.client.fx.PaintFx;
import com.yashjit.scarlet.client.fx.RewriteFx;
import com.yashjit.scarlet.client.fx.RuneFx;
import com.yashjit.scarlet.client.fx.ScarletFx;
import com.yashjit.scarlet.client.fx.ShieldFx;
import com.yashjit.scarlet.client.fx.ShockwaveFx;
import com.yashjit.scarlet.client.fx.TearFx;
import com.yashjit.scarlet.client.fx.TelekinesisFx;
import com.yashjit.scarlet.client.fx.SiphonSound;
import com.yashjit.scarlet.client.fx.SlipFx;
import com.yashjit.scarlet.client.fx.TownFx;
import com.yashjit.scarlet.client.fx.TransformationFx;
import com.yashjit.scarlet.client.hex.Ejections;
import com.yashjit.scarlet.client.hex.Founding;
import com.yashjit.scarlet.client.hex.HexClient;
import com.yashjit.scarlet.client.hex.HexClock;
import com.yashjit.scarlet.client.hex.HexScreen;
import com.yashjit.scarlet.client.hex.HexSkyClient;
import com.yashjit.scarlet.client.hex.HomePlacement;
import com.yashjit.scarlet.client.hex.ShowrunnerScreen;
import com.yashjit.scarlet.client.hex.LaughTrack;
import com.yashjit.scarlet.client.hex.OutfitLayer;
import com.yashjit.scarlet.client.hex.Outfits;
import com.yashjit.scarlet.client.hex.ResidentsClient;
import com.yashjit.scarlet.client.hex.RewindClient;
import com.yashjit.scarlet.client.hex.TitleCard;
import com.yashjit.scarlet.client.hex.Remnants;
import com.yashjit.scarlet.client.hex.TownSlips;
import com.yashjit.scarlet.client.magic.CastInput;
import com.yashjit.scarlet.client.magic.Hands;
import com.yashjit.scarlet.client.magic.MagicHud;
import com.yashjit.scarlet.client.magic.MagicLayer;
import com.yashjit.scarlet.client.magic.MindControlClient;
import com.yashjit.scarlet.client.magic.SpellWheel;
import com.yashjit.scarlet.client.magic.TelekinesisClient;
import com.yashjit.scarlet.client.platform.ClientPlatform;
import com.yashjit.scarlet.client.platform.ClientServices;
import com.yashjit.scarlet.client.render.ScarletRenderTypes;
import com.yashjit.scarlet.config.ScarletClientConfig;
import com.yashjit.scarlet.darkhold.DarkholdItem;
import com.yashjit.scarlet.network.ChaosImpactPayload;
import com.yashjit.scarlet.network.DreamOptionsPayload;
import com.yashjit.scarlet.network.DreamStatePayload;
import com.yashjit.scarlet.network.EjectPayload;
import com.yashjit.scarlet.network.GesturePayload;
import com.yashjit.scarlet.network.HexRipplePayload;
import com.yashjit.scarlet.network.HexSyncPayload;
import com.yashjit.scarlet.network.HoldPayload;
import com.yashjit.scarlet.network.MagicEventPayload;
import com.yashjit.scarlet.network.PaintPayload;
import com.yashjit.scarlet.network.PossessPayload;
import com.yashjit.scarlet.network.PuppetPayload;
import com.yashjit.scarlet.network.ResidentsPayload;
import com.yashjit.scarlet.network.RewritePayload;
import com.yashjit.scarlet.network.RunePayload;
import com.yashjit.scarlet.network.ToggleSuitPayload;
import com.yashjit.scarlet.network.TownBuildPayload;
import com.yashjit.scarlet.network.TownCutPayload;
import com.yashjit.scarlet.network.RemnantBlocksPayload;
import com.yashjit.scarlet.network.TownFormPayload;
import com.yashjit.scarlet.network.TownUnformPayload;
import com.yashjit.scarlet.network.TownGlitchPayload;
import com.yashjit.scarlet.platform.Services;
import com.yashjit.scarlet.entity.ChaosBolt;
import com.yashjit.scarlet.registry.ScarletEntities;
import com.yashjit.scarlet.client.hex.RadioMusic;
import com.yashjit.scarlet.client.hex.TelevisionAudio;
import com.yashjit.scarlet.client.hex.EraAudio;
import com.yashjit.scarlet.client.entity.ParkedCarRenderer;
import com.yashjit.scarlet.client.entity.ClockRenderer;
import com.yashjit.scarlet.client.entity.StoveRenderer;
import com.yashjit.scarlet.registry.ScarletBlockEntities;
import com.yashjit.scarlet.decor.RadioSounds;
import com.yashjit.scarlet.decor.ScreenSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.client.multiplayer.ClientLevel;
import org.jspecify.annotations.Nullable;

/**
 * Client-side entry point. Only reachable from each loader's client initializer.
 */
public final class ScarletClient {

    private static @Nullable ClientLevel warmedFor;

    private ScarletClient() {
    }

    public static void init() {
        ScarletClientConfig.load();
        ClientPlatform platform = ClientServices.PLATFORM;
        CostumeModels.register(platform);
        platform.registerAvatarLayer(OutfitLayer::new);
        platform.registerAvatarLayer(CostumeLayer::new);
        platform.registerAvatarLayer(MagicLayer::new);
        platform.registerEntityRenderer(ScarletEntities.CHAOS_BOLT, ChaosBoltRenderer::new);
        ChaosBolt.serverRate = HexClock::rate;
        platform.registerEntityRenderer(ScarletEntities.SEAT, NoopRenderer::new);
        platform.registerEntityRenderer(ScarletEntities.TOWER_LIFT, com.yashjit.scarlet.client.entity.TowerLiftRenderer::new);
        ScarletEntities.STARK_AI.forEach((identity,type) -> platform.registerEntityRenderer(type,
                ctx -> new com.yashjit.scarlet.client.entity.StarkAIRenderer(ctx,identity)));
        platform.registerEntityRenderer(ScarletEntities.ROAD_HATCH, com.yashjit.scarlet.client.entity.RoadHatchRenderer::new);
        platform.registerEntityRenderer(ScarletEntities.PARKED_CAR, ParkedCarRenderer::new);
        platform.registerEntityRenderer(ScarletEntities.DREAM_BODY, ClientDreamBody::renderer);
        platform.registerEntityRenderer(ScarletEntities.WANDERING_WITCH, com.yashjit.scarlet.client.entity.WanderingWitchRenderer::new);
        platform.registerLayerDefinition(com.yashjit.scarlet.client.entity.WundagoreGuardianRenderer.LAYER,
                com.yashjit.scarlet.client.entity.WundagoreGuardianRenderer::layer);
        platform.registerEntityRenderer(ScarletEntities.WUNDAGORE_GUARDIAN, com.yashjit.scarlet.client.entity.WundagoreGuardianRenderer::new);
        platform.registerLayerDefinition(com.yashjit.scarlet.client.entity.WuCurseRenderer.LAYER,
                com.yashjit.scarlet.client.entity.WuCurseRenderer::layer);
        platform.registerEntityRenderer(ScarletEntities.WU_CURSE, com.yashjit.scarlet.client.entity.WuCurseRenderer::new);
        platform.registerLayerDefinition(com.yashjit.scarlet.client.entity.TrialBesomRenderer.LAYER,
                com.yashjit.scarlet.client.entity.TrialBesomRenderer::layer);
        platform.registerEntityRenderer(ScarletEntities.TRIAL_BESOM, com.yashjit.scarlet.client.entity.TrialBesomRenderer::new);
        platform.registerLayerDefinition(com.yashjit.scarlet.client.entity.SalemRenderer.LAYER,
                com.yashjit.scarlet.client.entity.SalemRenderer::habit);
        ScarletEntities.SALEM.values().forEach(type -> platform.registerEntityRenderer(type,
                com.yashjit.scarlet.client.entity.SalemRenderer::new));
        platform.registerBlockEntityRenderer(ScarletBlockEntities.STOVE, StoveRenderer::new);
        platform.registerBlockEntityRenderer(ScarletBlockEntities.WALL_CLOCK, ClockRenderer::new);
        platform.registerBlockEntityRenderer(ScarletBlockEntities.ENGINE_BEARING, com.yashjit.scarlet.client.entity.EngineRenderer::new);
        ClientDreamBody.registerOverride();
        RadioSounds.listen(RadioMusic::heard);
        ScreenSounds.listen(TelevisionAudio::watched);
        DarkholdItem.viewerCorruption = () -> CorruptionClient.corruption(Minecraft.getInstance().player);
        platform.registerClientbound(ChaosImpactPayload.TYPE, BoltFx::impact);
        platform.registerClientbound(com.yashjit.scarlet.network.WitchEffect.TYPE, com.yashjit.scarlet.client.fx.AgathaFx::receive);
        platform.registerClientbound(com.yashjit.scarlet.network.RoadCastPayload.TYPE,com.yashjit.scarlet.client.fx.RoadFx::receive);
        platform.registerClientbound(com.yashjit.scarlet.network.VisionPulsePayload.TYPE, com.yashjit.scarlet.client.fx.VisionFx::receive);
        platform.registerClientbound(com.yashjit.scarlet.network.MindspaceImpactPayload.TYPE,com.yashjit.scarlet.client.fx.MindspaceStorm::receive);
        platform.registerClientbound(com.yashjit.scarlet.network.VisionPhasePayload.TYPE, packet -> {
            var level=Minecraft.getInstance().level;
            if (level!=null && level.getEntity(packet.actor()) instanceof com.yashjit.scarlet.player.VisionPhase.State actor)
                actor.scarlet$setPassage(packet.active() ? packet.min() : null,packet.active() ? packet.max() : null);
        });
        platform.registerClientbound(com.yashjit.scarlet.network.MindspaceEntryPayload.TYPE, com.yashjit.scarlet.client.fx.MindspacePassage::receive);
        platform.registerClientbound(MagicEventPayload.TYPE, payload -> {
            if (com.yashjit.scarlet.client.fx.AgathaFx.shared(payload)) return;
            if (com.yashjit.scarlet.client.fx.WiccanFx.receive(payload)) return;
            ShieldFx.onEvent(payload);
            LevitationFx.onEvent(payload);
            ShockwaveFx.onEvent(payload);
            MistFx.onEvent(payload);
            TelekinesisFx.onEvent(payload);
            RuneFx.onEvent(payload);
            DreamFx.onEvent(payload);
        });
        platform.registerClientbound(DreamOptionsPayload.TYPE, DreamwalkClient::receive);
        platform.registerClientbound(DreamStatePayload.TYPE, DreamwalkClient::receive);
        platform.registerClientbound(RunePayload.TYPE, RuneFx::receive);
        platform.registerClientbound(EjectPayload.TYPE, Ejections::receive);
        platform.registerClientbound(RewritePayload.TYPE, RewriteFx::receive);
        platform.registerClientbound(PaintPayload.TYPE, PaintFx::receive);
        platform.registerClientbound(HoldPayload.TYPE, TelekinesisClient::receive);
        platform.registerClientbound(PossessPayload.TYPE, MindControlClient::receive);
        platform.registerClientbound(PuppetPayload.TYPE, MindControlClient::receive);
        platform.registerClientbound(HexSyncPayload.TYPE, HexClient::receive);
        platform.registerClientbound(HexRipplePayload.TYPE, HexClient::ripple);
        platform.registerClientbound(TownGlitchPayload.TYPE, TownSlips::receive);
        platform.registerClientbound(TownBuildPayload.TYPE, TownFx::onBuild);
        platform.registerClientbound(TownCutPayload.TYPE, TownFx::onCut);
        platform.registerClientbound(TownFormPayload.TYPE, TownFx::onForm);
        platform.registerClientbound(TownUnformPayload.TYPE, TownFx::onUnform);
        platform.registerClientbound(com.yashjit.scarlet.network.RoadPortalPayload.TYPE, com.yashjit.scarlet.client.entity.RoadPortalView::open);
        platform.registerClientbound(com.yashjit.scarlet.network.RoadCoastPayload.TYPE,com.yashjit.scarlet.client.fx.CoastalSky::locate);
        platform.registerClientbound(com.yashjit.scarlet.network.DivinationViewPayload.TYPE,com.yashjit.scarlet.client.fx.DivinationWeather::locate);
        platform.registerClientbound(com.yashjit.scarlet.network.RoadPortalPayload.Chunk.TYPE, com.yashjit.scarlet.client.entity.RoadPortalView::chunk);
        platform.registerClientbound(com.yashjit.scarlet.network.RoadPortalPayload.Cross.TYPE, com.yashjit.scarlet.client.entity.RoadPortalView::cross);
        platform.registerClientbound(com.yashjit.scarlet.network.RoadPortalPayload.Close.TYPE, com.yashjit.scarlet.client.entity.RoadPortalView::forget);
        platform.registerClientbound(com.yashjit.scarlet.network.RoadPortalPayload.Passage.TYPE, com.yashjit.scarlet.client.entity.RoadPortalView::passage);
        platform.registerClientbound(RemnantBlocksPayload.TYPE, Remnants::receive);
        platform.registerClientbound(ResidentsPayload.TYPE, ResidentsClient::receive);
        platform.registerClientbound(GesturePayload.TYPE, ResidentsClient::gesture);
        platform.registerHud(Scarlet.id("corruption"), CorruptionClient::render);
        platform.registerHud(Scarlet.id("mind_control"), MindControlFx::render);
        platform.registerHud(Scarlet.id("dreamwalk"), DreamFx::render);
        platform.registerHud(Scarlet.id("magic"), (graphics, deltaTracker) -> {
            if (!Showcase.overlaysOnly()) {
                MagicHud.render(graphics, deltaTracker);
            }
        });
        platform.registerHud(Scarlet.id("title_card"), TitleCard::render);
        platform.registerHud(Scarlet.id("vision_systems"), (graphics, deltaTracker) ->
                com.yashjit.scarlet.client.magic.VisionPanel.render(graphics, Minecraft.getInstance()), true);
        platform.registerHud(Scarlet.id("rewind"), RewindClient::render);
        platform.registerHud(Scarlet.id("mist"), MistFx::render);
        platform.registerHud(Scarlet.id("hex_burst"), Founding::render);
        platform.liftStatusBars(MagicHud::lift);
        if (Showcase.enabled()) {
            platform.hideVanillaHud(Showcase::overlaysOnly);
        }
        platform.onSubmitWorldGeometry(ScarletFx::submit);
        platform.onSubmitWorldGeometry(com.yashjit.scarlet.client.fx.BeamClashes::submit);
        platform.onSubmitWorldGeometry(com.yashjit.scarlet.client.fx.WiccanFx::submit);
        platform.onSubmitWorldGeometry(com.yashjit.scarlet.client.fx.AgathaFx::submit);
        platform.onSubmitWorldGeometry(com.yashjit.scarlet.client.fx.RoadFx::submit);
        platform.onSubmitWorldGeometry(BoltFx::submit);
        platform.onSubmitWorldGeometry(com.yashjit.scarlet.client.fx.VisionFx::submit);
        platform.onSubmitWorldGeometry(com.yashjit.scarlet.client.fx.MindspaceWall::submit);
        platform.onSubmitWorldGeometry(ShieldFx::submit);
        platform.onSubmitWorldGeometry(LevitationFx::submit);
        platform.onSubmitWorldGeometry(com.yashjit.scarlet.client.fx.MotionTrails::submit);
        platform.onSubmitWorldGeometry(com.yashjit.scarlet.client.fx.ManifestationFx::submit);
        platform.onSubmitWorldGeometry(ShockwaveFx::submit);
        platform.onSubmitWorldGeometry(MistFx::submit);
        platform.onSubmitWorldGeometry(RoadMoonlight::submit);
        platform.onSubmitWorldGeometry(com.yashjit.scarlet.client.fx.CoastalSky::submit);
        platform.onSubmitWorldGeometry(com.yashjit.scarlet.client.fx.DivinationWeather::submit);
        platform.onSubmitWorldGeometry(TelekinesisFx::submit);
        platform.onSubmitWorldGeometry(MindControlFx::submit);
        platform.onSubmitWorldGeometry(DreamFx::submit);
        platform.onSubmitWorldGeometry(RuneFx::submit);
        platform.onSubmitWorldGeometry(Ejections::submit);
        platform.onSubmitWorldGeometry(RewriteFx::submit);
        platform.onSubmitWorldGeometry(PaintFx::submit);
        platform.onSubmitWorldGeometry(TownFx::submit);
        platform.onSubmitWorldGeometry(HomePlacement::submit);
        platform.onSubmitWorldGeometry(Founding::submit);
        platform.onSubmitWorldGeometry(SlipFx::submit);
        platform.onSubmitWorldGeometry(Remnants::submit);
        platform.onSubmitWorldGeometry(ResidentsClient::submit);
        platform.onSubmitWorldGeometry(Outfits::submit);
    }

    public static void onClientTick(Minecraft minecraft) {
        com.yashjit.scarlet.client.fx.MindspacePassage.update(minecraft);
        com.yashjit.scarlet.client.entity.RoadPortalView.tick(minecraft);
        if (minecraft.level != warmedFor) {
            warmedFor = minecraft.level;
            if (minecraft.level != null) {
                ScarletRenderTypes.warmUp();
                HexScreen.warmUp();
            }
        }
        while (ScarletKeyMappings.SUIT_UP.consumeClick()) {
            VisionForm vision = minecraft.player == null ? null : VisionForm.worn(minecraft.player);
            var road = minecraft.player == null ? null : com.yashjit.scarlet.magic.RoadWitch.worn(minecraft.player);
            if (minecraft.player != null && minecraft.gui.screen() == null && minecraft.options.keyShift.isDown()
                    && com.yashjit.scarlet.player.AgathaForm.worn(minecraft.player)) {
                minecraft.gui.setScreen(new com.yashjit.scarlet.client.costume.AgathaWardrobe(minecraft.player));
            } else if (minecraft.player != null && minecraft.gui.screen() == null && minecraft.options.keyShift.isDown()
                    && WandaAppearance.worn(minecraft.player)) {
                minecraft.gui.setScreen(new WandaWardrobe(minecraft.player));
            } else if (minecraft.player != null && minecraft.gui.screen() == null && minecraft.options.keyShift.isDown()
                    && SpeedAppearance.worn(minecraft.player)) {
                minecraft.gui.setScreen(new SpeedWardrobe(minecraft.player));
            } else if (minecraft.player != null && minecraft.gui.screen() == null && minecraft.options.keyShift.isDown()
                    && vision != null) {
                minecraft.gui.setScreen(new VisionWardrobe(minecraft.player, vision));
            } else if (minecraft.player != null && minecraft.gui.screen() == null && minecraft.options.keyShift.isDown()
                    && !minecraft.player.isSpectator() && com.yashjit.scarlet.crown.CrownItem.isWiccan(minecraft.player)) {
                minecraft.gui.setScreen(new WiccanWardrobe(minecraft.player));
            } else if (road != null && minecraft.gui.screen() == null && minecraft.options.keyShift.isDown()) {
                minecraft.gui.setScreen(new com.yashjit.scarlet.client.costume.RoadWardrobe(minecraft.player, road));
            } else if (minecraft.player != null && minecraft.gui.screen() == null) {
                Services.NETWORK.sendToServer(ToggleSuitPayload.INSTANCE);
            }
        }
        while (ScarletKeyMappings.SHOWRUNNER.consumeClick()) {
            if (!com.yashjit.scarlet.client.magic.MindspaceScreen.open(minecraft)) ShowrunnerScreen.open(minecraft);
        }
        while (ScarletKeyMappings.SETTINGS.consumeClick()) {
            if (minecraft.gui.screen() == null) {
                SettingsScreen.open(minecraft);
            }
        }
        HexClient.tick(minecraft);
        RewindClient.tick(minecraft);
        HexSkyClient.tick(minecraft);
        HomePlacement.tick(minecraft);
        Founding.tick(minecraft);
        ResidentsClient.tick(minecraft);
        Outfits.tick(minecraft);
        TitleCard.tick(minecraft);
        LaughTrack.tick(minecraft);
        RadioMusic.tick(minecraft);
        TelevisionAudio.tick(minecraft);
        CarEngine.tick(minecraft);
        EraAudio.tick(minecraft);
        SpellWheel.tick(minecraft);
        com.yashjit.scarlet.client.magic.VisionPanel.tick(minecraft);
        CastInput.tick(minecraft);
        ScarletFx.tick(minecraft);
        CorruptionClient.tick(minecraft);
        TransformationFx.tick(minecraft);
        com.yashjit.scarlet.client.costume.CloakMotion.tick(minecraft);
        com.yashjit.scarlet.client.fx.ManifestationFx.tick(minecraft);
        CastFx.tick(minecraft);
        BoltFx.tick(minecraft);
        ShieldFx.tick(minecraft);
        LevitationFx.tick(minecraft);
        ShockwaveFx.tick(minecraft);
        MistFx.tick(minecraft);
        RoadMoonlight.tick(minecraft);
        TelekinesisClient.tick(minecraft);
        com.yashjit.scarlet.client.fx.MotionTrails.tick(minecraft);
        TelekinesisFx.tick(minecraft);
        SiphonSound.update(minecraft);
        DreamwalkClient.tick(minecraft);
        MindControlClient.tick(minecraft);
        DreamFx.tick(minecraft);
        RuneFx.tick(minecraft);
        Ejections.tick(minecraft);
        RewriteFx.tick(minecraft);
        PaintFx.tick(minecraft);
        TownFx.tick(minecraft);
        TearFx.tick(minecraft);
        Remnants.tick(minecraft);
        TownSlips.tick(minecraft);
        SlipFx.tick(minecraft);
        Hands.tick(minecraft.level);
        if (minecraft.level != null && minecraft.level.getGameTime() % 100 == 0) {
            ShieldFx.prune(minecraft.level);
        }
        if (Showcase.enabled()) {
            Showcase.tick(minecraft);
        }
    }
}
