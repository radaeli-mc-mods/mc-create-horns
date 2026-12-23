package com.radaeli.create_horns.server;

import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import com.radaeli.create_horns.api.HornDefinition;
import com.radaeli.create_horns.api.HornSource;
import com.radaeli.create_horns.api.HornTrigger;
import com.radaeli.create_horns.api.HornsApi;
import com.radaeli.create_horns.config.HornsServerConfig;
import com.radaeli.create_horns.content.HornDefinitionHolder;
import com.radaeli.create_horns.network.BikeBellGesturePayload;
import com.radaeli.create_horns.network.BikeBellGesturePayload.Stage;

import static com.radaeli.create_horns.registry.HornDefinitions.BIKE_BELL;

/** One carrier per player. A tap commits the first pull even if use ends during the reach. */
public final class BikeBellCycle {
    public static final int REACH = 4;
    public static final int PULL = 2;
    private static final Map<Player, BikeBellCycle> ACTIVE = new WeakHashMap<>();

    private final InteractionHand hand;
    private final ItemStack stack;
    private final HornDefinition horn;
    private long nextPull;
    private long strike = Long.MAX_VALUE;
    private long lower;
    private boolean raised;

    private BikeBellCycle(Player player, InteractionHand hand) {
        this.hand = hand;
        stack = player.getItemInHand(hand);
        horn = stack.getItem() instanceof HornDefinitionHolder holder ? holder.hornDefinition() : BIKE_BELL;
    }

    public static void press(ServerLevel level, Player player, InteractionHand hand) {
        BikeBellCycle cycle = ACTIVE.computeIfAbsent(player, p -> new BikeBellCycle(p, hand));
        if (cycle.hand != hand || cycle.raised) return;
        cycle.raised = true;
        cycle.nextPull = Math.max(cycle.nextPull, level.getGameTime() + REACH);
        cycle.send(player, Stage.RAISE);
    }

    static void clear() {
        ACTIVE.clear();
    }

    static void tick(ServerLevel level) {
        if (ACTIVE.isEmpty()) return;
        for (Player player : level.players()) {
            BikeBellCycle cycle = ACTIVE.get(player);
            if (cycle != null) cycle.advance(level, player);
        }
    }

    private void advance(ServerLevel level, Player player) {
        long now = level.getGameTime();
        if (!player.isAlive() || player.isSpectator() || player.getItemInHand(hand) != stack || stack.isEmpty()) {
            if (raised) send(player, Stage.LOWER);
            ACTIVE.remove(player);
            return;
        }
        boolean held = player.isUsingItem() && player.getUsedItemHand() == hand;
        if (!raised) {
            if (now >= nextPull) ACTIVE.remove(player);
            return;
        }
        if (now >= strike) {
            HornsApi.start(level, HornSource.handheld(player.getId(), hand), player.getEyePosition(),
                    horn.id(), horn.defaultNote(), HornTrigger.CLICK);
            strike = Long.MAX_VALUE;
            lower = now + 2;
        }
        if (!held && lower != 0 && now >= lower) {
            raised = false;
            lower = 0;
            send(player, Stage.LOWER);
        } else if (now >= nextPull) {
            send(player, Stage.PULL);
            strike = now + PULL;
            lower = 0;
            int cooldown = HornsServerConfig.SPEC.isLoaded() ? HornsServerConfig.CLICK_COOLDOWN_TICKS.get() : 4;
            nextPull = now + Math.max(horn.oneshotRepeatTicks(), cooldown);
        }
    }

    private void send(Player player, Stage stage) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new BikeBellGesturePayload(player.getId(), hand, stage));
    }
}
