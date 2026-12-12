package com.yashjit.scarlet.network;

import com.yashjit.scarlet.Scarlet;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record VisionPhasePayload(int actor,boolean active,BlockPos min,BlockPos max) implements CustomPacketPayload {
    public static final Type<VisionPhasePayload> TYPE=new Type<>(Scarlet.id("vision_phase"));
    public static final StreamCodec<RegistryFriendlyByteBuf,VisionPhasePayload> CODEC=StreamCodec.composite(
            ByteBufCodecs.VAR_INT,VisionPhasePayload::actor,ByteBufCodecs.BOOL,VisionPhasePayload::active,
            BlockPos.STREAM_CODEC,VisionPhasePayload::min,BlockPos.STREAM_CODEC,VisionPhasePayload::max,VisionPhasePayload::new);
    @Override public Type<VisionPhasePayload> type() { return TYPE; }
}
