package com.radaeli.create_horns.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import com.radaeli.create_horns.CreateHorns;
import com.radaeli.create_horns.api.HornPhase;
import com.radaeli.create_horns.api.HornSource;

/** Server -> client: the horn of {@code source} moved to {@code phase} (SUSTAIN or RELEASE). */
public record HornPhasePayload(HornSource source, HornPhase phase) implements CustomPacketPayload {
    public static final Type<HornPhasePayload> TYPE = new Type<>(CreateHorns.id("horn_phase"));

    public static final StreamCodec<FriendlyByteBuf, HornPhasePayload> STREAM_CODEC = StreamCodec.of(
            (buf, p) -> {
                HornSource.STREAM_CODEC.encode(buf, p.source);
                buf.writeEnum(p.phase);
            },
            buf -> new HornPhasePayload(HornSource.STREAM_CODEC.decode(buf), buf.readEnum(HornPhase.class)));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
