package com.radaeli.create_horns.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.InteractionHand;

import com.radaeli.create_horns.CreateHorns;

public record BikeBellGesturePayload(int playerId, InteractionHand hand, Stage stage) implements CustomPacketPayload {
    public enum Stage { RAISE, PULL, LOWER }

    public static final Type<BikeBellGesturePayload> TYPE = new Type<>(CreateHorns.id("bike_bell_gesture"));
    public static final StreamCodec<FriendlyByteBuf, BikeBellGesturePayload> STREAM_CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeVarInt(p.playerId);
                buf.writeEnum(p.hand);
                buf.writeEnum(p.stage);
            },
            buf -> new BikeBellGesturePayload(buf.readVarInt(), buf.readEnum(InteractionHand.class), buf.readEnum(Stage.class)));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
