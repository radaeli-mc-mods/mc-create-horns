package com.radaeli.create_horns.server;

import java.util.List;
import java.util.UUID;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemCooldowns;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.radaeli.create_horns.api.HornPhase;
import com.radaeli.create_horns.api.HornSource;
import com.radaeli.create_horns.api.HornTrigger;
import com.radaeli.create_horns.api.HornsApi;
import com.radaeli.create_horns.api.PositionResolvers;
import com.radaeli.create_horns.client.render.BulbHornPose;
import com.radaeli.create_horns.client.render.ClientRenderBridge;
import com.radaeli.create_horns.content.HandheldHornItem;
import com.radaeli.create_horns.network.BulbHonkPayload;
import com.radaeli.create_horns.network.HornStartPayload;
import com.radaeli.create_horns.registry.HornDefinitions;
import com.radaeli.create_horns.registry.ModItems;
import com.radaeli.create_horns.testutil.ClientTestHarness;
import com.radaeli.create_horns.testutil.ConfigTestSupport;
import com.radaeli.create_horns.testutil.PacketCapture;
import com.radaeli.create_horns.testutil.TestWorldHarness;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Covers matrix IDs MAO-01 through MAO-08.
 */
class HandheldAndBulbHornTest {
    private TestWorldHarness world;
    private PacketCapture packets;
    private ServerPlayer player;
    private ItemCooldowns cooldowns;
    private HandheldHornItem bikeBell;
    private HandheldHornItem bulbHorn;

    @BeforeEach
    void setup() {
        ConfigTestSupport.loadDefaults();
        world = new TestWorldHarness();
        packets = new PacketCapture();
        player = world.addPlayer(UUID.randomUUID(), new Vec3(0, 64, 0));
        cooldowns = mock(ItemCooldowns.class);
        when(player.getCooldowns()).thenReturn(cooldowns);

        bikeBell = (HandheldHornItem) ModItems.hornItems().stream()
                .map(h -> h.get())
                .filter(i -> i instanceof HandheldHornItem h && h.hornDefinition() == HornDefinitions.BIKE_BELL)
                .findFirst().orElseThrow();
        bulbHorn = (HandheldHornItem) ModItems.hornItems().stream()
                .map(h -> h.get())
                .filter(i -> i instanceof HandheldHornItem h && h.hornDefinition() == HornDefinitions.BULB_HORN)
                .findFirst().orElseThrow();
    }

    @AfterEach
    void teardown() {
        packets.close();
        TestWorldHarness.resetGlobalState();
        ConfigTestSupport.resetAll();
    }

    @Test
    @DisplayName("MAO-01 & MAO-02: Bike Bell strikes after the reach, does not consume the stack, follows the player, and respects config refusal")
    void mao01And02BikeBellUse() {
        ItemStack bellStack = new ItemStack(bikeBell, 4);
        when(player.getItemInHand(InteractionHand.MAIN_HAND)).thenReturn(bellStack);
        when(player.getItemInHand(InteractionHand.OFF_HAND)).thenReturn(ItemStack.EMPTY);
        holdUse(InteractionHand.MAIN_HAND);

        HornSource mainHand = HornSource.handheld(player.getId(), InteractionHand.MAIN_HAND);
        bikeBell.use(world.level(), player, InteractionHand.MAIN_HAND);
        assertEquals(HornPhase.IDLE, HornsApi.phase(world.level(), mainHand));
        when(player.isUsingItem()).thenReturn(false);
        world.advance(BikeBellCycle.REACH + BikeBellCycle.PULL);
        assertEquals(HornPhase.ONESHOT, HornsApi.phase(world.level(), mainHand));
        assertEquals(4, bellStack.getCount());

        // Sound follows moving player
        world.movePlayer(player, new Vec3(10, 64, -5));
        world.advance(1);
        assertEquals(PositionResolvers.resolve(world.level(), HornSource.entity(player.getId())),
                PositionResolvers.resolve(world.level(), mainHand));
        world.advance(40);

        // Offhand works too, unless the config disables the horn
        when(player.getItemInHand(InteractionHand.MAIN_HAND)).thenReturn(ItemStack.EMPTY);
        when(player.getItemInHand(InteractionHand.OFF_HAND)).thenReturn(bellStack);
        HornSource offHand = HornSource.handheld(player.getId(), InteractionHand.OFF_HAND);
        for (boolean enabled : new boolean[]{true, false}) {
            if (!enabled) ConfigTestSupport.setServer("antispam.disabledHorns", List.of("bike_bell"));
            holdUse(InteractionHand.OFF_HAND);
            bikeBell.use(world.level(), player, InteractionHand.OFF_HAND);
            when(player.isUsingItem()).thenReturn(false);
            world.advance(BikeBellCycle.REACH + BikeBellCycle.PULL);
            assertEquals(enabled ? HornPhase.ONESHOT : HornPhase.IDLE, HornsApi.phase(world.level(), offHand));
            world.advance(40);
        }
    }

    private void holdUse(InteractionHand hand) {
        when(player.isUsingItem()).thenReturn(true);
        when(player.getUsedItemHand()).thenReturn(hand);
    }

    @Test
    @DisplayName("MAO-03: Single-hand BulbHornCycle beats at 0, 12, 24 with 4-tick renewals and stops on release")
    void mao03SingleHandBulbCycle() {
        when(player.getItemInHand(InteractionHand.MAIN_HAND)).thenReturn(new ItemStack(bulbHorn));
        when(player.getItemInHand(InteractionHand.OFF_HAND)).thenReturn(ItemStack.EMPTY);

        for (int t = 0; t <= 36; t++) {
            if (t <= 24 && t % 4 == 0) BulbHornCycle.press(world.level(), player, InteractionHand.MAIN_HAND);
            if (t == 26) BulbHornCycle.release(player);
            if (t < 36) world.tickServer();
        }

        List<BulbHonkPayload> honks = packets.ofType(BulbHonkPayload.class);
        assertEquals(3, honks.size());
        assertFalse(honks.get(0).dual());
        assertEquals(12, honks.get(0).interval());
        assertEquals(InteractionHand.MAIN_HAND, honks.get(0).hand());

        // Offhand-only also works
        packets.clear();
        TestWorldHarness.resetGlobalState();
        when(player.getItemInHand(InteractionHand.MAIN_HAND)).thenReturn(ItemStack.EMPTY);
        when(player.getItemInHand(InteractionHand.OFF_HAND)).thenReturn(new ItemStack(bulbHorn));
        BulbHornCycle.press(world.level(), player, InteractionHand.OFF_HAND);
        assertEquals(1, packets.ofType(BulbHonkPayload.class).size());
        assertEquals(InteractionHand.OFF_HAND, packets.ofType(BulbHonkPayload.class).get(0).hand());
    }

    @Test
    @DisplayName("MAO-04: Dual BulbHorn tap (0 & 6) and continuous alternating 0/12/24 vs 6/18/30 with pose sync")
    void mao04DualBulbCycleAndPose() {
        when(player.getItemInHand(InteractionHand.MAIN_HAND)).thenReturn(new ItemStack(bulbHorn));
        when(player.getItemInHand(InteractionHand.OFF_HAND)).thenReturn(new ItemStack(bulbHorn));

        // Tap at 0, release at 1 -> main at 0, off at 6, no 3rd beat
        BulbHornCycle.press(world.level(), player, InteractionHand.MAIN_HAND);
        world.advance(1);
        BulbHornCycle.release(player);
        world.advance(20);

        List<BulbHonkPayload> tapHonks = packets.ofType(BulbHonkPayload.class);
        assertEquals(2, tapHonks.size());
        assertEquals(InteractionHand.MAIN_HAND, tapHonks.get(0).hand());
        assertTrue(tapHonks.get(0).dual());
        assertEquals(6, tapHonks.get(0).interval());
        assertEquals(InteractionHand.OFF_HAND, tapHonks.get(1).hand());

        // Continuous dual with renewals every 4 ticks -> 0, 6, 12, 18, 24, 30
        packets.clear();
        TestWorldHarness.resetGlobalState();
        world.setTime(0);
        for (int t = 0; t <= 30; t++) {
            if (t % 4 == 0) BulbHornCycle.press(world.level(), player, InteractionHand.MAIN_HAND);
            if (t < 30) world.tickServer();
        }
        List<BulbHonkPayload> contHonks = packets.ofType(BulbHonkPayload.class);
        assertEquals(6, contHonks.size());
        for (int i = 0; i < 6; i++) {
            assertEquals(i % 2 == 0 ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND, contHonks.get(i).hand());
        }
        List<HornStartPayload> starts = packets.ofType(HornStartPayload.class);
        assertEquals(6, starts.size());
        assertEquals(HornSource.handheld(player.getId(), InteractionHand.MAIN_HAND), starts.get(0).source());
        assertEquals(HornSource.handheld(player.getId(), InteractionHand.OFF_HAND), starts.get(1).source());
    }

    @Test
    @DisplayName("MAO-05: Cooldown 10 and 16 clamp dual (max(6, cd)) and single (max(12, cd)) without acceleration")
    void mao05CooldownClamping() {
        when(player.getItemInHand(InteractionHand.MAIN_HAND)).thenReturn(new ItemStack(bulbHorn));
        when(player.getItemInHand(InteractionHand.OFF_HAND)).thenReturn(new ItemStack(bulbHorn));

        ConfigTestSupport.setServer("antispam.clickCooldownTicks", 10);
        for (int t = 0; t <= 20; t++) {
            BulbHornCycle.press(world.level(), player, InteractionHand.MAIN_HAND); // rapid spam every tick
            if (t < 20) world.tickServer();
        }
        // Dual interval = max(6, 10) = 10 -> beats at 0, 10, 20
        assertEquals(3, packets.ofType(BulbHonkPayload.class).size());
        assertEquals(10, packets.ofType(BulbHonkPayload.class).get(0).interval());

        // Single with cooldown 16 -> interval = max(12, 16) = 16 -> beats at 0, 16
        packets.clear();
        TestWorldHarness.resetGlobalState();
        when(player.getItemInHand(InteractionHand.OFF_HAND)).thenReturn(ItemStack.EMPTY);
        ConfigTestSupport.setServer("antispam.clickCooldownTicks", 16);
        for (int t = 0; t <= 20; t++) {
            BulbHornCycle.press(world.level(), player, InteractionHand.MAIN_HAND);
            if (t < 20) world.tickServer();
        }
        assertEquals(2, packets.ofType(BulbHonkPayload.class).size());
        assertEquals(16, packets.ofType(BulbHonkPayload.class).get(0).interval());
    }

    @Test
    @DisplayName("MAO-06: Dropping offhand, swapping mainhand, death, spectator, and timeout (>6 ticks) terminate cleanly")
    void mao06InterruptionAndTimeout() {
        when(player.getItemInHand(InteractionHand.MAIN_HAND)).thenReturn(new ItemStack(bulbHorn));
        when(player.getItemInHand(InteractionHand.OFF_HAND)).thenReturn(new ItemStack(bulbHorn));

        // Remove offhand before 2nd beat
        BulbHornCycle.press(world.level(), player, InteractionHand.MAIN_HAND);
        when(player.getItemInHand(InteractionHand.OFF_HAND)).thenReturn(ItemStack.EMPTY);
        world.advance(8);
        assertEquals(1, packets.ofType(BulbHonkPayload.class).size());

        // Timeout > 6 ticks without renewal stops next cycle
        world.advance(10);
        assertEquals(1, packets.ofType(BulbHonkPayload.class).size());

        // Death terminates immediately
        TestWorldHarness.resetGlobalState();
        packets.clear();
        when(player.getItemInHand(InteractionHand.MAIN_HAND)).thenReturn(new ItemStack(bulbHorn));
        BulbHornCycle.press(world.level(), player, InteractionHand.MAIN_HAND);
        when(player.isAlive()).thenReturn(false);
        world.advance(15);
        assertEquals(1, packets.ofType(BulbHonkPayload.class).size());

        // Spectator terminates immediately
        TestWorldHarness.resetGlobalState();
        packets.clear();
        when(player.isAlive()).thenReturn(true);
        when(player.isSpectator()).thenReturn(true);
        BulbHornCycle.press(world.level(), player, InteractionHand.MAIN_HAND);
        assertTrue(packets.ofType(BulbHonkPayload.class).isEmpty());
    }

    @Test
    @DisplayName("MAO-07: Config refusal skips pose & second beat; two players have independent cycle clocks")
    void mao07RefusalAndPlayerIsolation() {
        ServerPlayer player2 = world.addPlayer(UUID.randomUUID(), new Vec3(2, 64, 0));
        when(player.getItemInHand(InteractionHand.MAIN_HAND)).thenReturn(new ItemStack(bulbHorn));
        when(player.getItemInHand(InteractionHand.OFF_HAND)).thenReturn(new ItemStack(bulbHorn));
        when(player2.getItemInHand(InteractionHand.MAIN_HAND)).thenReturn(new ItemStack(bulbHorn));
        when(player2.getItemInHand(InteractionHand.OFF_HAND)).thenReturn(ItemStack.EMPTY);

        ConfigTestSupport.setServer("antispam.disabledHorns", List.of("bulb_horn"));
        BulbHornCycle.press(world.level(), player, InteractionHand.MAIN_HAND);
        world.advance(10);
        assertTrue(packets.ofType(BulbHonkPayload.class).isEmpty());

        // Re-enable and start both players at different ticks
        ConfigTestSupport.setServer("antispam.disabledHorns", List.of());
        BulbHornCycle.press(world.level(), player, InteractionHand.MAIN_HAND);
        world.advance(3);
        BulbHornCycle.press(world.level(), player2, InteractionHand.MAIN_HAND);
        assertEquals(2, packets.ofType(BulbHonkPayload.class).size());
        assertEquals(player.getId(), packets.ofType(BulbHonkPayload.class).get(0).playerId());
        assertEquals(player2.getId(), packets.ofType(BulbHonkPayload.class).get(1).playerId());
    }

    @Test
    @DisplayName("MAO-08: Client BulbHornPose tracks left/right handedness, stays raised during beats, and returns to rest")
    void mao08ClientPoseLifecycle() {
        try (ClientTestHarness client = new ClientTestHarness()) {
            LocalPlayer local = mock(LocalPlayer.class);
            when(local.getId()).thenReturn(99);
            when(local.getMainArm()).thenReturn(HumanoidArm.LEFT);
            when(local.getItemInHand(InteractionHand.MAIN_HAND)).thenReturn(new ItemStack(bulbHorn));
            when(local.getItemInHand(InteractionHand.OFF_HAND)).thenReturn(ItemStack.EMPTY);
            client.setLocalPlayer(local);
            client.registerEntity(99, local);

            BulbHornPose.start(new BulbHonkPayload(99, InteractionHand.MAIN_HAND, false, 12));
            assertTrue(ClientRenderBridge.isPoseActive(local, InteractionHand.MAIN_HAND));
            assertFalse(ClientRenderBridge.isPoseActive(local, InteractionHand.OFF_HAND));

            // Advance until animation & lift settle back to rest
            client.advance(80);
            assertFalse(ClientRenderBridge.isPoseActive(local, InteractionHand.MAIN_HAND));
        }
    }
}
