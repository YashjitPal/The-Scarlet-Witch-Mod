package com.yashjit.scarlet.network;

import com.yashjit.scarlet.Scarlet;
import com.yashjit.scarlet.crown.CrownItem;
import com.yashjit.scarlet.player.WiccanOutfit;
import com.yashjit.scarlet.registry.ScarletDataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;

public record WiccanOutfitPayload(WiccanOutfit outfit) implements CustomPacketPayload {
    public static final Type<WiccanOutfitPayload> TYPE = new Type<>(Scarlet.id("wiccan_outfit"));
    public static final StreamCodec<RegistryFriendlyByteBuf, WiccanOutfitPayload> STREAM_CODEC =
            ByteBufCodecs.fromCodecWithRegistries(WiccanOutfit.CROWN_CODEC).map(WiccanOutfitPayload::new, WiccanOutfitPayload::outfit);

    public void apply(ServerPlayer player) {
        if (player.isAlive() && !player.isSpectator() && CrownItem.isWiccan(player) && outfit != WiccanOutfit.DEMIURGE)
            player.getItemBySlot(EquipmentSlot.HEAD).set(ScarletDataComponents.WICCAN_OUTFIT.get(), outfit);
    }

    @Override public Type<WiccanOutfitPayload> type() { return TYPE; }
}
