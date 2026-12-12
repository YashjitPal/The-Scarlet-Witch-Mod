package com.yashjit.scarlet.network;

import com.yashjit.scarlet.Scarlet;
import com.yashjit.scarlet.player.VisionAppearance;
import com.yashjit.scarlet.player.VisionForm;
import com.yashjit.scarlet.registry.ScarletDataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;

public record VisionOutfitPayload(VisionAppearance appearance) implements CustomPacketPayload {
    public static final Type<VisionOutfitPayload> TYPE = new Type<>(Scarlet.id("vision_outfit"));
    public static final StreamCodec<RegistryFriendlyByteBuf, VisionOutfitPayload> STREAM_CODEC =
            ByteBufCodecs.fromCodecWithRegistries(VisionAppearance.CODEC).map(VisionOutfitPayload::new, VisionOutfitPayload::appearance);

    public void apply(ServerPlayer player) {
        var form = VisionForm.worn(player);
        if (player.isAlive() && form != null && form.outfits.contains(appearance.outfit())) {
            player.getItemBySlot(EquipmentSlot.CHEST).set(ScarletDataComponents.VISION_APPEARANCE.get(), appearance);
        }
    }

    @Override public Type<VisionOutfitPayload> type() { return TYPE; }
}
