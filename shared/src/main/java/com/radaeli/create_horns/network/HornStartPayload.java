package com.radaeli.create_horns.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

import com.radaeli.create_horns.CreateHorns;
import com.radaeli.create_horns.api.HornPhase;
import com.radaeli.create_horns.api.HornSource;

/**
 * Server -> client: a horn started, or (with {@code sync = true}) a player entered the range of a horn that
 * is already sounding and should join it in {@code phase}, {@code elapsed} ticks in. For one that the player already hears,
 * a sync only brings the signal in {@code note} up to date.
 *
 * @param pos         server-resolved position (fallback when the client cannot resolve the source)
 * @param maxDistance effective range after config scaling
 * @param volume      effective volume after config scaling
 */
public record HornStartPayload(HornSource source, ResourceLocation hornId, Vec3 pos, int note, float pitch, HornPhase phase,
                               int elapsed, float maxDistance, float volume, boolean sync) implements HornPacket {

    public static final ResourceLocation ID = CreateHorns.id("horn_start");

    public static HornStartPayload read(FriendlyByteBuf buf) {
        return new HornStartPayload(HornSource.read(buf), buf.readResourceLocation(),
                new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble()), buf.readVarInt(), buf.readFloat(),
                buf.readEnum(HornPhase.class), buf.readVarInt(), buf.readFloat(), buf.readFloat(), buf.readBoolean());
    }

    @Override
    public ResourceLocation id() {
        return ID;
    }

    @Override
    public void write(FriendlyByteBuf buf) {
        source.write(buf);
        buf.writeResourceLocation(hornId);
        buf.writeDouble(pos.x);
        buf.writeDouble(pos.y);
        buf.writeDouble(pos.z);
        buf.writeVarInt(note);
        buf.writeFloat(pitch);
        buf.writeEnum(phase);
        buf.writeVarInt(elapsed);
        buf.writeFloat(maxDistance);
        buf.writeFloat(volume);
        buf.writeBoolean(sync);
    }
}
