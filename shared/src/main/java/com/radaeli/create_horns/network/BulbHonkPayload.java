package com.radaeli.create_horns.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;

import com.radaeli.create_horns.CreateHorns;

/** Sent to visual observers independently of the configured sound radius. */
public record BulbHonkPayload(int playerId, InteractionHand hand, boolean dual, int interval) implements HornPacket {

    public static final ResourceLocation ID = CreateHorns.id("bulb_honk");

    public static BulbHonkPayload read(FriendlyByteBuf buf) {
        return new BulbHonkPayload(buf.readVarInt(), buf.readEnum(InteractionHand.class), buf.readBoolean(), buf.readVarInt());
    }

    @Override
    public ResourceLocation id() {
        return ID;
    }

    @Override
    public void write(FriendlyByteBuf buf) {
        buf.writeVarInt(playerId);
        buf.writeEnum(hand);
        buf.writeBoolean(dual);
        buf.writeVarInt(interval);
    }
}
