package com.yashjit.scarlet.network;

import com.yashjit.scarlet.Scarlet;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record MindspaceImpactPayload(int x, int z, float strength) implements CustomPacketPayload {
    public static final Type<MindspaceImpactPayload> TYPE = new Type<>(Scarlet.id("mindspace_impact"));
    public static final StreamCodec<RegistryFriendlyByteBuf,MindspaceImpactPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.INT,MindspaceImpactPayload::x, ByteBufCodecs.INT,MindspaceImpactPayload::z,
            ByteBufCodecs.FLOAT,MindspaceImpactPayload::strength,MindspaceImpactPayload::new);
    @Override public Type<MindspaceImpactPayload> type() { return TYPE; }
}
