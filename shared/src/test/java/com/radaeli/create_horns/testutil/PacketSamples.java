package com.radaeli.create_horns.testutil;

import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;

import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.Vec3;

import com.radaeli.create_horns.CreateHorns;
import com.radaeli.create_horns.api.HornPhase;
import com.radaeli.create_horns.api.HornSource;
import com.radaeli.create_horns.compat.network.TrainWhistlePayload;
import com.radaeli.create_horns.compat.network.VehicleHornPayload;
import com.radaeli.create_horns.network.BikeBellGesturePayload;
import com.radaeli.create_horns.network.BulbHonkPayload;
import com.radaeli.create_horns.network.BulbReleasePayload;
import com.radaeli.create_horns.network.HornPacket;
import com.radaeli.create_horns.network.HornPackets;
import com.radaeli.create_horns.network.HornPhasePayload;
import com.radaeli.create_horns.network.HornPositionsPayload;
import com.radaeli.create_horns.network.HornPositionsPayload.Update;
import com.radaeli.create_horns.network.HornStartPayload;
import com.radaeli.create_horns.network.HornStopPayload;

/**
 * One packet of each kind and its bytes, recorded from version 3 of the protocol before the mod had more than one
 * loader. A different byte needs another {@link HornPackets#VERSION}.
 */
public final class PacketSamples {
    private PacketSamples() {}

    public static Map<HornPacket, String> all() {
        UUID id = new UUID(0x0123456789abcdefL, 0xfedcba9876543210L);
        HornSource block = HornSource.block(new BlockPos(-12, 70, 345));
        HornSource carriage = HornSource.of(CreateHorns.id("carriage"), new BlockPos(3, -2, 1), 300, id);
        HornSource nextHorn = HornSource.of(CreateHorns.id("carriage"), new BlockPos(5, 1, 1), 300, id);
        Vec3 at = new Vec3(-11.5, 70.5, 345.5);
        Vec3 velocity = new Vec3(0.5, 0, -0.25);
        Map<HornPacket, String> samples = new LinkedHashMap<>();
        samples.put(new HornStartPayload(block, CreateHorns.id("ship_foghorn"), at, 137, 1.25f, HornPhase.SUSTAIN, 200, 384f, 0.75f, true),
                "126372656174655f686f726e733a626c6f636bfffffd0000159046ffffffff0f00196372656174655f686f726e733a73"
                        + "6869705f666f67686f726ec0270000000000004051a00000000000407598000000000089013fa0000003c80143c00000"
                        + "3f40000001");
        samples.put(new HornPhasePayload(carriage, HornPhase.RELEASE),
                "156372656174655f686f726e733a6361727269616765000000c000001ffeac02010123456789abcdeffedcba98765432"
                        + "1004");
        samples.put(new HornStopPayload(HornSource.handheld(42, InteractionHand.OFF_HAND)),
                "136372656174655f686f726e733a656e7469747900000000000000012a00");
        samples.put(new HornPositionsPayload(List.of(
                new Update(carriage, new Vec3(100.25, 64.5, -20.75), velocity),
                new Update(nextHorn, new Vec3(102.25, 67.5, -20.75), velocity),
                new Update(block, at, Vec3.ZERO))),
                "02156372656174655f686f726e733a6361727269616765ac02010123456789abcdeffedcba9876543210405910000000"
                        + "00004050200000000000c034c0000000000002000000c000001ffe0000000000000000000000003f00000000000000be"
                        + "80000000000140000010014000000040400000000000003f00000000000000be800000126372656174655f686f726e73"
                        + "3a626c6f636bffffffff0f00c0270000000000004051a00000000000407598000000000001fffffd0000159046000000"
                        + "000000000000000000000000000000000000000000");
        samples.put(new BulbHonkPayload(300, InteractionHand.OFF_HAND, true, 6),
                "ac02010106");
        samples.put(new BikeBellGesturePayload(300, InteractionHand.MAIN_HAND, BikeBellGesturePayload.Stage.LOWER),
                "ac020002");
        samples.put(BulbReleasePayload.INSTANCE,
                "");
        samples.put(new VehicleHornPayload(true, -1),
                "01ffffffff0f");
        samples.put(new TrainWhistlePayload(id, true),
                "0123456789abcdeffedcba987654321001");
        return samples;
    }

    public static String hex(HornPacket packet) {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        try {
            packet.write(buf);
            byte[] bytes = new byte[buf.readableBytes()];
            buf.readBytes(bytes);
            return HexFormat.of().formatHex(bytes);
        } finally {
            buf.release();
        }
    }

    /** Writes the packet and reads it back with the reader registered for it. */
    public static <P extends HornPacket> P roundTrip(P packet) {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        try {
            packet.write(buf);
            HornPacket decoded = reader(packet).apply(buf);
            if (buf.isReadable()) throw new AssertionError(buf.readableBytes() + " bytes left after " + packet.id());
            if (decoded.getClass() != packet.getClass()) throw new AssertionError(packet.id() + " was read as " + decoded.getClass());
            @SuppressWarnings("unchecked")
            P same = (P) decoded;
            return same;
        } finally {
            buf.release();
        }
    }

    private static Function<FriendlyByteBuf, ? extends HornPacket> reader(HornPacket packet) {
        for (HornPackets.Clientbound<?> known : HornPackets.CLIENTBOUND) {
            if (known.id().equals(packet.id()) && known.type() == packet.getClass()) return known.reader();
        }
        for (HornPackets.Serverbound<?> known : HornPackets.SERVERBOUND) {
            if (known.id().equals(packet.id()) && known.type() == packet.getClass()) return known.reader();
        }
        throw new AssertionError(packet.id() + " is not registered");
    }

    /** Packets that do not have the recorded bytes, or do not come back the same; empty when all is well. */
    public static List<String> problems() {
        List<String> problems = new ArrayList<>();
        all().forEach((packet, expected) -> {
            String bytes = hex(packet);
            if (!bytes.equals(expected)) problems.add(packet.id() + " writes " + bytes);
            HornPacket decoded = roundTrip(packet);
            // Positions travel as offsets grouped by vehicle, so only their bytes have to match
            if (!hex(decoded).equals(expected)) problems.add(packet.id() + " comes back as " + decoded);
        });
        return problems;
    }
}
