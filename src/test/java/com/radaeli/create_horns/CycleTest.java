package com.radaeli.create_horns;

import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import com.radaeli.create_horns.api.*;
import com.radaeli.create_horns.config.HornsServerConfig;
import com.radaeli.create_horns.network.HornStartPayload;
import com.radaeli.create_horns.server.HornService;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;

import static com.radaeli.create_horns.api.HornPhase.*;
import static com.radaeli.create_horns.registry.HornDefinitions.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CycleTest extends HornFixture {
    static Stream<Arguments> notes() {
        return HornRegistry.all().stream().flatMap(h -> IntStream.range(0, h.notes().size())
                .mapToObj(i -> Arguments.of(h.name(), i)));
    }

    private void phaseFor(HornPhase phase, int duration) {
        for (int i = 0; i < duration; i++) {
            assertEquals(phase, HornService.phase(level, source), "tick " + time);
            advance(1);
        }
    }

    @ParameterizedTest(name = "{0} note {1}")
    @MethodSource("notes")
    void tapPlaysExactCycle(String id, int note) {
        var h = HornRegistry.get(CreateHorns.id(id));
        assertTrue(HornsApi.start(level, source, Vec3.ZERO, h.id(), note, HornTrigger.CLICK));
        float pitch = h.note(note).pitch();
        if (h.audioMode() == AudioMode.ONESHOT) {
            phaseFor(ONESHOT, Math.round(h.oneshotTicks() / pitch));
        } else {
            phaseFor(ATTACK, Math.round(h.startTicks() / pitch));
            phaseFor(SUSTAIN, h.minSustainTicks());
            phaseFor(RELEASE, Math.round(h.endTicks() / pitch));
        }
        assertEquals(IDLE, HornService.phase(level, source));
    }

    @Test
    void releaseAndRetrigger() {
        HornsApi.start(level, source, Vec3.ZERO, SCOOTER_BEEP.id(), 1, HornTrigger.HELD);
        phaseFor(ATTACK, 6);
        phaseFor(SUSTAIN, 20);
        HornsApi.release(level, source, false);
        phaseFor(RELEASE, 2);
        HornsApi.start(level, source, Vec3.ZERO, SCOOTER_BEEP.id(), 1, HornTrigger.HELD);
        phaseFor(ATTACK, 2);
        HornsApi.release(level, source, false);
        phaseFor(ATTACK, 4);
        phaseFor(RELEASE, 8);
        assertFalse(HornsApi.isActive(level, source));
    }

    @ParameterizedTest
    @ValueSource(strings = {"bike_bell","bulb_horn"})
    void repetitionsStopOnRelease(String id) {
        var h = HornRegistry.get(CreateHorns.id(id));
        var p = player(1);
        try (var packets = mockStatic(PacketDistributor.class)) {
            HornsApi.start(level, source, Vec3.ZERO, h.id(), 0, HornTrigger.HELD);
            float pitch = h.note(0).pitch();
            int interval = Math.round(h.oneshotRepeatTicks() / pitch);
            for (int n = 1; n <= 3; n++) {
                advance(interval - 1);
                packets.verify(() -> PacketDistributor.sendToPlayer(p, new HornStartPayload(source, h.id(),
                        Vec3.ZERO, 0, pitch, ONESHOT, 0, h.maxDistance(), h.volume(), false)), times(n));
                if (n < 3) advance(1);
            }
            HornsApi.release(level, source, false);
            advance(Math.round(h.oneshotTicks() / pitch) - interval + 1);
            assertFalse(HornsApi.isActive(level, source));
            packets.verifyNoMoreInteractions();
        }
    }

    @Test
    void colossalLimitIsLocalAndExemptsPreviews() {
        for (int i = 0; i < 8; i++)
            assertTrue(HornsApi.start(level, HornSource.fixed(UUID.randomUUID()), Vec3.ZERO, SHIP_FOGHORN.id(), 1, HornTrigger.HELD));
        assertFalse(HornsApi.start(level, source, new Vec3(128, 0, 0), AIRSHIP_TYFON.id(), 1, HornTrigger.CLICK));
        assertTrue(HornsApi.start(level, source, Vec3.ZERO, AIRSHIP_TYFON.id(), 1, HornTrigger.PREVIEW));
        HornService.stop(level, source);
        assertTrue(HornsApi.start(level, source, new Vec3(129, 0, 0), AIRSHIP_TYFON.id(), 1, HornTrigger.CLICK));
        HornService.stop(level, source);
        assertTrue(HornsApi.start(level, source, Vec3.ZERO, AIRSHIP_TYFON.id(), 1, HornTrigger.CLICK, true));
        when(level.dimension()).thenReturn(Level.NETHER);
        assertFalse(HornsApi.isActive(level, source));
        assertTrue(HornsApi.start(level, source, Vec3.ZERO, AIRSHIP_TYFON.id(), 1, HornTrigger.CLICK));
        HornService.onServerStopped(null);
        assertFalse(HornsApi.isActive(level, source));
        when(level.dimension()).thenReturn(Level.OVERWORLD);
        assertFalse(HornsApi.isActive(level, source));
    }

    @Test
    void disabledEvenWithBypass() {
        var tiers = HornsServerConfig.DISABLED_TIERS;
        var horns = HornsServerConfig.DISABLED_HORNS;
        var savedTiers = tiers.get();
        var savedHorns = horns.get();
        try {
            tiers.set(List.of(1));
            horns.set(List.of("create_horns:ship_foghorn"));
            for (var h : List.of(SCOOTER_BEEP, SHIP_FOGHORN))
                for (var trigger : HornTrigger.values())
                    assertFalse(HornsApi.start(level, source, Vec3.ZERO, h.id(), 1, trigger, true));
            assertFalse(HornsApi.isActive(level, source));
        } finally {
            tiers.set(savedTiers);
            horns.set(savedHorns);
        }
        assertTrue(HornsApi.start(level, source, Vec3.ZERO, SCOOTER_BEEP.id(), 1, HornTrigger.CLICK));
    }
}
