package com.yashjit.scarlet.network;

import com.yashjit.scarlet.Scarlet;
import com.yashjit.scarlet.player.VisionAppearance.Outfit;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record MindspaceEntryPayload(int ticket, Outfit outfit, boolean blank, boolean cancelled) implements CustomPacketPayload {
    public static final Type<MindspaceEntryPayload> TYPE = new Type<>(Scarlet.id("mindspace_entry"));
    public static final StreamCodec<RegistryFriendlyByteBuf, MindspaceEntryPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, MindspaceEntryPayload::ticket,
            ByteBufCodecs.idMapper(i -> Outfit.values()[i], Outfit::ordinal), MindspaceEntryPayload::outfit,
            ByteBufCodecs.BOOL, MindspaceEntryPayload::blank,
            ByteBufCodecs.BOOL, MindspaceEntryPayload::cancelled, MindspaceEntryPayload::new);
    @Override public Type<MindspaceEntryPayload> type() { return TYPE; }

    public record Reply(int ticket, boolean proceed) implements CustomPacketPayload {
        public static final Type<Reply> TYPE = new Type<>(Scarlet.id("mindspace_entry_reply"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Reply> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Reply::ticket, ByteBufCodecs.BOOL, Reply::proceed, Reply::new);
        @Override public Type<Reply> type() { return TYPE; }
    }
}
