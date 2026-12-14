package com.radaeli.create_horns.compat;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;

import org.jetbrains.annotations.Nullable;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import com.radaeli.create_horns.api.HornSource;
import com.radaeli.create_horns.content.HornBlockEntity;

/**
 * Held inputs coming from a player on a vehicle: the vehicle key (all horns of the vehicle) and the train
 * whistle (horns with {@code supportsTrainWhistle}). The client sends "down" on press and re-sends it every
 * {@link #KEEPALIVE_TICKS} while held, exactly like Create's train honk; "up" on release. A session also ends
 * when keep-alives stop for {@link #TIMEOUT_TICKS}, the player logs out or is no longer seated on the vehicle.
 */
public final class VehicleHornSessions {
    public static final int KEEPALIVE_TICKS = 5;
    /** Create's client honk lasts 20 ticks after the last packet; same tolerance here. */
    public static final int TIMEOUT_TICKS = 20;
    private static final int VALIDATE_INTERVAL = 10;

    public enum Channel { VEHICLE_KEY, TRAIN_WHISTLE }

    /**
     * One horn a session holds.
     *
     * @param heldElsewhere optional check run on release: when it says the horn is still held by an input this
     *                      registry does not know about (redstone on a placed block), the horn is left sounding
     */
    public record Target(HornSource source, Vec3 anchor, ResourceLocation hornId, int note, @Nullable BooleanSupplier heldElsewhere) {
        public Target(HornSource source, Vec3 anchor, ResourceLocation hornId, int note) {
            this(source, anchor, hornId, note, null);
        }

        /** A horn block placed in the level (e.g. inside a Sable sublevel plot). */
        public static Target of(HornBlockEntity be) {
            var def = be.definition();
            return new Target(be.source(), be.getBlockPos().getCenter(), def.id(), be.noteIndex(), be::isPowered);
        }
    }

    private record Key(UUID player, Channel channel) {}

    private static final class Session {
        final ServerLevel level;
        final List<Target> targets;
        final Predicate<ServerPlayer> stillValid;
        final long startTick;
        long lastSeen;

        Session(ServerLevel level, List<Target> targets, Predicate<ServerPlayer> stillValid, long now) {
            this.level = level;
            this.targets = targets;
            this.stillValid = stillValid;
            this.startTick = now;
            this.lastSeen = now;
        }
    }

    private static final Map<Key, Session> SESSIONS = new HashMap<>();

    private VehicleHornSessions() {}

    /** Whether the player already holds this channel (a "down" is then only a keep-alive). */
    public static boolean isHolding(ServerPlayer player, Channel channel) {
        return SESSIONS.containsKey(new Key(player.getUUID(), channel));
    }

    /** Keep-alive for a running session; {@code false} if none is running. */
    public static boolean keepAlive(ServerPlayer player, Channel channel) {
        Session session = SESSIONS.get(new Key(player.getUUID(), channel));
        if (session == null) return false;
        session.lastSeen = player.serverLevel().getGameTime();
        return true;
    }

    /** Starts holding {@code targets} for the player; {@code stillValid} is re-checked while held. */
    public static void press(ServerPlayer player, Channel channel, List<Target> targets, Predicate<ServerPlayer> stillValid) {
        if (keepAlive(player, channel) || targets.isEmpty()) return;
        ServerLevel level = player.serverLevel();
        Session session = new Session(level, List.copyOf(targets), stillValid, level.getGameTime());
        SESSIONS.put(new Key(player.getUUID(), channel), session);
        for (Target target : session.targets) {
            VehicleHornHolds.hold(level, target.source(), target.anchor(), target.hornId(), target.note(), session);
        }
    }

    public static void release(ServerPlayer player, Channel channel) {
        Session session = SESSIONS.remove(new Key(player.getUUID(), channel));
        if (session != null) end(session, session.level.getGameTime());
    }

    private static void end(Session session, long now) {
        boolean pulse = now - session.startTick < HornBlockEntity.PULSE_THRESHOLD_TICKS;
        for (Target target : session.targets) {
            if (target.heldElsewhere() != null && target.heldElsewhere().getAsBoolean()) {
                VehicleHornHolds.drop(session.level, target.source(), session);
            } else {
                VehicleHornHolds.release(session.level, target.source(), session, pulse);
            }
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (SESSIONS.isEmpty()) return;
        MinecraftServer server = event.getServer();
        Iterator<Map.Entry<Key, Session>> it = SESSIONS.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Key, Session> entry = it.next();
            Session session = entry.getValue();
            long now = session.level.getGameTime();
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey().player());
            boolean expired = player == null || player.level() != session.level || now - session.lastSeen > TIMEOUT_TICKS
                    || ((now - session.startTick) % VALIDATE_INTERVAL == 0 && !session.stillValid.test(player));
            if (expired) {
                it.remove();
                end(session, now);
            }
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        SESSIONS.clear();
        VehicleHornHolds.clear();
    }
}
