package com.radaeli.create_horns.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;

import com.radaeli.create_horns.CreateHorns;
import com.radaeli.create_horns.api.HornSource;

/**
 * Server -> client: current position of a moving horn whose resolver {@code syncsPosition()}, sent to its
 * listeners every few ticks while it sounds. The client uses it (extrapolated with {@code velocity}, in blocks
 * per tick) only when it cannot resolve the source itself, e.g. a train carriage outside entity tracking range.
 */
public record HornPositionPayload(HornSource source, Vec3 pos, Vec3 velocity) implements CustomPacketPayload {
    public static final Type<HornPositionPayload> TYPE = new Type<>(CreateHorns.id("horn_position"));

    public static final StreamCodec<FriendlyByteBuf, HornPositionPayload> STREAM_CODEC = StreamCodec.of(
            (buf, p) -> {
                HornSource.STREAM_CODEC.encode(buf, p.source);
                buf.writeDouble(p.pos.x);
                buf.writeDouble(p.pos.y);
                buf.writeDouble(p.pos.z);
                buf.writeFloat((float) p.velocity.x);
                buf.writeFloat((float) p.velocity.y);
                buf.writeFloat((float) p.velocity.z);
            },
            buf -> new HornPositionPayload(HornSource.STREAM_CODEC.decode(buf),
                    new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble()),
                    new Vec3(buf.readFloat(), buf.readFloat(), buf.readFloat())));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
