package com.radaeli.create_horns.compat.network;

import java.util.UUID;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

import com.radaeli.create_horns.CreateHorns;
import com.radaeli.create_horns.network.HornPacket;

/**
 * Client -> server: the driver's train whistle, mirroring Create's {@code HonkPacket.Serverbound}
 * ({@code honk = true} on press and every 5 ticks while held, {@code false} on release).
 */
public record TrainWhistlePayload(UUID trainId, boolean honk) implements HornPacket {

    public static final ResourceLocation ID = CreateHorns.id("train_whistle");

    public static TrainWhistlePayload read(FriendlyByteBuf buf) {
        return new TrainWhistlePayload(buf.readUUID(), buf.readBoolean());
    }

    @Override
    public ResourceLocation id() {
        return ID;
    }

    @Override
    public void write(FriendlyByteBuf buf) {
        buf.writeUUID(trainId);
        buf.writeBoolean(honk);
    }
}
