package com.radaeli.create_horns;

import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.radaeli.create_horns.api.HornPhase;
import com.radaeli.create_horns.api.HornSource;
import com.radaeli.create_horns.api.HornTrigger;
import com.radaeli.create_horns.api.HornsApi;
import com.radaeli.create_horns.client.ClientHornManager;
import com.radaeli.create_horns.compat.VehicleHornHolds;
import com.radaeli.create_horns.compat.VehicleHornSessions;
import com.radaeli.create_horns.compat.VehicleHornSessions.Channel;
import com.radaeli.create_horns.compat.VehicleHornSessions.Target;
import com.radaeli.create_horns.content.HandheldHornItem;
import com.radaeli.create_horns.network.HornStartPayload;
import com.radaeli.create_horns.network.HornStopPayload;
import com.radaeli.create_horns.registry.HornDefinitions;
import com.radaeli.create_horns.registry.ModItems;
import com.radaeli.create_horns.server.BulbHornCycle;
import com.radaeli.create_horns.testutil.ClientTestHarness;
import com.radaeli.create_horns.testutil.ConfigTestSupport;
import com.radaeli.create_horns.testutil.PacketCapture;
import com.radaeli.create_horns.testutil.TestWorldHarness;
import com.radaeli.create_horns.tuning.HornTuning;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Covers matrix IDs EST-01 and EST-02: long-run leak checks and jitter/focus-loss stability.
 */
class StabilityAndStressTest {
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
    @DisplayName("EST-01: 100 start/hold/abandon/stop cycles leave zero leaked server or client state")
    void est01HundredCyclesZeroLeaks() {
        ServerPlayer player = world.addPlayer(UUID.randomUUID(), Vec3.ZERO);
        try (ClientTestHarness client = new ClientTestHarness()) {
            for (int i = 0; i < 100; i++) {
                HornSource src = HornSource.fixed(UUID.randomUUID());
                Target target = new Target(src, Vec3.ZERO, HornDefinitions.KLAXON_HORN.id(), 1);
                VehicleHornSessions.press(player, Channel.VEHICLE_KEY, java.util.List.of(target), p -> true);
                ClientHornManager.onStart(new HornStartPayload(src, HornDefinitions.KLAXON_HORN.id(),
                        Vec3.ZERO, HornTuning.DEFAULT.encode(), 1f, HornPhase.ATTACK, 0, 64f, 0.9f, false));
                world.advance(5);
                client.advance(5);
                if (i % 2 == 0) {
                    VehicleHornSessions.release(player, Channel.VEHICLE_KEY);
                } else {
                    world.advance(21); // expire via timeout
                }
                ClientHornManager.onStop(new HornStopPayload(src));
                world.advance(20);
                client.advance(10);
                assertEquals(HornPhase.IDLE, HornsApi.phase(world.level(), src));
                assertFalse(VehicleHornHolds.isHeld(world.level(), src));
                assertNull(ClientHornManager.stateFor(src));
            }
            assertFalse(VehicleHornSessions.isHolding(player, Channel.VEHICLE_KEY));
        }
    }

    @Test
    @DisplayName("EST-02: Dual BulbHorn and vehicle session remain stable under TPS jitter and missed release")
    void est02JitterAndMissedReleaseStability() {
        HandheldHornItem bulb = (HandheldHornItem) ModItems.hornItems().stream()
                .map(h -> h.get())
                .filter(i -> i instanceof HandheldHornItem h && h.hornDefinition() == HornDefinitions.BULB_HORN)
                .findFirst().orElseThrow();
        ServerPlayer player = world.addPlayer(UUID.randomUUID(), Vec3.ZERO);
        when(player.getItemInHand(InteractionHand.MAIN_HAND)).thenReturn(new ItemStack(bulb));
        when(player.getItemInHand(InteractionHand.OFF_HAND)).thenReturn(new ItemStack(bulb));

        // Simulate irregular TPS bursts (2, 1, 4, 3 ticks between presses)
        int[] gaps = {2, 1, 4, 3, 2, 1};
        for (int gap : gaps) {
            BulbHornCycle.press(world.level(), player, InteractionHand.MAIN_HAND);
            world.advance(gap);
        }
        // Missed release -> INPUT_TIMEOUT (6 ticks) stops further cycles cleanly
        world.advance(30);
        int countAfterTimeout = packets.ofType(com.radaeli.create_horns.network.BulbHonkPayload.class).size();
        world.advance(30);
        assertEquals(countAfterTimeout, packets.ofType(com.radaeli.create_horns.network.BulbHonkPayload.class).size());

        // Fixed source also cleans up after timeout
        HornSource fixed = HornSource.fixed(UUID.randomUUID());
        HornsApi.start(world.level(), fixed, Vec3.ZERO, HornDefinitions.SCOOTER_BEEP.id(), HornTuning.DEFAULT.encode(), HornTrigger.CLICK);
        world.advance(25);
        assertEquals(HornPhase.IDLE, HornsApi.phase(world.level(), fixed));
    }
}
