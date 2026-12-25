package com.radaeli.create_horns.compat.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import com.radaeli.create_horns.CreateHorns;

/**
 * Client -> server: the vehicle horn key ({@code down = true} on press and every 5 ticks while held, {@code false}
 * on release). {@code contraptionId} is the entity id of the contraption/train whose controls the player is using,
 * or -1 when the player is seated elsewhere (a Sable sublevel seat). The server validates the seat either way.
 */
public record VehicleHornPayload(boolean down, int contraptionId) implements CustomPacketPayload {
    public static final Type<VehicleHornPayload> TYPE = new Type<>(CreateHorns.id("vehicle_horn"));

    public static final StreamCodec<FriendlyByteBuf, VehicleHornPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, VehicleHornPayload::down,
            ByteBufCodecs.VAR_INT, VehicleHornPayload::contraptionId,
            VehicleHornPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
