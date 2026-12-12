package com.yashjit.scarlet.network;

import com.yashjit.scarlet.Scarlet;
import com.yashjit.scarlet.player.SpeedAppearance;
import com.yashjit.scarlet.registry.ScarletDataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;

public record SpeedOutfitPayload(SpeedAppearance appearance) implements CustomPacketPayload {
    public static final Type<SpeedOutfitPayload> TYPE = new Type<>(Scarlet.id("speed_outfit"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SpeedOutfitPayload> STREAM_CODEC =
            ByteBufCodecs.fromCodecWithRegistries(SpeedAppearance.CODEC).map(SpeedOutfitPayload::new, SpeedOutfitPayload::appearance);

    public void apply(ServerPlayer player) {
        if (player.isAlive() && SpeedAppearance.worn(player)) {
            player.getItemBySlot(EquipmentSlot.HEAD).set(ScarletDataComponents.SPEED_APPEARANCE.get(), appearance);
        }
    }

    @Override public Type<SpeedOutfitPayload> type() { return TYPE; }
}
