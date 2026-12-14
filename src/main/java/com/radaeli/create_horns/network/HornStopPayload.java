package com.radaeli.create_horns.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import com.radaeli.create_horns.CreateHorns;
import com.radaeli.create_horns.api.HornSource;

/** Server -> client: stop the horn of {@code source} now (short fade), e.g. block removed or player left range. */
public record HornStopPayload(HornSource source) implements CustomPacketPayload {
    public static final Type<HornStopPayload> TYPE = new Type<>(CreateHorns.id("horn_stop"));

    public static final StreamCodec<FriendlyByteBuf, HornStopPayload> STREAM_CODEC =
            HornSource.STREAM_CODEC.map(HornStopPayload::new, HornStopPayload::source);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
