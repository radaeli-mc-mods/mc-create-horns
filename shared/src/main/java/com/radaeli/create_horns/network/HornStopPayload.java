package com.radaeli.create_horns.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

import com.radaeli.create_horns.CreateHorns;
import com.radaeli.create_horns.api.HornSource;

/** Server -> client: stop the horn of {@code source} now (short fade), e.g. block removed or player left range. */
public record HornStopPayload(HornSource source) implements HornPacket {

    public static final ResourceLocation ID = CreateHorns.id("horn_stop");

    public static HornStopPayload read(FriendlyByteBuf buf) {
        return new HornStopPayload(HornSource.read(buf));
    }

    @Override
    public ResourceLocation id() {
        return ID;
    }

    @Override
    public void write(FriendlyByteBuf buf) {
        source.write(buf);
    }
}
