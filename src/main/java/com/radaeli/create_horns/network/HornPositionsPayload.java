package com.radaeli.create_horns.network;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

import com.radaeli.create_horns.CreateHorns;
import com.radaeli.create_horns.api.HornSource;

/**
 * Server -> client: where the moving horns a player hears are (resolvers that {@code syncsPosition()}), at most
 * one packet every few ticks however many horns sound. The client uses an update (extrapolated with its velocity)
 * only when it cannot resolve the source itself, e.g. a train carriage outside entity tracking range.
 *
 * <p>On the wire, horns of the same vehicle share its identity and store positions as offsets, so decoding may
 * reorder updates.
 */
public record HornPositionsPayload(List<Update> updates) implements CustomPacketPayload {
    /** Updates per packet; the server splits larger sets. */
    public static final int MAX_UPDATES = 256;

    /** @param velocity blocks per tick */
    public record Update(HornSource source, Vec3 pos, Vec3 velocity) {}

    public static final Type<HornPositionsPayload> TYPE = new Type<>(CreateHorns.id("horn_positions"));

    private record Vehicle(ResourceLocation kind, int entityId, Optional<UUID> container) {
        static final StreamCodec<FriendlyByteBuf, Vehicle> STREAM_CODEC = StreamCodec.composite(
                ResourceLocation.STREAM_CODEC, Vehicle::kind,
                ByteBufCodecs.VAR_INT, Vehicle::entityId,
                ByteBufCodecs.optional(UUIDUtil.STREAM_CODEC), Vehicle::container,
                Vehicle::new);
    }

    public static final StreamCodec<FriendlyByteBuf, HornPositionsPayload> STREAM_CODEC =
            StreamCodec.of(HornPositionsPayload::write, HornPositionsPayload::read);

    private static void write(FriendlyByteBuf buf, HornPositionsPayload payload) {
        Map<Vehicle, List<Update>> vehicles = new LinkedHashMap<>();
        for (Update update : payload.updates) {
            HornSource source = update.source;
            vehicles.computeIfAbsent(new Vehicle(source.kind(), source.entityId(), source.container()), k -> new ArrayList<>()).add(update);
        }
        buf.writeVarInt(vehicles.size());
        vehicles.forEach((vehicle, updates) -> {
            Vehicle.STREAM_CODEC.encode(buf, vehicle);
            Vec3 origin = updates.get(0).pos;
            buf.writeVec3(origin);
            buf.writeVarInt(updates.size());
            for (Update update : updates) {
                buf.writeBlockPos(update.source.pos());
                writeFloats(buf, update.pos.subtract(origin));
                writeFloats(buf, update.velocity);
            }
        });
    }

    private static HornPositionsPayload read(FriendlyByteBuf buf) {
        List<Update> updates = new ArrayList<>();
        for (int vehicles = buf.readVarInt(); vehicles > 0; vehicles--) {
            Vehicle vehicle = Vehicle.STREAM_CODEC.decode(buf);
            Vec3 origin = buf.readVec3();
            for (int horns = buf.readVarInt(); horns > 0; horns--) {
                BlockPos pos = buf.readBlockPos();
                updates.add(new Update(new HornSource(vehicle.kind, pos, vehicle.entityId, vehicle.container),
                        origin.add(readFloats(buf)), readFloats(buf)));
            }
        }
        return new HornPositionsPayload(updates);
    }

    private static void writeFloats(FriendlyByteBuf buf, Vec3 v) {
        buf.writeFloat((float) v.x);
        buf.writeFloat((float) v.y);
        buf.writeFloat((float) v.z);
    }

    private static Vec3 readFloats(FriendlyByteBuf buf) {
        return new Vec3(buf.readFloat(), buf.readFloat(), buf.readFloat());
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
