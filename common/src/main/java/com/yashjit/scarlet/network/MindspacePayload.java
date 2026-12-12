package com.yashjit.scarlet.network;

import com.yashjit.scarlet.Scarlet;
import com.yashjit.scarlet.player.Mindspace;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record MindspacePayload(Mindspace.Action action) implements CustomPacketPayload {
    public static final Type<MindspacePayload> TYPE = new Type<>(Scarlet.id("mindspace_control"));
    public static final StreamCodec<RegistryFriendlyByteBuf,MindspacePayload> CODEC = ByteBufCodecs.VAR_INT
            .<MindspacePayload>map(i -> new MindspacePayload(Mindspace.Action.values()[i]), p -> p.action.ordinal()).cast();
    @Override public Type<MindspacePayload> type() { return TYPE; }
}
