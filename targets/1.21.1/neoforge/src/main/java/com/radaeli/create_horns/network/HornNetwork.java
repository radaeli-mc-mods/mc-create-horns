package com.radaeli.create_horns.network;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import com.radaeli.create_horns.client.HornClientPackets;

/** Carries every {@link HornPacket} in an envelope of its own type. Handlers run on the main thread. */
public final class HornNetwork {
    private record Envelope<P extends HornPacket>(Type<Envelope<P>> type, P packet) implements CustomPacketPayload {}

    private static final Map<ResourceLocation, CustomPacketPayload.Type<?>> TYPES = new HashMap<>();

    private HornNetwork() {}

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(HornPackets.VERSION);
        HornPackets.CLIENTBOUND.forEach(packet -> clientbound(registrar, packet));
        HornPackets.SERVERBOUND.forEach(packet -> serverbound(registrar, packet));
    }

    private static <P extends HornPacket> void clientbound(PayloadRegistrar registrar, HornPackets.Clientbound<P> packet) {
        CustomPacketPayload.Type<Envelope<P>> type = type(packet.id());
        registrar.playToClient(type, codec(type, packet.reader()), (payload, context) -> HornClientPackets.handle(payload.packet()));
    }

    private static <P extends HornPacket> void serverbound(PayloadRegistrar registrar, HornPackets.Serverbound<P> packet) {
        CustomPacketPayload.Type<Envelope<P>> type = type(packet.id());
        registrar.playToServer(type, codec(type, packet.reader()),
                (payload, context) -> packet.handler().accept(payload.packet(), (ServerPlayer) context.player()));
    }

    public static CustomPacketPayload payload(HornPacket packet) {
        return new Envelope<>(type(packet.id()), packet);
    }

    @SuppressWarnings("unchecked")
    private static <P extends HornPacket> CustomPacketPayload.Type<Envelope<P>> type(ResourceLocation id) {
        return (CustomPacketPayload.Type<Envelope<P>>) TYPES.computeIfAbsent(id, CustomPacketPayload.Type<Envelope<P>>::new);
    }

    private static <P extends HornPacket> StreamCodec<FriendlyByteBuf, Envelope<P>> codec(
            CustomPacketPayload.Type<Envelope<P>> type, Function<FriendlyByteBuf, P> reader) {
        return StreamCodec.of((buf, payload) -> payload.packet().write(buf), buf -> new Envelope<>(type, reader.apply(buf)));
    }
}
