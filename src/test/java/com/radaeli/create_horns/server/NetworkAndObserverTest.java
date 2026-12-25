package com.radaeli.create_horns.server;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.radaeli.create_horns.CreateHorns;
import com.radaeli.create_horns.api.HornPhase;
import com.radaeli.create_horns.api.HornSource;
import com.radaeli.create_horns.api.HornTrigger;
import com.radaeli.create_horns.api.HornsApi;
import com.radaeli.create_horns.api.PositionResolver;
import com.radaeli.create_horns.api.PositionResolvers;
import com.radaeli.create_horns.client.ClientHornManager;
import com.radaeli.create_horns.compat.network.TrainWhistlePayload;
import com.radaeli.create_horns.compat.network.VehicleHornPayload;
import com.radaeli.create_horns.network.BulbHonkPayload;
import com.radaeli.create_horns.network.BulbReleasePayload;
import com.radaeli.create_horns.network.HornPhasePayload;
import com.radaeli.create_horns.network.HornPositionsPayload;
import com.radaeli.create_horns.network.HornPositionsPayload.Update;
import com.radaeli.create_horns.network.HornStartPayload;
import com.radaeli.create_horns.network.HornStopPayload;
import com.radaeli.create_horns.registry.HornDefinitions;
import com.radaeli.create_horns.testutil.ClientTestHarness;
import com.radaeli.create_horns.testutil.ConfigTestSupport;
import com.radaeli.create_horns.testutil.PacketCapture;
import com.radaeli.create_horns.testutil.TestWorldHarness;
import com.radaeli.create_horns.tuning.HornTuning;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Covers matrix IDs NET-01 through NET-06.
 */
class NetworkAndObserverTest {
    private TestWorldHarness world;
    private PacketCapture packets;

    @BeforeEach
    void setup() {
        ConfigTestSupport.loadDefaults();
        world = new TestWorldHarness();
        packets = new PacketCapture();
    }

    @AfterEach
    void teardown() {
        packets.close();
        TestWorldHarness.resetGlobalState();
        ConfigTestSupport.resetAll();
    }

    @Test
    @DisplayName("NET-01: All 8 payloads round-trip through STREAM_CODEC with negative coords, optional UUID, and full buffer consumption")
    void net01PayloadRoundTrip() {
        HornSource withUuid = HornSource.of(CreateHorns.id("test"), new BlockPos(-12, -64, 300), 42, UUID.randomUUID());
        HornSource noUuid = HornSource.of(HornSource.BLOCK, new BlockPos(-5, 70, -99), -1, null);

        HornStartPayload start = new HornStartPayload(withUuid, HornDefinitions.SHIP_FOGHORN.id(),
                new Vec3(-12.5, -64.25, 300.75), 2, 1.19f, HornPhase.SUSTAIN, 14, 384f, 0.95f, true);
        assertEquals(start, PacketCapture.roundTrip(start, HornStartPayload.STREAM_CODEC));
        assertEquals(HornStartPayload.TYPE, start.type());

        HornPhasePayload phase = new HornPhasePayload(noUuid, HornPhase.RELEASE);
        assertEquals(phase, PacketCapture.roundTrip(phase, HornPhasePayload.STREAM_CODEC));
        assertEquals(HornPhasePayload.TYPE, phase.type());

        // Two horns of one vehicle and one of another, in one packet
        HornSource sameVehicle = new HornSource(withUuid.kind(), new BlockPos(3, 2, -7), withUuid.entityId(), withUuid.container());
        HornPositionsPayload pos = new HornPositionsPayload(List.of(
                new Update(withUuid, new Vec3(-10.25, 64.5, 1.25), new Vec3(0.35f, -0.125f, 0.75f)),
                new Update(noUuid, new Vec3(30_000_000.5, 70, -99), Vec3.ZERO),
                new Update(sameVehicle, new Vec3(4.75, 65.5, 1.25), new Vec3(-1, 0, 0))));
        HornPositionsPayload posDecoded = PacketCapture.roundTrip(pos, HornPositionsPayload.STREAM_CODEC);
        assertEquals(3, posDecoded.updates().size());
        for (Update expected : pos.updates()) {
            Update actual = posDecoded.updates().stream().filter(u -> u.source().equals(expected.source())).findFirst().orElseThrow();
            assertEquals(0, expected.pos().distanceTo(actual.pos()), 1e-5);
            assertEquals(0, expected.velocity().distanceTo(actual.velocity()), 1e-5);
        }
        assertEquals(HornPositionsPayload.TYPE, pos.type());

        HornStopPayload stop = new HornStopPayload(noUuid);
        assertEquals(stop, PacketCapture.roundTrip(stop, HornStopPayload.STREAM_CODEC));
        assertEquals(HornStopPayload.TYPE, stop.type());

        BulbHonkPayload honk = new BulbHonkPayload(7, InteractionHand.OFF_HAND, true, 6);
        assertEquals(honk, PacketCapture.roundTrip(honk, BulbHonkPayload.STREAM_CODEC));
        assertEquals(BulbHonkPayload.TYPE, honk.type());

        BulbReleasePayload rel = BulbReleasePayload.INSTANCE;
        assertEquals(rel, PacketCapture.roundTrip(rel, BulbReleasePayload.STREAM_CODEC));
        assertEquals(BulbReleasePayload.TYPE, rel.type());

        VehicleHornPayload veh = new VehicleHornPayload(true, -1);
        assertEquals(veh, PacketCapture.roundTrip(veh, VehicleHornPayload.STREAM_CODEC));
        assertEquals(VehicleHornPayload.TYPE, veh.type());

        TrainWhistlePayload whistle = new TrainWhistlePayload(UUID.randomUUID(), false);
        assertEquals(whistle, PacketCapture.roundTrip(whistle, TrainWhistlePayload.STREAM_CODEC));
        assertEquals(TrainWhistlePayload.TYPE, whistle.type());
    }

    @Test
    @DisplayName("NET-02: HornSource key uniqueness, handheld dual-hand resolution, and immutable BlockPos")
    void net02SourceIdentityAndImmutability() {
        ServerPlayer player = world.addPlayer(UUID.randomUUID(), new Vec3(5, 64, -3));
        HornSource main = HornSource.handheld(player.getId(), InteractionHand.MAIN_HAND);
        HornSource off = HornSource.handheld(player.getId(), InteractionHand.OFF_HAND);
        assertNotEquals(main, off);
        assertEquals(PositionResolvers.resolve(world.level(), main), PositionResolvers.resolve(world.level(), off));

        HornSource c1 = HornSource.of(CreateHorns.id("contraption"), new BlockPos(1, 2, 3), 10, UUID.randomUUID());
        HornSource c2 = HornSource.of(CreateHorns.id("contraption"), new BlockPos(1, 2, 3), 11, UUID.randomUUID());
        assertNotEquals(c1, c2);

        BlockPos.MutableBlockPos mutable = new BlockPos.MutableBlockPos(4, 70, 8);
        HornSource blockSrc = HornSource.block(mutable);
        mutable.set(99, 99, 99);
        assertEquals(new BlockPos(4, 70, 8), blockSrc.pos());
    }

    @Test
    @DisplayName("NET-03: Scooter broadcast radius (48 vs 49 blocks), late sync at tick 8 (elapsed=2), and exit stop at tick 12")
    void net03ScooterBoundarySyncAndStop() {
        ServerPlayer listener = world.addPlayer(UUID.randomUUID(), new Vec3(49, 0, 0));
        HornSource src = HornSource.fixed(UUID.randomUUID());

        // Start at tick 0 -> 49 blocks > 32 + 16 = 48 -> no packet
        HornsApi.start(world.level(), src, Vec3.ZERO, HornDefinitions.SCOOTER_BEEP.id(), HornTuning.DEFAULT.encode(), HornTrigger.HELD);
        assertTrue(packets.sentTo(listener).isEmpty());

        // Tick 8: listener moves to 48 blocks -> syncs in SUSTAIN with elapsed = 2 (startTicks = 6)
        world.advance(7);
        world.movePlayer(listener, new Vec3(48, 0, 0));
        world.tickServer(); // tick 8 (0 % 4 == 0)
        List<HornStartPayload> starts = packets.ofTypeFor(listener, HornStartPayload.class);
        assertEquals(1, starts.size());
        assertTrue(starts.get(0).sync());
        assertEquals(HornPhase.SUSTAIN, starts.get(0).phase());
        assertEquals(2, starts.get(0).elapsed());

        // Tick 12: listener moves back to 49 blocks -> receives HornStopPayload
        world.advance(3);
        world.movePlayer(listener, new Vec3(49, 0, 0));
        world.tickServer(); // tick 12
        assertEquals(1, packets.ofTypeFor(listener, HornStopPayload.class).size());
    }

    @Test
    @DisplayName("NET-04: Late-join rules for ATTACK, SUSTAIN, RELEASE, and ONESHOT (<=6 vs >6 ticks)")
    void net04LateJoinRules() {
        ServerPlayer listener = world.addPlayer(UUID.randomUUID(), new Vec3(200, 0, 0));

        // 1. ONESHOT (Bike Bell = 19 ticks): join at tick 4 (<=6) accepted; join at tick 8 (>6) rejected
        HornSource bell1 = HornSource.fixed(UUID.randomUUID());
        HornsApi.start(world.level(), bell1, Vec3.ZERO, HornDefinitions.BIKE_BELL.id(), HornTuning.DEFAULT.encode(), HornTrigger.CLICK);
        world.advance(3);
        world.movePlayer(listener, Vec3.ZERO);
        world.tickServer(); // tick 4
        assertEquals(1, packets.ofTypeFor(listener, HornStartPayload.class).size());

        packets.clear();
        world.movePlayer(listener, new Vec3(200, 0, 0));
        HornSource bell2 = HornSource.fixed(UUID.randomUUID());
        HornsApi.start(world.level(), bell2, Vec3.ZERO, HornDefinitions.BIKE_BELL.id(), HornTuning.DEFAULT.encode(), HornTrigger.CLICK);
        world.advance(7);
        world.movePlayer(listener, Vec3.ZERO);
        world.tickServer(); // +8 ticks
        assertTrue(packets.ofTypeFor(listener, HornStartPayload.class).isEmpty());

        // 2. RELEASE never admits late-join
        HornSource fog = HornSource.fixed(UUID.randomUUID());
        world.movePlayer(listener, new Vec3(401, 0, 0));
        HornsApi.start(world.level(), fog, Vec3.ZERO, HornDefinitions.SHIP_FOGHORN.id(), HornTuning.DEFAULT.encode(), HornTrigger.CLICK);
        // Joining during ATTACK past half (startTicks=16 -> elapsed=10 > 8) jumps straight to SUSTAIN on client
        try (ClientTestHarness client = new ClientTestHarness()) {
            ClientHornManager.onStart(new HornStartPayload(fog, HornDefinitions.SHIP_FOGHORN.id(),
                    Vec3.ZERO, HornTuning.DEFAULT.encode(), 1f, HornPhase.ATTACK, 10, 384f, 1f, true));
            client.tickClient();
            assertEquals(HornPhase.SUSTAIN, ClientHornManager.stateFor(fog).phase());
        }
        world.advance(40); // now in RELEASE (16 + 24 = 40)
        assertEquals(HornPhase.RELEASE, HornsApi.phase(world.level(), fog));
        world.movePlayer(listener, Vec3.ZERO);
        world.advance(4);
        assertTrue(packets.ofTypeFor(listener, HornStartPayload.class).isEmpty());
    }

    @Test
    @DisplayName("NET-05: Moving source position sync (4 blocks in 4 ticks -> vel=1), <0.05 threshold, and client extrapolation")
    void net05MovingSourcePositionSync() {
        ResourceLocation movingKind = CreateHorns.id("test_moving");
        Vec3[] serverPos = {Vec3.ZERO};
        PositionResolvers.register(movingKind, new PositionResolver() {
            @Override
            public Vec3 resolve(Level level, HornSource source) { return serverPos[0]; }
            @Override
            public boolean syncsPosition() { return true; }
        });

        ServerPlayer listener = world.addPlayer(UUID.randomUUID(), Vec3.ZERO);
        HornSource src = HornSource.of(movingKind, BlockPos.ZERO, 1, null);
        HornsApi.start(world.level(), src, Vec3.ZERO, HornDefinitions.KLAXON_HORN.id(), HornTuning.DEFAULT.encode(), HornTrigger.HELD);

        // Move 4 blocks over 4 ticks -> velocity (1, 0, 0)
        serverPos[0] = new Vec3(4, 0, 0);
        world.advance(4);
        List<Update> posPackets = positionsFor(listener);
        assertEquals(1, posPackets.size());
        assertEquals(new Vec3(4, 0, 0), posPackets.get(0).pos());
        assertEquals(1.0, posPackets.get(0).velocity().x, 1e-5);

        // Slowing below the 0.05-block threshold sends one last update, so clients stop extrapolating
        packets.clear();
        serverPos[0] = new Vec3(4.04, 0, 0);
        world.advance(4);
        posPackets = positionsFor(listener);
        assertEquals(1, posPackets.size());
        assertEquals(0.01, posPackets.get(0).velocity().x, 1e-5);

        // Resting after that stays silent
        packets.clear();
        world.advance(20);
        assertTrue(positionsFor(listener).isEmpty());

        // Client extrapolates when local resolver returns null
        try (ClientTestHarness client = new ClientTestHarness()) {
            PositionResolvers.register(movingKind, new PositionResolver() {
                @Override
                public Vec3 resolve(Level level, HornSource source) { return null; }
                @Override
                public boolean syncsPosition() { return true; }
            });
            ClientHornManager.onStart(new HornStartPayload(src, HornDefinitions.KLAXON_HORN.id(),
                    new Vec3(4, 0, 0), HornTuning.DEFAULT.encode(), 1f, HornPhase.SUSTAIN, 0, 64f, 0.9f, false));
            ClientHornManager.onPositions(new HornPositionsPayload(List.of(new Update(src, new Vec3(10, 0, 0), new Vec3(1, 0, 0)))));
            client.tickClient();
            assertEquals(HornPhase.SUSTAIN, ClientHornManager.stateFor(src).phase());
        }
    }

    private List<Update> positionsFor(ServerPlayer player) {
        return packets.ofTypeFor(player, HornPositionsPayload.class).stream().flatMap(p -> p.updates().stream()).toList();
    }

    /** Moving source only the server can resolve, like a carriage outside the client's tracking range. */
    private HornSource serverOnlySource(String name, Vec3[] serverPos) {
        ResourceLocation kind = CreateHorns.id(name);
        PositionResolvers.register(kind, new PositionResolver() {
            @Override
            public Vec3 resolve(Level level, HornSource source) { return level == world.level() ? serverPos[0] : null; }
            @Override
            public boolean syncsPosition() { return true; }
        });
        return HornSource.of(kind, BlockPos.ZERO, 1, null);
    }

    @Test
    @DisplayName("NET-08: A source that stops outside client tracking stops on the client too, even if updates cease")
    void net08StoppedSourceDoesNotDrift() {
        Vec3[] serverPos = {Vec3.ZERO};
        HornSource src = serverOnlySource("test_stopping", serverPos);
        ServerPlayer listener = world.addPlayer(UUID.randomUUID(), Vec3.ZERO);
        HornsApi.start(world.level(), src, Vec3.ZERO, HornDefinitions.SHIP_FOGHORN.id(), HornTuning.DEFAULT.encode(), HornTrigger.HELD);
        try (ClientTestHarness client = new ClientTestHarness()) {
            ClientHornManager.onStart(new HornStartPayload(src, HornDefinitions.SHIP_FOGHORN.id(),
                    Vec3.ZERO, HornTuning.DEFAULT.encode(), 1f, HornPhase.SUSTAIN, 0, 384f, 1f, false));
            for (int t = 1; t <= 38; t++) {
                if (t <= 8) serverPos[0] = new Vec3(t, 0, 0);
                packets.clear();
                world.advance(1);
                ClientHornManager.onPositions(new HornPositionsPayload(positionsFor(listener)));
                client.tickClient();
            }
            assertEquals(8.0, client.playedSounds().get(0).getX(), 0.05);

            // Updates cease while it still moves (lag, lost tracking): extrapolation is bounded
            ClientHornManager.onPositions(new HornPositionsPayload(List.of(new Update(src, new Vec3(8, 0, 0), new Vec3(1, 0, 0)))));
            client.advance(60);
            assertEquals(18.0, client.playedSounds().get(0).getX(), 0.05);
        }
    }

    @Test
    @DisplayName("NET-10: 300 moving horns cost each listener at most 2 packets per 4 ticks, whoever started when")
    void net10PositionsAreBatched() {
        Vec3[] serverPos = {Vec3.ZERO};
        ResourceLocation kind = serverOnlySource("test_batched", serverPos).kind();
        ServerPlayer near = world.addPlayer(UUID.randomUUID(), Vec3.ZERO);
        ServerPlayer far = world.addPlayer(UUID.randomUUID(), new Vec3(5000, 0, 0));
        for (int i = 0; i < 300; i++) {
            HornsApi.start(world.level(), HornSource.of(kind, new BlockPos(i, 0, 0), 1, null), Vec3.ZERO,
                    HornDefinitions.DIESEL_TRAIN_HORN.id(), HornTuning.DEFAULT.encode(), HornTrigger.HELD);
            if (i % 100 == 0) world.advance(1); // staggered starts still share the sampling tick
        }
        for (int window = 0; window < 5; window++) {
            packets.clear();
            for (int t = 0; t < 4; t++) {
                serverPos[0] = serverPos[0].add(1, 0, 0);
                world.advance(1);
            }
            List<HornPositionsPayload> sent = packets.ofTypeFor(near, HornPositionsPayload.class);
            assertEquals(2, sent.size());
            assertEquals(300, positionsFor(near).stream().map(Update::source).distinct().count());
            assertTrue(positionsFor(far).isEmpty());
        }
    }

    @Test
    @DisplayName("EST-03: 100 horns on 10 vehicles with 8 listeners: one position packet each per 4 ticks, no other steady traffic")
    void est03ServerTraffic() {
        Map<Integer, Vec3> vehicles = new HashMap<>();
        ResourceLocation kind = CreateHorns.id("test_fleet");
        PositionResolvers.register(kind, new PositionResolver() {
            @Override
            public Vec3 resolve(Level level, HornSource source) { return vehicles.get(source.entityId()); }
            @Override
            public boolean syncsPosition() { return true; }
        });
        List<ServerPlayer> listeners = new ArrayList<>();
        for (int i = 0; i < 8; i++) listeners.add(world.addPlayer(UUID.randomUUID(), new Vec3(i * 10, 0, 0)));
        List<HornSource> sources = new ArrayList<>();
        for (int i = 0; i < 100; i++) {
            int vehicle = i % 10;
            vehicles.put(vehicle, new Vec3(0, 0, vehicle * 5));
            HornSource src = HornSource.of(kind, new BlockPos(i, 0, 0), vehicle, null);
            sources.add(src);
            assertTrue(HornsApi.start(world.level(), src, Vec3.ZERO, HornDefinitions.DIESEL_TRAIN_HORN.id(), HornTuning.DEFAULT.encode(), HornTrigger.HELD));
        }
        world.advance(40); // past every attack
        packets.clear();
        for (int t = 0; t < 40; t++) {
            vehicles.replaceAll((id, pos) -> pos.add(1.4, 0, 0));
            world.advance(1);
        }
        for (ServerPlayer listener : listeners) {
            assertEquals(10, packets.sentTo(listener).size());
            assertEquals(10, packets.ofTypeFor(listener, HornPositionsPayload.class).size());
        }
        sources.forEach(s -> HornsApi.release(world.level(), s, false));
        world.advance(80);
        for (HornSource s : sources) assertEquals(HornPhase.IDLE, HornsApi.phase(world.level(), s));
        packets.clear();
        world.advance(40);
        assertTrue(packets.all().isEmpty());
    }

    @Test
    @DisplayName("NET-09: Velocity of a very slow source is measured between consecutive samples, not accumulated")
    void net09SlowSourceVelocity() {
        Vec3[] serverPos = {Vec3.ZERO};
        HornSource src = serverOnlySource("test_slow", serverPos);
        ServerPlayer listener = world.addPlayer(UUID.randomUUID(), Vec3.ZERO);
        HornsApi.start(world.level(), src, Vec3.ZERO, HornDefinitions.SHIP_FOGHORN.id(), HornTuning.DEFAULT.encode(), HornTrigger.HELD);
        for (int t = 1; t <= 40; t++) {
            serverPos[0] = new Vec3(t * 0.005, 0, 0);
            world.advance(1);
        }
        List<Update> sent = positionsFor(listener);
        assertFalse(sent.isEmpty());
        for (Update p : sent) assertEquals(0.005, p.velocity().x, 1e-5);
    }

    @Test
    @DisplayName("NET-06: Listener disconnect/dimension switch/reconnect leaves other listener unaffected and clears old voices")
    void net06ListenerReconnectAndDimensionSwitch() {
        ServerPlayer playerA = world.addPlayer(UUID.randomUUID(), Vec3.ZERO);
        ServerPlayer playerB = world.addPlayer(UUID.randomUUID(), Vec3.ZERO);
        HornSource src = HornSource.fixed(UUID.randomUUID());

        HornsApi.start(world.level(), src, Vec3.ZERO, HornDefinitions.SCOOTER_BEEP.id(), HornTuning.DEFAULT.encode(), HornTrigger.HELD);
        world.advance(8); // SUSTAIN
        assertEquals(1, packets.ofTypeFor(playerA, HornStartPayload.class).size());
        assertEquals(1, packets.ofTypeFor(playerB, HornStartPayload.class).size());

        // Player A leaves and reconnects
        world.removePlayer(playerA);
        world.advance(4);
        packets.clear();
        world.addPlayer(playerA.getUUID(), Vec3.ZERO);
        // Re-register same playerA instance to verify packet sent to A
        world.removePlayer(world.level().players().get(world.level().players().size() - 1));
        ServerPlayer playerARejoined = world.addPlayer(playerA.getUUID(), Vec3.ZERO);
        world.advance(4);
        assertEquals(1, packets.ofTypeFor(playerARejoined, HornStartPayload.class).size());
        assertTrue(packets.ofTypeFor(playerARejoined, HornStartPayload.class).get(0).sync());
        assertTrue(packets.ofTypeFor(playerB, HornStartPayload.class).isEmpty());

        // Client switching level clears old voices
        try (ClientTestHarness client = new ClientTestHarness()) {
            ClientHornManager.onStart(new HornStartPayload(src, HornDefinitions.SCOOTER_BEEP.id(),
                    Vec3.ZERO, HornTuning.DEFAULT.encode(), 1f, HornPhase.SUSTAIN, 0, 32f, 0.85f, false));
            assertNotNull(ClientHornManager.stateFor(src));
            client.switchLevel();
            client.tickClient();
            assertNull(ClientHornManager.stateFor(src));
        }
    }
}
