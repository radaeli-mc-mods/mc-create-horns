package com.radaeli.create_horns.compat.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

import com.radaeli.create_horns.CreateHorns;
import com.radaeli.create_horns.network.HornPacket;

/**
 * Client -> server: the vehicle horn key ({@code down = true} on press and every 5 ticks while held, {@code false}
 * on release). {@code contraptionId} is the entity id of the contraption/train whose controls the player is using,
 * or -1 when the player is seated elsewhere (a Sable sublevel seat). The server validates the seat either way.
 */
public record VehicleHornPayload(boolean down, int contraptionId) implements HornPacket {

    public static final ResourceLocation ID = CreateHorns.id("vehicle_horn");

    public static VehicleHornPayload read(FriendlyByteBuf buf) {
        return new VehicleHornPayload(buf.readBoolean(), buf.readVarInt());
    }

    @Override
    public ResourceLocation id() {
        return ID;
    }

    @Override
    public void write(FriendlyByteBuf buf) {
        buf.writeBoolean(down);
        buf.writeVarInt(contraptionId);
    }
}
