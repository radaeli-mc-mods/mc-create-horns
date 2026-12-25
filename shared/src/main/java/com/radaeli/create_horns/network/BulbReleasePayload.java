package com.radaeli.create_horns.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import com.radaeli.create_horns.CreateHorns;

/** Stops repeats for the sender. Starting a cycle still requires an actual item use. */
public record BulbReleasePayload() implements CustomPacketPayload {
    public static final BulbReleasePayload INSTANCE = new BulbReleasePayload();
    public static final Type<BulbReleasePayload> TYPE = new Type<>(CreateHorns.id("bulb_release"));
    public static final StreamCodec<FriendlyByteBuf, BulbReleasePayload> STREAM_CODEC = StreamCodec.unit(INSTANCE);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
