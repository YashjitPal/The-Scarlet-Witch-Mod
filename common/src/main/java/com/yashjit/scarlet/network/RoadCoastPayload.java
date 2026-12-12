package com.yashjit.scarlet.network;

import com.yashjit.scarlet.Scarlet;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record RoadCoastPayload(BlockPos shore) implements CustomPacketPayload {
    public static final Type<RoadCoastPayload> TYPE=new Type<>(Scarlet.id("road_coast"));
    public static final StreamCodec<RegistryFriendlyByteBuf,RoadCoastPayload> CODEC=
            BlockPos.STREAM_CODEC.map(RoadCoastPayload::new,RoadCoastPayload::shore).cast();
    @Override public Type<RoadCoastPayload> type() { return TYPE; }
}
