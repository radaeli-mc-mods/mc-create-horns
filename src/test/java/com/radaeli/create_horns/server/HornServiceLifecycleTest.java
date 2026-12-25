package com.radaeli.create_horns.server;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.radaeli.create_horns.api.AudioMode;
import com.radaeli.create_horns.api.HornDefinition;
import com.radaeli.create_horns.api.HornPhase;
import com.radaeli.create_horns.api.HornRegistry;
import com.radaeli.create_horns.api.HornSource;
import com.radaeli.create_horns.api.HornTrigger;
import com.radaeli.create_horns.api.HornsApi;
import com.radaeli.create_horns.network.HornPhasePayload;
import com.radaeli.create_horns.network.HornStartPayload;
import com.radaeli.create_horns.network.HornStopPayload;
import com.radaeli.create_horns.registry.HornDefinitions;
import com.radaeli.create_horns.registry.ModBlocks;
import com.radaeli.create_horns.testutil.ConfigTestSupport;
import com.radaeli.create_horns.testutil.HornSwap;
import com.radaeli.create_horns.testutil.PacketCapture;
import com.radaeli.create_horns.testutil.TestWorldHarness;
import com.radaeli.create_horns.tuning.BlastStyle;
import com.radaeli.create_horns.tuning.HornTuning;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Covers matrix IDs SOM-01 through SOM-06.
 */
class HornServiceLifecycleTest {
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

    static Stream<Arguments> allHornNoteCombinations() {
        List<Arguments> args = new ArrayList<>();
        for (HornDefinition def : HornRegistry.all()) {
            for (int note : new int[] {0, HornTuning.OCTAVE, HornTuning.MAX_NOTE}) {
                args.add(Arguments.of(def, new HornTuning(HornTuning.Mood.SINGLE, note, BlastStyle.NORMAL).encode()));
            }
        }
        for (HornDefinition def : List.of(HornSwap.UNTUNED, HornSwap.UNTUNED_ONESHOT)) {
            for (int i = 0; i < def.notes().size(); i++) args.add(Arguments.of(def, i));
        }
        assertEquals(51, args.size(), "Expected 51 horn x note combinations");
        return args.stream();
    }

    @ParameterizedTest(name = "{0} note {1}")
    @MethodSource("allHornNoteCombinations")
    @DisplayName("SOM-01: Exact tick transitions for every horn on its lowest, middle and highest note, and for horns without tuning")
    void som01HornNoteStateMachines(HornDefinition def, int noteIndex) {
        try (var swap = new HornSwap(def)) {
            checkStateMachine(def, noteIndex);
        }
    }

    private void checkStateMachine(HornDefinition def, int noteIndex) {
        float pitch = def.note(noteIndex).pitch();
        HornSource source = HornSource.fixed(UUID.randomUUID());
        assertTrue(HornsApi.start(world.level(), source, Vec3.ZERO, def.id(), noteIndex, HornTrigger.CLICK));

        if (def.audioMode() == AudioMode.ONESHOT) {
            int dur = Math.round(def.oneshotTicks() / Math.max(0.5f, pitch));
            assertEquals(HornPhase.ONESHOT, HornsApi.phase(world.level(), source));
            world.advance(dur - 1);
            assertEquals(HornPhase.ONESHOT, HornsApi.phase(world.level(), source));
            world.advance(1);
            assertEquals(HornPhase.IDLE, HornsApi.phase(world.level(), source));
            return;
        }

        int attack = Math.round(def.startTicks() / Math.max(0.5f, pitch));
        int minSustain = def.minSustainTicks(); // fixed, not scaled by pitch
        int release = Math.round(def.endTicks() / Math.max(0.5f, pitch));

        assertEquals(HornPhase.ATTACK, HornsApi.phase(world.level(), source));
        world.advance(attack - 1);
        assertEquals(HornPhase.ATTACK, HornsApi.phase(world.level(), source));

        world.advance(1);
        assertEquals(HornPhase.SUSTAIN, HornsApi.phase(world.level(), source));
        world.advance(minSustain - 1);
        assertEquals(HornPhase.SUSTAIN, HornsApi.phase(world.level(), source));

        world.advance(1);
        assertEquals(HornPhase.RELEASE, HornsApi.phase(world.level(), source));
        world.advance(release - 1);
        assertEquals(HornPhase.RELEASE, HornsApi.phase(world.level(), source));

        world.advance(1);
        assertEquals(HornPhase.IDLE, HornsApi.phase(world.level(), source));
    }

    @Test
    @DisplayName("SOM-02: Held sustain, release during attack vs sustain, single release packet, and re-trigger during release")
    void som02HeldAndReleaseTransitions() {
        ServerPlayer listener = world.addPlayer(UUID.randomUUID(), Vec3.ZERO);
        HornDefinition def = HornDefinitions.SCOOTER_BEEP; // 6 / 6 / 8
        HornSource source = HornSource.fixed(UUID.randomUUID());

        // Hold past minSustain, then release during SUSTAIN -> single RELEASE
        assertTrue(HornsApi.start(world.level(), source, Vec3.ZERO, def.id(), HornTuning.DEFAULT.encode(), HornTrigger.HELD));
        world.advance(20);
        assertEquals(HornPhase.SUSTAIN, HornsApi.phase(world.level(), source));
        packets.clear();
        HornsApi.release(world.level(), source, false);
        assertEquals(HornPhase.RELEASE, HornsApi.phase(world.level(), source));
        assertEquals(1, packets.ofType(HornPhasePayload.class).size());

        // Re-trigger during RELEASE restarts ATTACK without losing listeners
        packets.clear();
        assertTrue(HornsApi.start(world.level(), source, Vec3.ZERO, def.id(), HornTuning.DEFAULT.encode(), HornTrigger.HELD));
        assertEquals(HornPhase.ATTACK, HornsApi.phase(world.level(), source));
        assertFalse(packets.ofTypeFor(listener, HornStartPayload.class).isEmpty());

        // Release during ATTACK -> straight to RELEASE when attack finishes
        world.advance(2);
        HornsApi.release(world.level(), source, false);
        world.advance(4); // t=6
        assertEquals(HornPhase.RELEASE, HornsApi.phase(world.level(), source));
    }

    @Test
    @DisplayName("SOM-03: Click during attack/sustain and HELD takeover of short cycle")
    void som03RetriggerAndHeldTakeover() {
        HornDefinition def = HornDefinitions.SCOOTER_BEEP; // 6 / 6 / 8
        HornSource source = HornSource.fixed(UUID.randomUUID());

        // Click during ATTACK does not reset attack timer
        HornsApi.start(world.level(), source, Vec3.ZERO, def.id(), HornTuning.DEFAULT.encode(), HornTrigger.CLICK);
        world.advance(3);
        HornsApi.start(world.level(), source, Vec3.ZERO, def.id(), HornTuning.DEFAULT.encode(), HornTrigger.CLICK);
        world.advance(3); // total 6
        assertEquals(HornPhase.SUSTAIN, HornsApi.phase(world.level(), source));

        // Click during short-cycle SUSTAIN extends minSustain from now
        world.advance(4); // 4 ticks into sustain
        HornsApi.start(world.level(), source, Vec3.ZERO, def.id(), HornTuning.DEFAULT.encode(), HornTrigger.CLICK);
        world.advance(5); // would have ended at +2, now extends +6
        assertEquals(HornPhase.SUSTAIN, HornsApi.phase(world.level(), source));

        // HELD takes over and sustains indefinitely until released
        HornsApi.start(world.level(), source, Vec3.ZERO, def.id(), HornTuning.DEFAULT.encode(), HornTrigger.HELD);
        world.advance(30);
        assertEquals(HornPhase.SUSTAIN, HornsApi.phase(world.level(), source));
        assertTrue(HornsApi.isHeld(world.level(), source));
        HornsApi.release(world.level(), source, false);
        assertEquals(HornPhase.RELEASE, HornsApi.phase(world.level(), source));
    }

    @Test
    @DisplayName("SOM-04: Held oneshots (Bike Bell & Bulb Horn) repeat by pitch-scaled interval and finish last clip on release")
    void som04HeldOneshotRepeats() {
        world.addPlayer(UUID.randomUUID(), Vec3.ZERO);
        for (HornDefinition def : List.of(HornDefinitions.BIKE_BELL, HornDefinitions.BULB_HORN, HornSwap.UNTUNED_ONESHOT)) {
            var notes = def.isTunable() ? List.of(def.defaultNote(), HornTuning.DEFAULT.with(0, HornTuning.MAX_NOTE).encode()) : List.of(0, 1, 2);
            for (int note : notes) try (var swap = new HornSwap(def)) {
                packets.clear();
                HornSource source = HornSource.fixed(UUID.randomUUID());
                int repeat = Math.round(def.oneshotRepeatTicks() / Math.max(0.5f, def.note(note).pitch()));
                HornsApi.start(world.level(), source, Vec3.ZERO, def.id(), note, HornTrigger.HELD);
                assertEquals(1, packets.ofType(HornStartPayload.class).size());

                // 3 repeats -> 4 total starts
                world.advance(repeat * 3);
                assertEquals(4, packets.ofType(HornStartPayload.class).size());

                // Release stops further repeats and lets final clip finish
                HornsApi.release(world.level(), source, false);
                world.advance(repeat + 30);
                assertEquals(4, packets.ofType(HornStartPayload.class).size());
                assertEquals(HornPhase.IDLE, HornsApi.phase(world.level(), source));
            }
        }
    }

    @Test
    @DisplayName("SOM-05 (R3): Tier-4 concurrency cap, 128 vs 129 radius, release/self/preview/bypass/dimension exclusions, and limit 0")
    void som05Tier4ConcurrencyAntispam() {
        HornDefinition foghorn = HornDefinitions.SHIP_FOGHORN;
        List<HornSource> sources = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            HornSource s = HornSource.fixed(UUID.randomUUID());
            sources.add(s);
            assertTrue(HornsApi.start(world.level(), s, new Vec3(i, 64, 0), foghorn.id(), HornTuning.DEFAULT.encode(), HornTrigger.HELD));
        }

        // 9th at 128 blocks is rejected; at 129 blocks is accepted
        HornSource at128 = HornSource.fixed(UUID.randomUUID());
        HornSource at129 = HornSource.fixed(UUID.randomUUID());
        assertFalse(HornsApi.start(world.level(), at128, new Vec3(128, 64, 0), foghorn.id(), HornTuning.DEFAULT.encode(), HornTrigger.CLICK));
        assertTrue(HornsApi.start(world.level(), at129, new Vec3(129, 64, 0), foghorn.id(), HornTuning.DEFAULT.encode(), HornTrigger.CLICK));
        HornsApi.stop(world.level(), at129);

        // Preview and bypassAntispam succeed even when capped
        assertTrue(HornsApi.start(world.level(), at128, new Vec3(128, 64, 0), foghorn.id(), HornTuning.DEFAULT.encode(), HornTrigger.PREVIEW));
        HornsApi.stop(world.level(), at128);
        assertTrue(HornsApi.start(world.level(), at128, new Vec3(128, 64, 0), foghorn.id(), HornTuning.DEFAULT.encode(), HornTrigger.CLICK, true));
        HornsApi.stop(world.level(), at128);

        // Self re-trigger succeeds
        assertTrue(HornsApi.start(world.level(), sources.get(0), new Vec3(0, 64, 0), foghorn.id(), HornTuning.DEFAULT.encode(), HornTrigger.HELD));

        // Other dimension is independent
        TestWorldHarness nether = world.newDimension(Level.NETHER);
        assertTrue(HornsApi.start(nether.level(), HornSource.fixed(UUID.randomUUID()), new Vec3(0, 64, 0), foghorn.id(), HornTuning.DEFAULT.encode(), HornTrigger.CLICK));

        // Release excludes horn from count, freeing a slot
        world.advance(25);
        HornsApi.release(world.level(), sources.get(0), false);
        assertEquals(HornPhase.RELEASE, HornsApi.phase(world.level(), sources.get(0)));
        assertTrue(HornsApi.start(world.level(), at128, new Vec3(128, 64, 0), foghorn.id(), HornTuning.DEFAULT.encode(), HornTrigger.CLICK));

        // R3 explicit tests: 0 = unlimited, 1 = max 1, 2 = max 2
        TestWorldHarness.resetGlobalState();
        ConfigTestSupport.setServer("antispam.tier4MaxConcurrent", 0);
        for (int i = 0; i < 10; i++) {
            assertTrue(HornsApi.start(world.level(), HornSource.fixed(UUID.randomUUID()), Vec3.ZERO, foghorn.id(), HornTuning.DEFAULT.encode(), HornTrigger.HELD));
        }

        TestWorldHarness.resetGlobalState();
        ConfigTestSupport.setServer("antispam.tier4MaxConcurrent", 1);
        assertTrue(HornsApi.start(world.level(), HornSource.fixed(UUID.randomUUID()), Vec3.ZERO, foghorn.id(), HornTuning.DEFAULT.encode(), HornTrigger.HELD));
        assertFalse(HornsApi.start(world.level(), HornSource.fixed(UUID.randomUUID()), new Vec3(10, 64, 0), foghorn.id(), HornTuning.DEFAULT.encode(), HornTrigger.HELD));

        TestWorldHarness.resetGlobalState();
        ConfigTestSupport.setServer("antispam.tier4MaxConcurrent", 2);
        assertTrue(HornsApi.start(world.level(), HornSource.fixed(UUID.randomUUID()), Vec3.ZERO, foghorn.id(), HornTuning.DEFAULT.encode(), HornTrigger.HELD));
        assertTrue(HornsApi.start(world.level(), HornSource.fixed(UUID.randomUUID()), new Vec3(5, 64, 0), foghorn.id(), HornTuning.DEFAULT.encode(), HornTrigger.HELD));
        assertFalse(HornsApi.start(world.level(), HornSource.fixed(UUID.randomUUID()), new Vec3(10, 64, 0), foghorn.id(), HornTuning.DEFAULT.encode(), HornTrigger.HELD));
    }

    @Test
    @DisplayName("SOM-06: Dimension isolation, invalid source cleanup, and ServerStoppedEvent full reset")
    void som06DimensionIsolationAndCleanup() {
        TestWorldHarness nether = world.newDimension(Level.NETHER);
        world.addPlayer(UUID.randomUUID(), Vec3.ZERO);
        BlockPos samePos = new BlockPos(4, 64, 4);
        world.placeHorn(samePos, ModBlocks.get(HornDefinitions.KLAXON_HORN).defaultBlockState());
        nether.placeHorn(samePos, ModBlocks.get(HornDefinitions.KLAXON_HORN).defaultBlockState());

        HornSource blockSrc = HornSource.block(samePos);
        HornsApi.start(world.level(), blockSrc, samePos.getCenter(), HornDefinitions.KLAXON_HORN.id(), HornTuning.DEFAULT.encode(), HornTrigger.HELD);
        HornsApi.start(nether.level(), blockSrc, samePos.getCenter(), HornDefinitions.KLAXON_HORN.id(), HornTuning.DEFAULT.encode(), HornTrigger.HELD);

        // Removing block in overworld only stops overworld
        world.setBlock(samePos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
        world.advance(1);
        assertEquals(HornPhase.IDLE, HornsApi.phase(world.level(), blockSrc));
        assertEquals(HornPhase.ATTACK, HornsApi.phase(nether.level(), blockSrc));
        assertFalse(packets.ofType(HornStopPayload.class).isEmpty());

        // Killing entity stops entity source on next tick
        ServerPlayer victim = world.addPlayer(UUID.randomUUID(), Vec3.ZERO);
        HornSource entitySrc = HornSource.entity(victim.getId());
        HornsApi.start(world.level(), entitySrc, Vec3.ZERO, HornDefinitions.BIKE_BELL.id(), HornTuning.DEFAULT.encode(), HornTrigger.CLICK);
        when(victim.isAlive()).thenReturn(false);
        world.advance(1);
        assertEquals(HornPhase.IDLE, HornsApi.phase(world.level(), entitySrc));

        // ServerStopped clears all dimensions
        HornService.onServerStopped(null);
        assertEquals(HornPhase.IDLE, HornsApi.phase(nether.level(), blockSrc));
    }
}
