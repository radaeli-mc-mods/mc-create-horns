package com.radaeli.create_horns.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

import com.radaeli.create_horns.CreateHorns;
import com.radaeli.create_horns.api.HornPhase;
import com.radaeli.create_horns.api.HornSource;

/** Server -> client: the horn of {@code source} moved to {@code phase} (SUSTAIN or RELEASE). */
public record HornPhasePayload(HornSource source, HornPhase phase) implements HornPacket {

    public static final ResourceLocation ID = CreateHorns.id("horn_phase");

    public static HornPhasePayload read(FriendlyByteBuf buf) {
        return new HornPhasePayload(HornSource.read(buf), buf.readEnum(HornPhase.class));
    }

    @Override
    public ResourceLocation id() {
        return ID;
    }

    @Override
    public void write(FriendlyByteBuf buf) {
        source.write(buf);
        buf.writeEnum(phase);
    }
}
