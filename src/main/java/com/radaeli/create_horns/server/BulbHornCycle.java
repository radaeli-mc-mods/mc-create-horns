package com.radaeli.create_horns.server;

import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;

import com.radaeli.create_horns.api.HornDefinition;
import com.radaeli.create_horns.api.HornSource;
import com.radaeli.create_horns.api.HornTrigger;
import com.radaeli.create_horns.api.HornsApi;
import com.radaeli.create_horns.config.HornsServerConfig;
import com.radaeli.create_horns.content.HandheldHornItem;
import com.radaeli.create_horns.network.BulbHonkPayload;

import static com.radaeli.create_horns.registry.HornDefinitions.BULB_HORN;
import static net.minecraft.world.InteractionHand.MAIN_HAND;
import static net.minecraft.world.InteractionHand.OFF_HAND;

/** Vanilla retries use every four ticks. Only the server's cycle clock starts new notes. */
public final class BulbHornCycle {
    private static final Map<Player, BulbHornCycle> CYCLES = new WeakHashMap<>();
    private static final int INPUT_TIMEOUT = 6;
    // The shipped clip lasts 515 ms. Leave room for its tail and split into two even beats.
    private static final int CYCLE_TICKS = 12;

    private final InteractionHand first;
    private long lastUse;
    private long nextCycle;
    private long secondBeat;
    private int interval;
    private boolean paired;
    private boolean down;

    private BulbHornCycle(InteractionHand first) {
        this.first = first;
    }

    public static void press(ServerLevel level, Player player, InteractionHand hand) {
        BulbHornCycle cycle = CYCLES.computeIfAbsent(player, p -> new BulbHornCycle(hand));
        if (cycle.first != hand && !holding(player, cycle.first)) {
            cycle = new BulbHornCycle(hand);
            CYCLES.put(player, cycle);
        }
        cycle.down = true;
        cycle.lastUse = level.getGameTime();
        cycle.advance(level, player);
    }

    public static void release(Player player) {
        BulbHornCycle cycle = CYCLES.get(player);
        if (cycle != null) cycle.down = false;
    }

    static void tick(ServerLevel level) {
        if (CYCLES.isEmpty()) return;
        for (Player player : level.players()) {
            BulbHornCycle cycle = CYCLES.get(player);
            if (cycle != null) cycle.advance(level, player);
        }
    }

    static void clear() {
        CYCLES.clear();
    }

    private void advance(ServerLevel level, Player player) {
        long now = level.getGameTime();
        if (!player.isAlive() || player.isSpectator() || !holding(player, first) || now < lastUse) {
            CYCLES.remove(player);
            return;
        }
        if (now - lastUse > INPUT_TIMEOUT) down = false;
        // A tap commits the pair. Releasing only prevents the next cycle.
        if (paired && now >= secondBeat) {
            paired = false;
            if (holding(player, OFF_HAND)) sound(level, player, OFF_HAND, true);
        }
        if (now < nextCycle) return;
        if (!down) {
            CYCLES.remove(player);
            return;
        }
        boolean dual = first == MAIN_HAND && holding(player, OFF_HAND);
        int cooldown = HornsServerConfig.SPEC.isLoaded() ? HornsServerConfig.CLICK_COOLDOWN_TICKS.get() : 4;
        interval = Math.max(cooldown, dual ? CYCLE_TICKS / 2 : CYCLE_TICKS);
        if (!sound(level, player, first, dual)) {
            CYCLES.remove(player);
            return;
        }
        nextCycle = now + (dual ? 2 * interval : interval);
        paired = dual;
        secondBeat = now + interval;
    }

    private static boolean holding(Player player, InteractionHand hand) {
        return player.getItemInHand(hand).getItem() instanceof HandheldHornItem item && item.hornDefinition().base() == BULB_HORN;
    }

    private boolean sound(ServerLevel level, Player player, InteractionHand hand, boolean dual) {
        HornDefinition horn = player.getItemInHand(hand).getItem() instanceof HandheldHornItem item ? item.hornDefinition() : BULB_HORN;
        boolean played = HornsApi.start(level, HornSource.handheld(player.getId(), hand), player.getEyePosition(),
                horn.id(), horn.defaultNote(), HornTrigger.CLICK);
        if (played) PacketDistributor.sendToPlayersTrackingEntityAndSelf(player,
                new BulbHonkPayload(player.getId(), hand, dual, interval));
        return played;
    }
}
