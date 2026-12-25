package com.radaeli.create_horns.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

/** A message between client and server. Each loader carries it in its own way; the bytes are the same on all of them. */
public interface HornPacket {
    ResourceLocation id();

    void write(FriendlyByteBuf buf);
}
