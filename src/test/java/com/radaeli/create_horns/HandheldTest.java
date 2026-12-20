package com.radaeli.create_horns;

import java.util.ArrayList;
import java.util.List;

import com.radaeli.create_horns.api.*;
import com.radaeli.create_horns.config.HornsServerConfig;
import com.radaeli.create_horns.network.*;
import com.radaeli.create_horns.server.BulbHornCycle;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemCooldowns;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;

import static com.radaeli.create_horns.registry.HornDefinitions.*;
import static net.minecraft.world.InteractionHand.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class HandheldTest extends HornFixture {
    private record Beat(long tick, BulbHonkPayload pose) {}
    private final List<Beat> beats = new ArrayList<>();

    private ServerPlayer equip(int id, InteractionHand first, boolean dual) {
        var p = player(id);
        for (var hand : InteractionHand.values()) {
            var stack = BuiltInRegistries.ITEM.get(BULB_HORN.id()).getDefaultInstance();
            when(p.getItemInHand(hand)).thenReturn(dual || hand == first ? stack : ItemStack.EMPTY);
        }
        return p;
    }

    private void press(ServerPlayer p, InteractionHand hand) {
        var stack = p.getItemInHand(hand);
        int before = stack.getCount();
        assertSame(stack, stack.getItem().use(level, p, hand).getObject());
        assertEquals(before, stack.getCount());
    }

    @ParameterizedTest
    @CsvSource({"MAIN_HAND,false,4,12","OFF_HAND,false,4,12","MAIN_HAND,true,4,6",
                "MAIN_HAND,true,10,10","MAIN_HAND,true,16,16","MAIN_HAND,false,10,12","MAIN_HAND,false,16,16"})
    void repeatedInput(InteractionHand first, boolean dual, int cooldown, int spacing) {
        var p = equip(42, first, dual);
        var config = HornsServerConfig.CLICK_COOLDOWN_TICKS;
        int saved = config.get();
        try (var packets = mockStatic(PacketDistributor.class)) {
            config.set(cooldown);
            packets.when(() -> PacketDistributor.sendToPlayersTrackingEntityAndSelf(eq(p), any(BulbHonkPayload.class)))
                    .thenAnswer(call -> beats.add(new Beat(time, call.getArgument(1))));
            for (int t = 0; t < spacing * 4; t++) {
                if (t % 4 == 0) press(p, first);
                if (t > 0 && t % spacing == 0) assertEquals(t / spacing + 1, beats.size());
                if (t + 1 < spacing * 4) advance(1);
            }
            assertEquals(4, beats.size());
            for (int i = 0; i < 4; i++) {
                var hand = dual && i % 2 == 1 ? OFF_HAND : first;
                assertEquals(new Beat((long)i * spacing, new BulbHonkPayload(42, hand, dual, spacing)), beats.get(i));
            }
        } finally {
            config.set(saved);
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"tap","timeout","removeOff","removeMain","dead","spectator"})
    void committedPair(String action) {
        var p = equip(42, MAIN_HAND, true);
        var observer = player(43);
        when(level.players()).thenReturn(List.of(p, observer));
        try (var packets = mockStatic(PacketDistributor.class)) {
            press(p, MAIN_HAND);
            advance(1);
            switch (action) {
                case "tap" -> BulbHornCycle.release(p);
                case "removeOff" -> when(p.getItemInHand(OFF_HAND)).thenReturn(ItemStack.EMPTY);
                case "removeMain" -> when(p.getItemInHand(MAIN_HAND)).thenReturn(ItemStack.EMPTY);
                case "dead" -> when(p.isAlive()).thenReturn(false);
                case "spectator" -> when(p.isSpectator()).thenReturn(true);
            }
            advance(4);
            assertFalse(HornsApi.isActive(level, HornSource.handheld(42, OFF_HAND)));
            advance(1);
            boolean pair = action.equals("tap") || action.equals("timeout");
            assertEquals(pair, HornsApi.isActive(level, HornSource.handheld(42, OFF_HAND)));
            advance(22);
            packets.verify(() -> PacketDistributor.sendToPlayersTrackingEntityAndSelf(p, new BulbHonkPayload(42, MAIN_HAND, true, 6)));
            packets.verify(() -> PacketDistributor.sendToPlayersTrackingEntityAndSelf(p, new BulbHonkPayload(42, OFF_HAND, true, 6)), times(pair ? 1 : 0));
            for (var target : List.of(p, observer))
                packets.verify(() -> PacketDistributor.sendToPlayer(target, new HornStartPayload(HornSource.handheld(42, OFF_HAND),
                        BULB_HORN.id(), Vec3.ZERO, 1, 1, HornPhase.ONESHOT, 0, 28, .85f, false)), times(pair ? 1 : 0));
        }
    }

    @Test
    void rejectedPressDoesNotReserveSecondBeat() {
        var p = equip(42, MAIN_HAND, true);
        var other = equip(43, MAIN_HAND, true);
        when(level.players()).thenReturn(List.of(p, other));
        var disabled = HornsServerConfig.DISABLED_HORNS;
        var saved = disabled.get();
        try (var packets = mockStatic(PacketDistributor.class)) {
            disabled.set(List.of("bulb_horn"));
            press(p, MAIN_HAND);
            disabled.set(saved);
            advance(6);
            packets.verifyNoInteractions();
            press(p, MAIN_HAND);
            advance(1);
            press(other, MAIN_HAND);
            advance(5);
            assertTrue(HornsApi.isActive(level, HornSource.handheld(42, OFF_HAND)));
            assertFalse(HornsApi.isActive(level, HornSource.handheld(43, OFF_HAND)));
            advance(1);
            assertTrue(HornsApi.isActive(level, HornSource.handheld(43, OFF_HAND)));
        } finally {
            disabled.set(saved);
        }
    }

    @Test
    void bikeFollowsRiderUntilDeath() {
        var p = player(42);
        var stack = BuiltInRegistries.ITEM.get(BIKE_BELL.id()).getDefaultInstance();
        var cooldowns = mock(ItemCooldowns.class);
        when(p.getCooldowns()).thenReturn(cooldowns);
        when(p.getItemInHand(MAIN_HAND)).thenReturn(stack);
        try (var packets = mockStatic(PacketDistributor.class)) {
            press(p, MAIN_HAND);
            verify(cooldowns).addCooldown(stack.getItem(), 4);
            when(p.position()).thenReturn(new Vec3(3, 4, 5));
            advance(1);
            assertEquals(p.position(), com.radaeli.create_horns.server.HornService.position(level, HornSource.entity(42)));
            when(p.isAlive()).thenReturn(false);
            advance(1);
            assertFalse(HornsApi.isActive(level, HornSource.entity(42)));
        }
    }
}
