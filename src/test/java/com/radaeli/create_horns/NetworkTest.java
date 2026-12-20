package com.radaeli.create_horns;

import java.util.List;
import java.util.UUID;

import com.radaeli.create_horns.api.*;
import com.radaeli.create_horns.compat.CompatSetup;
import com.radaeli.create_horns.compat.network.*;
import com.radaeli.create_horns.network.*;
import com.radaeli.create_horns.server.HornService;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static com.radaeli.create_horns.api.HornPhase.*;
import static com.radaeli.create_horns.registry.HornDefinitions.*;
import static net.minecraft.world.InteractionHand.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class NetworkTest extends HornFixture {
    private static <T extends CustomPacketPayload> void roundTrip(String id, StreamCodec<FriendlyByteBuf,T> codec, T payload) {
        assertEquals(CreateHorns.id(id), payload.type().id());
        var buf = new FriendlyByteBuf(Unpooled.buffer());
        try {
            codec.encode(buf, payload);
            assertEquals(payload, codec.decode(buf));
            assertEquals(0, buf.readableBytes());
        } finally {
            buf.release();
        }
    }

    @Test
    void payloadsAndSourceIdentity() {
        var pos = new BlockPos.MutableBlockPos(-32, -11, 700);
        var block = HornSource.block(pos);
        var vehicle = HornSource.of(CreateHorns.id("contraption"), pos, 321, UUID.randomUUID());
        assertNotEquals(vehicle, HornSource.of(vehicle.kind(), pos, 321, UUID.randomUUID()));
        pos.move(1, 0, 0);
        assertEquals(new BlockPos(-32, -11, 700), block.pos());
        assertEquals(block.pos(), vehicle.pos());
        var main = HornSource.handheld(5, MAIN_HAND);
        var off = HornSource.handheld(5, OFF_HAND);
        assertNotEquals(main, off);
        player(5);
        assertEquals(PositionResolvers.resolve(level, main), PositionResolvers.resolve(level, off));
        var anchor = new Vec3(-12.25, 28, .33);
        for (var key : List.of(block, vehicle, main, off, source)) {
            roundTrip("horn_start", HornStartPayload.STREAM_CODEC, new HornStartPayload(key, TRUCK_AIRHORN.id(),
                    anchor, 3, 1.12f, SUSTAIN, 270, 160, .8f, true));
            roundTrip("horn_phase", HornPhasePayload.STREAM_CODEC, new HornPhasePayload(key, RELEASE));
            roundTrip("horn_position", HornPositionPayload.STREAM_CODEC, new HornPositionPayload(key, anchor, new Vec3(-.5, .25, 1)));
            roundTrip("horn_stop", HornStopPayload.STREAM_CODEC, new HornStopPayload(key));
        }
        roundTrip("bulb_honk", BulbHonkPayload.STREAM_CODEC, new BulbHonkPayload(321, OFF_HAND, true, 16));
        roundTrip("bulb_release", BulbReleasePayload.STREAM_CODEC, BulbReleasePayload.INSTANCE);
        roundTrip("train_whistle", TrainWhistlePayload.STREAM_CODEC, new TrainWhistlePayload(UUID.randomUUID(), true));
        roundTrip("vehicle_horn", VehicleHornPayload.STREAM_CODEC, new VehicleHornPayload(false, -1));
    }

    @Test
    void registrationDirection() {
        var event = mock(RegisterPayloadHandlersEvent.class);
        var r = mock(PayloadRegistrar.class);
        when(event.registrar("1")).thenReturn(r);
        HornNetwork.register(event);
        CompatSetup.onRegisterPayloads(event);
        verify(r).playToServer(eq(BulbReleasePayload.TYPE), same(BulbReleasePayload.STREAM_CODEC), any());
        verify(r).playToServer(eq(TrainWhistlePayload.TYPE), same(TrainWhistlePayload.STREAM_CODEC), any());
        verify(r).playToServer(eq(VehicleHornPayload.TYPE), same(VehicleHornPayload.STREAM_CODEC), any());
        verify(r).playToClient(eq(BulbHonkPayload.TYPE), same(BulbHonkPayload.STREAM_CODEC), any());
        verify(r).playToClient(eq(HornStartPayload.TYPE), same(HornStartPayload.STREAM_CODEC), any());
        verify(r).playToClient(eq(HornPhasePayload.TYPE), same(HornPhasePayload.STREAM_CODEC), any());
        verify(r).playToClient(eq(HornPositionPayload.TYPE), same(HornPositionPayload.STREAM_CODEC), any());
        verify(r).playToClient(eq(HornStopPayload.TYPE), same(HornStopPayload.STREAM_CODEC), any());
        verifyNoMoreInteractions(r);
    }

    @Test
    void lateJoinLeaveAndReconnect() {
        var stay = player(1);
        var p = player(2);
        when(level.players()).thenReturn(List.of(stay, p));
        try (var packets = mockStatic(PacketDistributor.class)) {
            when(p.position()).thenReturn(new Vec3(49, 0, 0));
            HornsApi.start(level, source, Vec3.ZERO, SCOOTER_BEEP.id(), 1, HornTrigger.HELD);
            advance(7);
            packets.verify(() -> PacketDistributor.sendToPlayer(eq(p), any(HornStartPayload.class)), never());
            when(p.position()).thenReturn(new Vec3(48, 0, 0));
            advance(1);
            packets.verify(() -> PacketDistributor.sendToPlayer(p,
                    new HornStartPayload(source, SCOOTER_BEEP.id(), Vec3.ZERO, 1, 1, SUSTAIN, 2, 32, .85f, true)));
            when(p.position()).thenReturn(new Vec3(49, 0, 0));
            advance(4);
            packets.verify(() -> PacketDistributor.sendToPlayer(p, new HornStopPayload(source)));
            when(level.players()).thenReturn(List.of(stay));
            advance(4);
            when(level.players()).thenReturn(List.of(stay, p));
            when(p.position()).thenReturn(Vec3.ZERO);
            advance(4);
            packets.verify(() -> PacketDistributor.sendToPlayer(p,
                    new HornStartPayload(source, SCOOTER_BEEP.id(), Vec3.ZERO, 1, 1, SUSTAIN, 14, 32, .85f, true)));
            packets.verify(() -> PacketDistributor.sendToPlayer(eq(stay), any(HornStartPayload.class)), times(1));
            packets.verify(() -> PacketDistributor.sendToPlayer(eq(stay), any(HornStopPayload.class)), never());
        }
    }

    @ParameterizedTest
    @CsvSource({"bike_bell,6,ONESHOT,true","bike_bell,8,ONESHOT,false","scooter_beep,4,ATTACK,true","scooter_beep,12,RELEASE,false"})
    void lateJoinWindow(String id, int age, HornPhase phase, boolean join) {
        var p = player(1);
        var h = HornRegistry.get(CreateHorns.id(id));
        time = age == 6 ? 1 : 0; // (now + startTick) must be divisible by four
        when(p.position()).thenReturn(new Vec3(100, 0, 0));
        try (var packets = mockStatic(PacketDistributor.class)) {
            HornsApi.start(level, source, Vec3.ZERO, h.id(), 1, HornTrigger.CLICK);
            advance(age - 1);
            when(p.position()).thenReturn(Vec3.ZERO);
            advance(1);
            assertEquals(phase, HornService.phase(level, source));
            packets.verify(() -> PacketDistributor.sendToPlayer(eq(p), any(HornStartPayload.class)), times(join ? 1 : 0));
        }
    }
}
