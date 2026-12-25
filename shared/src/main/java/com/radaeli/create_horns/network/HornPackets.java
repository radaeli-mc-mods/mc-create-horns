package com.radaeli.create_horns.network;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import com.radaeli.create_horns.compat.VehicleHornKeyHandler;
import com.radaeli.create_horns.compat.create.TrainHornEvents;
import com.radaeli.create_horns.compat.network.TrainWhistlePayload;
import com.radaeli.create_horns.compat.network.VehicleHornPayload;
import com.radaeli.create_horns.server.BulbHornCycle;

/** Every packet of the mod, for the loaders to register. What the client does with its own is in {@code HornClientPackets}. */
public final class HornPackets {
    /** Both sides must have the same. */
    public static final String VERSION = "3";

    public record Clientbound<P extends HornPacket>(ResourceLocation id, Class<P> type, Function<FriendlyByteBuf, P> reader) {}

    /** @param handler runs on the server thread */
    public record Serverbound<P extends HornPacket>(ResourceLocation id, Class<P> type, Function<FriendlyByteBuf, P> reader,
                                                    BiConsumer<P, ServerPlayer> handler) {}

    public static final List<Clientbound<?>> CLIENTBOUND = List.of(
            new Clientbound<>(BikeBellGesturePayload.ID, BikeBellGesturePayload.class, BikeBellGesturePayload::read),
            new Clientbound<>(BulbHonkPayload.ID, BulbHonkPayload.class, BulbHonkPayload::read),
            new Clientbound<>(HornStartPayload.ID, HornStartPayload.class, HornStartPayload::read),
            new Clientbound<>(HornPhasePayload.ID, HornPhasePayload.class, HornPhasePayload::read),
            new Clientbound<>(HornStopPayload.ID, HornStopPayload.class, HornStopPayload::read),
            new Clientbound<>(HornPositionsPayload.ID, HornPositionsPayload.class, HornPositionsPayload::read));

    public static final List<Serverbound<?>> SERVERBOUND = List.of(
            new Serverbound<>(BulbReleasePayload.ID, BulbReleasePayload.class, BulbReleasePayload::read,
                    (packet, player) -> BulbHornCycle.release(player)),
            new Serverbound<>(VehicleHornPayload.ID, VehicleHornPayload.class, VehicleHornPayload::read,
                    (packet, player) -> VehicleHornKeyHandler.handle(player, packet)),
            new Serverbound<>(TrainWhistlePayload.ID, TrainWhistlePayload.class, TrainWhistlePayload::read,
                    (packet, player) -> TrainHornEvents.onWhistle(player, packet.trainId(), packet.honk())));

    private HornPackets() {}
}
