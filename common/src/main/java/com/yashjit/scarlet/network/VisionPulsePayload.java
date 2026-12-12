package com.yashjit.scarlet.network;

import com.yashjit.scarlet.Scarlet;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;

public record VisionPulsePayload(int caster, int shot, Kind kind, Vec3 from, Vec3 to, int color, boolean impact) implements CustomPacketPayload {
    public enum Kind { BEAM, BLAST, PHASE, HUMAN, SYNTHETIC, LIFT, LAND, REPAIR, STRIKE, HOVER, DENSITY, GUARD, REFRACT, STASIS, SURGE }
    public static final Type<VisionPulsePayload> TYPE = new Type<>(Scarlet.id("vision_pulse"));
    public static final StreamCodec<RegistryFriendlyByteBuf, VisionPulsePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, VisionPulsePayload::caster, ByteBufCodecs.VAR_INT, VisionPulsePayload::shot,
            ByteBufCodecs.VAR_INT.map(i -> Kind.values()[i], Kind::ordinal), VisionPulsePayload::kind,
            Vec3.STREAM_CODEC, VisionPulsePayload::from, Vec3.STREAM_CODEC, VisionPulsePayload::to,
            ByteBufCodecs.INT, VisionPulsePayload::color,
            ByteBufCodecs.BOOL, VisionPulsePayload::impact, VisionPulsePayload::new);
    @Override public Type<VisionPulsePayload> type() { return TYPE; }
}
