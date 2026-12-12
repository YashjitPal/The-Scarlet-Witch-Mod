package com.yashjit.scarlet.network;

import com.yashjit.scarlet.Scarlet;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record DivinationViewPayload(BlockPos castle) implements CustomPacketPayload {
    public static final Type<DivinationViewPayload> TYPE=new Type<>(Scarlet.id("divination_valley"));
    public static final StreamCodec<RegistryFriendlyByteBuf,DivinationViewPayload> CODEC=
            BlockPos.STREAM_CODEC.map(DivinationViewPayload::new,DivinationViewPayload::castle).cast();
    @Override public Type<DivinationViewPayload> type() { return TYPE; }
}
