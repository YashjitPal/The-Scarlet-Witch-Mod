package com.yashjit.scarlet.network;

import com.yashjit.scarlet.Scarlet;
import com.yashjit.scarlet.magic.RoadWitch;
import com.yashjit.scarlet.player.RoadAppearance;
import com.yashjit.scarlet.registry.ScarletDataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

public record RoadOutfitPayload(RoadAppearance appearance) implements CustomPacketPayload {
    public static final Type<RoadOutfitPayload> TYPE = new Type<>(Scarlet.id("road_outfit"));
    public static final StreamCodec<RegistryFriendlyByteBuf, RoadOutfitPayload> STREAM_CODEC =
            ByteBufCodecs.fromCodecWithRegistries(RoadAppearance.CODEC).map(RoadOutfitPayload::new, RoadOutfitPayload::appearance);

    public void apply(ServerPlayer player) {
        var witch = RoadWitch.worn(player);
        if (player.isAlive() && witch == appearance.outfit().witch && (!appearance.skull() || witch == RoadWitch.RIO)) {
            player.getOffhandItem().set(ScarletDataComponents.ROAD_APPEARANCE.get(), appearance);
        }
    }

    @Override public Type<RoadOutfitPayload> type() { return TYPE; }
}
