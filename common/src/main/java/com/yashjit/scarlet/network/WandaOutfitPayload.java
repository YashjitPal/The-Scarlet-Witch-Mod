package com.yashjit.scarlet.network;

import com.yashjit.scarlet.Scarlet;
import com.yashjit.scarlet.player.WandaAppearance;
import com.yashjit.scarlet.registry.ScarletDataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;

public record WandaOutfitPayload(WandaAppearance appearance) implements CustomPacketPayload {
    public static final Type<WandaOutfitPayload> TYPE = new Type<>(Scarlet.id("wanda_outfit"));
    public static final StreamCodec<RegistryFriendlyByteBuf, WandaOutfitPayload> STREAM_CODEC =
            ByteBufCodecs.fromCodecWithRegistries(WandaAppearance.CODEC).map(WandaOutfitPayload::new, WandaOutfitPayload::appearance);

    public void apply(ServerPlayer player) {
        if (player.isAlive() && WandaAppearance.worn(player)) {
            player.getItemBySlot(EquipmentSlot.HEAD).set(ScarletDataComponents.WANDA_APPEARANCE.get(), appearance);
        }
    }

    @Override public Type<WandaOutfitPayload> type() { return TYPE; }
}
