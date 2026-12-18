package com.radaeli.create_horns.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.InteractionHand;

import com.radaeli.create_horns.CreateHorns;

/** Sent to visual observers independently of the configured sound radius. */
public record BulbHonkPayload(int playerId, InteractionHand hand, boolean dual, int interval) implements CustomPacketPayload {
    public static final Type<BulbHonkPayload> TYPE = new Type<>(CreateHorns.id("bulb_honk"));
    public static final StreamCodec<FriendlyByteBuf, BulbHonkPayload> STREAM_CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeVarInt(p.playerId);
                buf.writeEnum(p.hand);
                buf.writeBoolean(p.dual);
                buf.writeVarInt(p.interval);
            },
            buf -> new BulbHonkPayload(buf.readVarInt(), buf.readEnum(InteractionHand.class), buf.readBoolean(), buf.readVarInt()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
