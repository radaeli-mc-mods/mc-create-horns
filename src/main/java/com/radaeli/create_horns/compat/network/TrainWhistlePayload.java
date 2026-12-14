package com.radaeli.create_horns.compat.network;

import java.util.UUID;

import net.minecraft.core.UUIDUtil;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import com.radaeli.create_horns.CreateHorns;

/**
 * Client -> server: the driver's train whistle, mirroring Create's {@code HonkPacket.Serverbound}
 * ({@code honk = true} on press and every 5 ticks while held, {@code false} on release).
 */
public record TrainWhistlePayload(UUID trainId, boolean honk) implements CustomPacketPayload {
    public static final Type<TrainWhistlePayload> TYPE = new Type<>(CreateHorns.id("train_whistle"));

    public static final StreamCodec<FriendlyByteBuf, TrainWhistlePayload> STREAM_CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, TrainWhistlePayload::trainId,
            ByteBufCodecs.BOOL, TrainWhistlePayload::honk,
            TrainWhistlePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
