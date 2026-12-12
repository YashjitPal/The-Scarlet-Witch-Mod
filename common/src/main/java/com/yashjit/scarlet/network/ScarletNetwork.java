package com.yashjit.scarlet.network;

import com.yashjit.scarlet.darkhold.Dreamwalk;
import com.yashjit.scarlet.decor.Props;
import com.yashjit.scarlet.entity.ParkedCar;
import com.yashjit.scarlet.hex.Showrunner;
import com.yashjit.scarlet.magic.Magic;
import com.yashjit.scarlet.magic.MindControl;
import com.yashjit.scarlet.magic.Telekinesis;
import com.yashjit.scarlet.player.SuitUp;

public final class ScarletNetwork {

    /**
     * Bump whenever a payload's format changes, so mismatched clients and servers refuse to connect.
     */
    public static final String VERSION = "42";

    private ScarletNetwork() {
    }

    public static void registerPayloads(PayloadRegistry registry) {
        registry.serverbound(ToggleSuitPayload.TYPE, ToggleSuitPayload.STREAM_CODEC, (payload, player) -> SuitUp.requestToggle(player));
        registry.serverbound(AgathaOutfitPayload.TYPE, AgathaOutfitPayload.STREAM_CODEC, AgathaOutfitPayload::apply);
        registry.serverbound(WandaOutfitPayload.TYPE, WandaOutfitPayload.STREAM_CODEC, WandaOutfitPayload::apply);
        registry.serverbound(SpeedOutfitPayload.TYPE, SpeedOutfitPayload.STREAM_CODEC, SpeedOutfitPayload::apply);
        registry.serverbound(VisionOutfitPayload.TYPE, VisionOutfitPayload.STREAM_CODEC, VisionOutfitPayload::apply);
        registry.serverbound(RoadOutfitPayload.TYPE, RoadOutfitPayload.STREAM_CODEC, RoadOutfitPayload::apply);
        registry.serverbound(VisionPowerPayload.TYPE, VisionPowerPayload.STREAM_CODEC,
                (packet, player) -> com.yashjit.scarlet.player.VisionSystems.request(player, packet));
        registry.clientbound(VisionPulsePayload.TYPE, VisionPulsePayload.STREAM_CODEC);
        registry.clientbound(MindspaceImpactPayload.TYPE,MindspaceImpactPayload.STREAM_CODEC);
        registry.clientbound(VisionPhasePayload.TYPE, VisionPhasePayload.CODEC);
        registry.clientbound(MindspaceEntryPayload.TYPE, MindspaceEntryPayload.CODEC);
        registry.serverbound(MindspaceEntryPayload.Reply.TYPE, MindspaceEntryPayload.Reply.CODEC,
                (packet, player) -> com.yashjit.scarlet.player.Mindspace.reply(player, packet));
        registry.serverbound(MindspacePayload.TYPE, MindspacePayload.CODEC,
                (packet, player) -> com.yashjit.scarlet.player.Mindspace.act(player, packet.action()));
        registry.serverbound(WiccanOutfitPayload.TYPE, WiccanOutfitPayload.STREAM_CODEC, WiccanOutfitPayload::apply);
        registry.serverbound(GlowingEyesPayload.TYPE, GlowingEyesPayload.STREAM_CODEC, GlowingEyesPayload::apply);
        registry.serverbound(CastPayload.TYPE, CastPayload.STREAM_CODEC, (payload, player) -> Magic.handleCast(player, payload.start(), payload.spell()));
        registry.serverbound(SelectSpellPayload.TYPE, SelectSpellPayload.STREAM_CODEC, (payload, player) -> Magic.select(player, payload.spell()));
        registry.serverbound(TelekinesisPayload.TYPE, TelekinesisPayload.STREAM_CODEC, (payload, player) -> Telekinesis.handle(player, payload));
        registry.serverbound(ControlPayload.TYPE, ControlPayload.STREAM_CODEC, (payload, player) -> MindControl.handle(player, payload));
        registry.serverbound(StrugglePayload.TYPE, StrugglePayload.STREAM_CODEC, (payload, player) -> MindControl.struggle(player));
        registry.serverbound(ShowrunnerPayload.TYPE, ShowrunnerPayload.STREAM_CODEC, (payload, player) -> Showrunner.handle(player, payload));
        registry.serverbound(HomePayload.TYPE, HomePayload.STREAM_CODEC, (payload, player) -> Showrunner.raiseHome(player, payload));
        registry.serverbound(DreamPayload.TYPE, DreamPayload.STREAM_CODEC, Dreamwalk::handle);
        registry.serverbound(PropPayload.TYPE, PropPayload.STREAM_CODEC, (payload, player) -> Props.conjure(player, payload.index()));
        registry.serverbound(CarHornPayload.TYPE, CarHornPayload.STREAM_CODEC, (payload, player) -> ParkedCar.honk(player));
        registry.serverbound(CarDrivePayload.TYPE, CarDrivePayload.STREAM_CODEC, (payload, player) -> ParkedCar.reported(player, payload.speed(), payload.crash()));
        registry.clientbound(DreamOptionsPayload.TYPE, DreamOptionsPayload.STREAM_CODEC);
        registry.clientbound(DreamStatePayload.TYPE, DreamStatePayload.STREAM_CODEC);
        registry.clientbound(PossessPayload.TYPE, PossessPayload.STREAM_CODEC);
        registry.clientbound(PuppetPayload.TYPE, PuppetPayload.STREAM_CODEC);
        registry.clientbound(RunePayload.TYPE, RunePayload.STREAM_CODEC);
        registry.clientbound(EjectPayload.TYPE, EjectPayload.STREAM_CODEC);
        registry.clientbound(RewritePayload.TYPE, RewritePayload.STREAM_CODEC);
        registry.clientbound(PaintPayload.TYPE, PaintPayload.STREAM_CODEC);
        registry.clientbound(ChaosImpactPayload.TYPE, ChaosImpactPayload.STREAM_CODEC);
        registry.clientbound(MagicEventPayload.TYPE, MagicEventPayload.STREAM_CODEC);
        registry.clientbound(WitchEffect.TYPE, WitchEffect.STREAM_CODEC);
        registry.clientbound(RoadPortalPayload.TYPE, RoadPortalPayload.CODEC);
        registry.clientbound(RoadCoastPayload.TYPE,RoadCoastPayload.CODEC);
        registry.clientbound(DivinationViewPayload.TYPE,DivinationViewPayload.CODEC);
        registry.clientbound(RoadPortalPayload.Chunk.TYPE, RoadPortalPayload.Chunk.CODEC);
        registry.clientbound(RoadPortalPayload.Cross.TYPE, RoadPortalPayload.Cross.CODEC);
        registry.clientbound(RoadPortalPayload.Close.TYPE, RoadPortalPayload.Close.CODEC);
        registry.clientbound(RoadPortalPayload.Passage.TYPE, RoadPortalPayload.Passage.CODEC);
        registry.serverbound(RoadPortalPayload.Ready.TYPE, RoadPortalPayload.Ready.CODEC, (packet, p) -> com.yashjit.scarlet.magic.RoadPortal.acknowledge(p, packet.link()));
        registry.clientbound(RoadCastPayload.TYPE,RoadCastPayload.STREAM_CODEC);
        registry.clientbound(HoldPayload.TYPE, HoldPayload.STREAM_CODEC);
        registry.clientbound(HexRipplePayload.TYPE, HexRipplePayload.STREAM_CODEC);
        registry.clientbound(TownGlitchPayload.TYPE, TownGlitchPayload.STREAM_CODEC);
        registry.clientbound(HexSyncPayload.TYPE, HexSyncPayload.STREAM_CODEC);
        registry.clientbound(TownBuildPayload.TYPE, TownBuildPayload.STREAM_CODEC);
        registry.clientbound(TownCutPayload.TYPE, TownCutPayload.STREAM_CODEC);
        registry.clientbound(TownFormPayload.TYPE, TownFormPayload.STREAM_CODEC);
        registry.clientbound(TownUnformPayload.TYPE, TownUnformPayload.STREAM_CODEC);
        registry.clientbound(RemnantBlocksPayload.TYPE, RemnantBlocksPayload.STREAM_CODEC);
        registry.clientbound(ResidentsPayload.TYPE, ResidentsPayload.STREAM_CODEC);
        registry.clientbound(GesturePayload.TYPE, GesturePayload.STREAM_CODEC);
    }
}
