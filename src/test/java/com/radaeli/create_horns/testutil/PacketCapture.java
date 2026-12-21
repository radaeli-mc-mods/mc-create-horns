package com.radaeli.create_horns.testutil;

import java.util.ArrayList;
import java.util.List;

import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Captures payloads sent via {@link PacketDistributor} during unit tests and provides a {@link FriendlyByteBuf}
 * round-trip helper to verify {@link StreamCodec} serialization and full buffer consumption.
 */
public final class PacketCapture implements AutoCloseable {
    public record SentPacket(@Nullable Object target, CustomPacketPayload payload, String method) {}

    private final List<SentPacket> packets = new ArrayList<>();
    private final MockedStatic<PacketDistributor> distributor;

    public PacketCapture() {
        this.distributor = Mockito.mockStatic(PacketDistributor.class, invocation -> {
            String name = invocation.getMethod().getName();
            Object[] args = invocation.getArguments();
            if ("sendToPlayer".equals(name) || "sendToPlayersTrackingEntityAndSelf".equals(name)
                    || "sendToPlayersTrackingEntity".equals(name)) {
                Object target = args[0];
                if (args[1] instanceof CustomPacketPayload p) packets.add(new SentPacket(target, p, name));
                if (args.length > 2 && args[2] instanceof CustomPacketPayload[] extra) {
                    for (CustomPacketPayload p : extra) packets.add(new SentPacket(target, p, name));
                }
            } else if ("sendToServer".equals(name)) {
                if (args[0] instanceof CustomPacketPayload p) packets.add(new SentPacket(null, p, name));
                if (args.length > 1 && args[1] instanceof CustomPacketPayload[] extra) {
                    for (CustomPacketPayload p : extra) packets.add(new SentPacket(null, p, name));
                }
            }
            return null;
        });
    }

    public List<SentPacket> all() {
        return List.copyOf(packets);
    }

    public List<CustomPacketPayload> sentTo(ServerPlayer player) {
        return packets.stream()
                .filter(p -> p.target() == player)
                .map(SentPacket::payload)
                .toList();
    }

    public List<CustomPacketPayload> serverbound() {
        return packets.stream()
                .filter(p -> "sendToServer".equals(p.method()))
                .map(SentPacket::payload)
                .toList();
    }

    public <T extends CustomPacketPayload> List<T> ofType(Class<T> type) {
        return packets.stream()
                .map(SentPacket::payload)
                .filter(type::isInstance)
                .map(type::cast)
                .toList();
    }

    public <T extends CustomPacketPayload> List<T> ofTypeFor(ServerPlayer player, Class<T> type) {
        return packets.stream()
                .filter(p -> p.target() == player)
                .map(SentPacket::payload)
                .filter(type::isInstance)
                .map(type::cast)
                .toList();
    }

    public void clear() {
        packets.clear();
    }

    public static <P extends CustomPacketPayload> P roundTrip(P payload, StreamCodec<FriendlyByteBuf, P> codec) {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        try {
            codec.encode(buf, payload);
            P decoded = codec.decode(buf);
            assertEquals(0, buf.readableBytes(), () -> "Unconsumed bytes after decoding " + payload.type().id());
            return decoded;
        } finally {
            buf.release();
        }
    }

    @Override
    public void close() {
        distributor.close();
    }
}
