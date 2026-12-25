package com.radaeli.create_horns.network;

import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;

/** Carries every {@link HornPacket} on a channel of its own. Read on the network thread, handled on the main one. */
public final class HornNetwork {
    private HornNetwork() {}

    public static void registerServer() {
        HornPackets.SERVERBOUND.forEach(HornNetwork::serverbound);
    }

    private static <P extends HornPacket> void serverbound(HornPackets.Serverbound<P> packet) {
        ServerPlayNetworking.registerGlobalReceiver(packet.id(), (server, player, connection, buf, responses) -> {
            P message = packet.reader().apply(buf);
            server.execute(() -> packet.handler().accept(message, player));
        });
    }

    public static FriendlyByteBuf buffer(HornPacket packet) {
        FriendlyByteBuf buf = PacketByteBufs.create();
        packet.write(buf);
        return buf;
    }
}
