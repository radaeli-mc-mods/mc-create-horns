package com.radaeli.create_horns.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

import com.radaeli.create_horns.CreateHorns;

/** Stops repeats for the sender. Starting a cycle still requires an actual item use. */
public record BulbReleasePayload() implements HornPacket {
    public static final BulbReleasePayload INSTANCE = new BulbReleasePayload();

    public static final ResourceLocation ID = CreateHorns.id("bulb_release");

    public static BulbReleasePayload read(FriendlyByteBuf buf) {
        return INSTANCE;
    }

    @Override
    public ResourceLocation id() {
        return ID;
    }

    @Override
    public void write(FriendlyByteBuf buf) {}
}
