package com.yashjit.scarlet.network;

import com.yashjit.scarlet.Scarlet;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.network.protocol.game.CommonPlayerSpawnInfo;
import net.minecraft.world.entity.PositionMoveRotation;

public record RoadPortalPayload(UUID link, CommonPlayerSpawnInfo destination, BlockPos source, BlockPos landing,
                                float hatchYaw, long time) implements CustomPacketPayload {
    public static final Type<RoadPortalPayload> TYPE = new Type<>(Scarlet.id("road_portal"));
    public static final StreamCodec<RegistryFriendlyByteBuf, RoadPortalPayload> CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, RoadPortalPayload::link, CommonPlayerSpawnInfo.STREAM_CODEC, RoadPortalPayload::destination,
            BlockPos.STREAM_CODEC, RoadPortalPayload::source, BlockPos.STREAM_CODEC, RoadPortalPayload::landing,
            ByteBufCodecs.FLOAT, RoadPortalPayload::hatchYaw, ByteBufCodecs.LONG, RoadPortalPayload::time, RoadPortalPayload::new);
    @Override public Type<RoadPortalPayload> type() { return TYPE; }

    public record Chunk(UUID link, ClientboundLevelChunkWithLightPacket packet) implements CustomPacketPayload {
        public static final Type<Chunk> TYPE = new Type<>(Scarlet.id("road_chunk"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Chunk> CODEC = StreamCodec.composite(
                UUIDUtil.STREAM_CODEC, Chunk::link, ClientboundLevelChunkWithLightPacket.STREAM_CODEC, Chunk::packet, Chunk::new);
        @Override public Type<Chunk> type() { return TYPE; }
    }

    public record Ready(UUID link) implements CustomPacketPayload {
        public static final Type<Ready> TYPE = new Type<>(Scarlet.id("road_view_ready"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Ready> CODEC = UUIDUtil.STREAM_CODEC.map(Ready::new, Ready::link).cast();
        @Override public Type<Ready> type() { return TYPE; }
    }

    public record Cross(UUID link, PositionMoveRotation arrival, net.minecraft.network.protocol.game.ClientboundRespawnPacket respawn) implements CustomPacketPayload {
        public static final Type<Cross> TYPE = new Type<>(Scarlet.id("road_crossing"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Cross> CODEC = StreamCodec.composite(
                UUIDUtil.STREAM_CODEC,Cross::link,PositionMoveRotation.STREAM_CODEC,Cross::arrival,
                net.minecraft.network.protocol.game.ClientboundRespawnPacket.STREAM_CODEC,Cross::respawn,Cross::new);
        @Override public Type<Cross> type() { return TYPE; }
    }
    public record Close(UUID link) implements CustomPacketPayload {
        public static final Type<Close> TYPE = new Type<>(Scarlet.id("road_view_closed"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Close> CODEC = UUIDUtil.STREAM_CODEC.map(Close::new, Close::link).cast();
        @Override public Type<Close> type() { return TYPE; }
    }

    public record Passage(UUID link, boolean available) implements CustomPacketPayload {
        public static final Type<Passage> TYPE = new Type<>(Scarlet.id("road_passage"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Passage> CODEC = StreamCodec.composite(
                UUIDUtil.STREAM_CODEC,Passage::link,ByteBufCodecs.BOOL,Passage::available,Passage::new);
        @Override public Type<Passage> type() { return TYPE; }
    }
}
