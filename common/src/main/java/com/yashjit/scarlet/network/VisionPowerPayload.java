package com.yashjit.scarlet.network;

import com.yashjit.scarlet.Scarlet;
import com.yashjit.scarlet.player.VisionAppearance.Outfit;
import com.yashjit.scarlet.player.VisionPower;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.util.StringRepresentable;

public record VisionPowerPayload(Outfit outfit, VisionPower power, boolean use) implements CustomPacketPayload {
    public static final Type<VisionPowerPayload> TYPE = new Type<>(Scarlet.id("vision_power"));
    public static final StreamCodec<RegistryFriendlyByteBuf, VisionPowerPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.fromCodec(StringRepresentable.fromEnum(Outfit::values)), VisionPowerPayload::outfit,
            ByteBufCodecs.fromCodec(StringRepresentable.fromEnum(VisionPower::values)), VisionPowerPayload::power,
            ByteBufCodecs.BOOL, VisionPowerPayload::use, VisionPowerPayload::new);
    @Override public Type<VisionPowerPayload> type() { return TYPE; }
}
