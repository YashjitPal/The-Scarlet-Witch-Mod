package com.yashjit.scarlet.network;

import com.yashjit.scarlet.Scarlet;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;

public record RoadCastPayload(int caster, int target, int spell, Vec3 from, Vec3 to) implements CustomPacketPayload {
    public static final Type<RoadCastPayload> TYPE=new Type<>(Scarlet.id("road_cast"));
    public static final StreamCodec<RegistryFriendlyByteBuf,RoadCastPayload> STREAM_CODEC=StreamCodec.composite(
            ByteBufCodecs.VAR_INT,RoadCastPayload::caster,ByteBufCodecs.VAR_INT,RoadCastPayload::target,
            ByteBufCodecs.VAR_INT,RoadCastPayload::spell,Vec3.STREAM_CODEC,RoadCastPayload::from,
            Vec3.STREAM_CODEC,RoadCastPayload::to,RoadCastPayload::new);
    @Override public Type<RoadCastPayload> type() { return TYPE; }
}
