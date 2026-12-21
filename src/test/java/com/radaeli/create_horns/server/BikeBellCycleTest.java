package com.radaeli.create_horns.server;

import java.util.List;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import com.radaeli.create_horns.api.HornSource;
import com.radaeli.create_horns.api.HornTrigger;
import com.radaeli.create_horns.api.HornsApi;
import com.radaeli.create_horns.network.BikeBellGesturePayload;

import static com.radaeli.create_horns.network.BikeBellGesturePayload.Stage.*;
import static com.radaeli.create_horns.registry.HornDefinitions.BIKE_BELL;
import static net.minecraft.world.InteractionHand.*;
import static org.mockito.Mockito.*;

class BikeBellCycleTest {
    private ServerLevel level;
    private ServerPlayer player;
    private MockedStatic<HornsApi> audio;
    private MockedStatic<PacketDistributor> packets;
    private long tick;

    @BeforeEach
    void setup() {
        level = mock(ServerLevel.class);
        player = mock(ServerPlayer.class);
        when(level.players()).thenReturn(List.of(player));
        when(level.getGameTime()).thenAnswer(invocation -> tick);
        when(player.isAlive()).thenReturn(true);
        when(player.getEyePosition()).thenReturn(Vec3.ZERO);
        when(player.getId()).thenReturn(42);
        when(player.getItemInHand(MAIN_HAND)).thenReturn(new ItemStack(Items.BELL));
        when(player.getItemInHand(OFF_HAND)).thenReturn(new ItemStack(Items.BELL));
        when(player.getUsedItemHand()).thenReturn(MAIN_HAND);
        audio = mockStatic(HornsApi.class);
        packets = mockStatic(PacketDistributor.class);
    }

    @AfterEach
    void cleanup() {
        audio.close();
        packets.close();
        BikeBellCycle.clear();
    }

    private void advanceTo(long end) {
        while (tick < end) {
            tick++;
            BikeBellCycle.tick(level);
        }
    }

    private void rings(int count) {
        audio.verify(() -> HornsApi.start(level, HornSource.handheld(42, MAIN_HAND), Vec3.ZERO,
                BIKE_BELL.id(), BIKE_BELL.defaultNote(), HornTrigger.CLICK), times(count));
        audio.verifyNoMoreInteractions();
    }

    @Test
    void tapFinishesAfterReachAndPull() {
        BikeBellCycle.press(level, player, MAIN_HAND);
        advanceTo(5);
        packets.verify(() -> PacketDistributor.sendToPlayersTrackingEntityAndSelf(player,
                new BikeBellGesturePayload(42, MAIN_HAND, PULL)));
        audio.verifyNoInteractions();
        advanceTo(6);
        rings(1);
        advanceTo(30);
        rings(1);
    }

    @Test
    void holdUsesOneHandAndRaisesOnlyOnce() {
        when(player.isUsingItem()).thenReturn(true);
        BikeBellCycle.press(level, player, MAIN_HAND);
        BikeBellCycle.press(level, player, OFF_HAND);
        advanceTo(23);
        rings(2);
        advanceTo(24);
        rings(3);
        when(player.isUsingItem()).thenReturn(false);
        advanceTo(45);
        rings(3);
        packets.verify(() -> PacketDistributor.sendToPlayersTrackingEntityAndSelf(player,
                new BikeBellGesturePayload(42, MAIN_HAND, RAISE)));
        packets.verify(() -> PacketDistributor.sendToPlayersTrackingEntityAndSelf(player,
                new BikeBellGesturePayload(42, MAIN_HAND, LOWER)));
    }

    @Test
    void switchingItemsCancelsPendingStrike() {
        BikeBellCycle.press(level, player, OFF_HAND);
        advanceTo(5);
        when(player.getItemInHand(OFF_HAND)).thenReturn(ItemStack.EMPTY);
        advanceTo(30);
        audio.verifyNoInteractions();
    }
}
