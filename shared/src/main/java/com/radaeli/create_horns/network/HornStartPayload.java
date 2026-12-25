package com.radaeli.create_horns.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

import com.radaeli.create_horns.CreateHorns;
import com.radaeli.create_horns.api.HornPhase;
import com.radaeli.create_horns.api.HornSource;

/**
 * Server -> client: a horn started, or (with {@code sync = true}) a player entered the range of a horn that
 * is already sounding and should join it in {@code phase}, {@code elapsed} ticks in.
 *
 * @param pos         server-resolved position (fallback when the client cannot resolve the source)
 * @param maxDistance effective range after config scaling
 * @param volume      effective volume after config scaling
 */
public record HornStartPayload(HornSource source, ResourceLocation hornId, Vec3 pos, int note, float pitch, HornPhase phase,
                               int elapsed, float maxDistance, float volume, boolean sync) implements CustomPacketPayload {
    public static final Type<HornStartPayload> TYPE = new Type<>(CreateHorns.id("horn_start"));

    public static final StreamCodec<FriendlyByteBuf, HornStartPayload> STREAM_CODEC = StreamCodec.of(
            (buf, p) -> {
                HornSource.STREAM_CODEC.encode(buf, p.source);
                buf.writeResourceLocation(p.hornId);
                buf.writeDouble(p.pos.x);
                buf.writeDouble(p.pos.y);
                buf.writeDouble(p.pos.z);
                buf.writeVarInt(p.note);
                buf.writeFloat(p.pitch);
                buf.writeEnum(p.phase);
                buf.writeVarInt(p.elapsed);
                buf.writeFloat(p.maxDistance);
                buf.writeFloat(p.volume);
                buf.writeBoolean(p.sync);
            },
            buf -> new HornStartPayload(HornSource.STREAM_CODEC.decode(buf), buf.readResourceLocation(),
                    new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble()), buf.readVarInt(), buf.readFloat(),
                    buf.readEnum(HornPhase.class), buf.readVarInt(), buf.readFloat(), buf.readFloat(), buf.readBoolean()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
