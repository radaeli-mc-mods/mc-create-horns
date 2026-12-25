package com.radaeli.create_horns.network;

import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Function;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

import com.radaeli.create_horns.CreateHorns;
import com.radaeli.create_horns.client.HornClientPackets;

/** Carries every {@link HornPacket} on one channel. Handlers run on the main thread. */
public final class HornNetwork {
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(CreateHorns.id("main"),
            () -> HornPackets.VERSION, HornPackets.VERSION::equals, HornPackets.VERSION::equals);

    private static int messages;

    private HornNetwork() {}

    public static void register() {
        HornPackets.CLIENTBOUND.forEach(HornNetwork::clientbound);
        HornPackets.SERVERBOUND.forEach(HornNetwork::serverbound);
    }

    private static <P extends HornPacket> void clientbound(HornPackets.Clientbound<P> packet) {
        message(packet.type(), packet.reader(), NetworkDirection.PLAY_TO_CLIENT, (message, context) -> HornClientPackets.handle(message));
    }

    private static <P extends HornPacket> void serverbound(HornPackets.Serverbound<P> packet) {
        message(packet.type(), packet.reader(), NetworkDirection.PLAY_TO_SERVER, (message, context) -> {
            if (context.getSender() != null) packet.handler().accept(message, context.getSender());
        });
    }

    private static <P extends HornPacket> void message(Class<P> type, Function<FriendlyByteBuf, P> reader, NetworkDirection direction,
                                                       BiConsumer<P, NetworkEvent.Context> handler) {
        CHANNEL.registerMessage(messages++, type, HornPacket::write, reader, (message, context) -> {
            context.get().enqueueWork(() -> handler.accept(message, context.get()));
            context.get().setPacketHandled(true);
        }, Optional.of(direction));
    }
}
