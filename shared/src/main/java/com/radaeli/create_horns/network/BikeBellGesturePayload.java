package com.radaeli.create_horns.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;

import com.radaeli.create_horns.CreateHorns;

public record BikeBellGesturePayload(int playerId, InteractionHand hand, Stage stage) implements HornPacket {
    public enum Stage { RAISE, PULL, LOWER }

    public static final ResourceLocation ID = CreateHorns.id("bike_bell_gesture");

    public static BikeBellGesturePayload read(FriendlyByteBuf buf) {
        return new BikeBellGesturePayload(buf.readVarInt(), buf.readEnum(InteractionHand.class), buf.readEnum(Stage.class));
    }

    @Override
    public ResourceLocation id() {
        return ID;
    }

    @Override
    public void write(FriendlyByteBuf buf) {
        buf.writeVarInt(playerId);
        buf.writeEnum(hand);
        buf.writeEnum(stage);
    }
}
