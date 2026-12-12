package com.yashjit.scarlet.network;

import com.yashjit.scarlet.Scarlet;
import com.yashjit.scarlet.player.GlowingEyes;
import com.yashjit.scarlet.registry.ScarletDataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

public record GlowingEyesPayload(Identifier focusItem, boolean enabled) implements CustomPacketPayload {
    public static final Type<GlowingEyesPayload> TYPE = new Type<>(Scarlet.id("glowing_eyes"));
    public static final StreamCodec<RegistryFriendlyByteBuf, GlowingEyesPayload> STREAM_CODEC = StreamCodec.composite(
            Identifier.STREAM_CODEC, GlowingEyesPayload::focusItem, ByteBufCodecs.BOOL, GlowingEyesPayload::enabled, GlowingEyesPayload::new);

    public void apply(ServerPlayer player) {
        var focus = GlowingEyes.focus(player);
        if (player.isAlive() && !focus.isEmpty() && BuiltInRegistries.ITEM.getKey(focus.getItem()).equals(focusItem))
            focus.set(ScarletDataComponents.GLOWING_EYES.get(), enabled);
    }

    @Override public Type<GlowingEyesPayload> type() { return TYPE; }
}
