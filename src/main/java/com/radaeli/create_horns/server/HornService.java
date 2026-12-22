package com.radaeli.create_horns.server;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

import org.jetbrains.annotations.Nullable;

import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import com.radaeli.create_horns.api.AudioMode;
import com.radaeli.create_horns.api.HornDefinition;
import com.radaeli.create_horns.api.HornPhase;
import com.radaeli.create_horns.api.HornRegistry;
import com.radaeli.create_horns.api.HornSource;
import com.radaeli.create_horns.api.HornTier;
import com.radaeli.create_horns.api.HornTrigger;
import com.radaeli.create_horns.api.PositionResolver;
import com.radaeli.create_horns.api.PositionResolvers;
import com.radaeli.create_horns.config.HornsServerConfig;
import com.radaeli.create_horns.network.HornPhasePayload;
import com.radaeli.create_horns.network.HornPositionPayload;
import com.radaeli.create_horns.network.HornStartPayload;
import com.radaeli.create_horns.network.HornStopPayload;

/**
 * Server half of the horn state machine and the active-horn registry (PRD §4.2, §4.3). Phase timing comes from
 * the definition's clip durations; clients follow the actual clip ends and get SUSTAIN/RELEASE from here.
 */
public final class HornService {
    private static final int LISTENER_SYNC_INTERVAL = 4;
    /** Position updates for moving sources (PositionResolver#syncsPosition): at most 5 per second per horn. */
    private static final int POSITION_SYNC_INTERVAL = 4;
    /** Movement (blocks) and velocity change (blocks per tick) worth an update. */
    private static final double POSITION_SYNC_DISTANCE = 0.05;
    private static final double POSITION_SYNC_VELOCITY = POSITION_SYNC_DISTANCE / POSITION_SYNC_INTERVAL;
    /** A newcomer joining an ATTACK or ONESHOT later than this skips it (it would be heard out of sync). */
    private static final int LATE_JOIN_TICKS = 6;

    private static final Map<ResourceKey<Level>, Map<HornSource, ActiveHorn>> ACTIVE = new HashMap<>();

    private HornService() {}

    private static Map<HornSource, ActiveHorn> horns(ServerLevel level) {
        return ACTIVE.computeIfAbsent(level.dimension(), k -> new HashMap<>());
    }

    // --- API ---

    public static boolean start(ServerLevel level, HornSource source, Vec3 anchor, ResourceLocation hornId, int note,
                                HornTrigger trigger, boolean bypassAntispam) {
        HornDefinition def = HornRegistry.get(hornId);
        if (def == null || HornsServerConfig.isDisabled(def)) return false;
        Map<HornSource, ActiveHorn> horns = horns(level);
        ActiveHorn existing = horns.get(source);
        long now = level.getGameTime();

        if (existing != null && (existing.phase == HornPhase.ATTACK || existing.phase == HornPhase.SUSTAIN)) {
            if (trigger == HornTrigger.HELD) {
                existing.held = true;
                existing.shortCycle = false;
            } else if (existing.phase == HornPhase.SUSTAIN && existing.shortCycle) {
                existing.phaseStartTick = now; // another tap extends the minimum sustain
            }
            return true;
        }

        Vec3 pos = resolve(level, source, anchor);
        boolean preview = trigger == HornTrigger.PREVIEW;
        if (!preview && !bypassAntispam && def.tier() == HornTier.COLOSSAL && tooManyColossal(level, source, pos)) return false;

        ActiveHorn horn = new ActiveHorn(source, def, note, HornsServerConfig.maxDistance(def), HornsServerConfig.volume(def),
                !preview, now, pos);
        horn.phase = def.audioMode() == AudioMode.ONESHOT ? HornPhase.ONESHOT : HornPhase.ATTACK;
        horn.held = trigger == HornTrigger.HELD;
        horn.shortCycle = trigger != HornTrigger.HELD;
        if (existing != null) horn.listeners.addAll(existing.listeners);
        horns.put(source, horn);

        syncListeners(level, horn, now, true);
        if (horn.effects) HornWorldEffects.apply(level, def, pos);
        return true;
    }

    public static void release(ServerLevel level, HornSource source, boolean pulse) {
        ActiveHorn horn = horns(level).get(source);
        if (horn == null || !horn.held) return;
        horn.held = false;
        if (pulse) {
            horn.shortCycle = true;
            return;
        }
        horn.shortCycle = false;
        if (horn.phase == HornPhase.SUSTAIN) setPhase(level, horn, HornPhase.RELEASE, level.getGameTime());
    }

    public static void stop(ServerLevel level, HornSource source) {
        ActiveHorn horn = horns(level).remove(source);
        if (horn != null) sendToListeners(level, horn, new HornStopPayload(source));
    }

    public static HornPhase phase(ServerLevel level, HornSource source) {
        ActiveHorn horn = horns(level).get(source);
        return horn == null ? HornPhase.IDLE : horn.phase;
    }

    public static boolean isHeld(ServerLevel level, HornSource source) {
        ActiveHorn horn = horns(level).get(source);
        return horn != null && horn.held;
    }

    /** Current resolved position of an active horn, or {@code null}. */
    public static @Nullable Vec3 position(ServerLevel level, HornSource source) {
        ActiveHorn horn = horns(level).get(source);
        return horn == null ? null : horn.pos;
    }

    // --- tick ---

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (event.getLevel() instanceof ServerLevel level) tick(level);
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        ACTIVE.clear();
        BulbHornCycle.clear();
    }

    private static void tick(ServerLevel level) {
        BulbHornCycle.tick(level);
        Map<HornSource, ActiveHorn> horns = ACTIVE.get(level.dimension());
        if (horns == null || horns.isEmpty()) return;
        long now = level.getGameTime();
        int retrigger = HornsServerConfig.SPEC.isLoaded() ? HornsServerConfig.EFFECT_RETRIGGER_TICKS.get() : 60;

        Iterator<ActiveHorn> it = horns.values().iterator();
        while (it.hasNext()) {
            ActiveHorn horn = it.next();
            PositionResolver resolver = PositionResolvers.get(horn.source.kind());
            if (resolver != null && !resolver.isValid(level, horn.source)) {
                it.remove();
                sendToListeners(level, horn, new HornStopPayload(horn.source));
                continue;
            }
            horn.pos = resolve(level, horn.source, horn.pos);
            HornDefinition def = horn.definition;
            int elapsed = horn.elapsed(now);

            switch (horn.phase) {
                case ONESHOT -> {
                    int repeat = def.oneshotRepeatTicks();
                    if (horn.held && repeat > 0 && elapsed >= horn.ticks(repeat)) {
                        horn.phaseStartTick = now;
                        syncListeners(level, horn, now, true);
                        if (horn.effects && now - horn.lastEffectTick >= retrigger) {
                            horn.lastEffectTick = now;
                            HornWorldEffects.apply(level, def, horn.pos);
                        }
                        break;
                    }
                    if (elapsed >= horn.ticks(def.oneshotTicks())) {
                        it.remove();
                        continue;
                    }
                }
                case ATTACK -> {
                    if (elapsed >= horn.ticks(def.startTicks())) {
                        boolean sustain = horn.held || (horn.shortCycle && def.minSustainTicks() > 0);
                        setPhase(level, horn, sustain ? HornPhase.SUSTAIN : HornPhase.RELEASE, now);
                    }
                }
                case SUSTAIN -> {
                    if (!horn.held && (!horn.shortCycle || elapsed >= def.minSustainTicks())) {
                        setPhase(level, horn, HornPhase.RELEASE, now);
                    }
                }
                case RELEASE -> {
                    if (elapsed >= horn.ticks(def.endTicks())) {
                        it.remove();
                        continue;
                    }
                }
                default -> {
                    it.remove();
                    continue;
                }
            }

            if (horn.effects && (horn.phase == HornPhase.ATTACK || horn.phase == HornPhase.SUSTAIN)
                    && now - horn.lastEffectTick >= retrigger) {
                horn.lastEffectTick = now;
                HornWorldEffects.apply(level, def, horn.pos);
            }
            if ((now + horn.startTick) % LISTENER_SYNC_INTERVAL == 0) syncListeners(level, horn, now, false);
            if (resolver != null && resolver.syncsPosition()) syncPosition(level, horn, now);
        }
    }

    // --- internals ---

    private static Vec3 resolve(ServerLevel level, HornSource source, Vec3 fallback) {
        Vec3 pos = PositionResolvers.resolve(level, source);
        return pos != null ? pos : fallback;
    }

    private static boolean tooManyColossal(ServerLevel level, HornSource self, Vec3 pos) {
        int max = HornsServerConfig.SPEC.isLoaded() ? HornsServerConfig.TIER4_MAX_CONCURRENT.get() : 8;
        if (max <= 0) return false;
        int radius = HornsServerConfig.SPEC.isLoaded() ? HornsServerConfig.TIER4_CONCURRENT_RADIUS.get() : 128;
        int count = 0;
        for (ActiveHorn horn : horns(level).values()) {
            if (horn.source.equals(self) || horn.definition.tier() != HornTier.COLOSSAL || horn.phase == HornPhase.RELEASE) continue;
            if (horn.pos.distanceToSqr(pos) <= (double) radius * radius && ++count >= max) return true;
        }
        return false;
    }

    private static void setPhase(ServerLevel level, ActiveHorn horn, HornPhase phase, long now) {
        horn.phase = phase;
        horn.phaseStartTick = now;
        sendToListeners(level, horn, new HornPhasePayload(horn.source, phase));
    }

    /**
     * Adds players that entered {@code maxDistance + 16} (same dimension, regardless of chunk tracking) and
     * drops those who left. With {@code fresh}, every listener gets the start, not a sync.
     */
    private static void syncListeners(ServerLevel level, ActiveHorn horn, long now, boolean fresh) {
        double radiusSqr = horn.broadcastRadius() * horn.broadcastRadius();
        Map<UUID, ServerPlayer> present = new HashMap<>();
        for (ServerPlayer player : level.players()) present.put(player.getUUID(), player);
        horn.listeners.removeIf(id -> !present.containsKey(id));

        for (ServerPlayer player : present.values()) {
            boolean inRange = player.position().distanceToSqr(horn.pos) <= radiusSqr;
            boolean known = horn.listeners.contains(player.getUUID());
            if (inRange && (fresh || !known)) {
                if (fresh || canJoinLate(horn, now)) {
                    PacketDistributor.sendToPlayer(player, startPayload(horn, now, !fresh));
                    horn.listeners.add(player.getUUID());
                }
            } else if (!inRange && known) {
                PacketDistributor.sendToPlayer(player, new HornStopPayload(horn.source));
                horn.listeners.remove(player.getUUID());
            }
        }
    }

    /**
     * Moving sources: every {@link #POSITION_SYNC_INTERVAL} ticks, if the horn moved or changed speed, sends
     * listeners its position and per-tick velocity so clients that cannot resolve the source can follow (and
     * extrapolate) it. A horn that stops therefore gets one last update.
     */
    private static void syncPosition(ServerLevel level, ActiveHorn horn, long now) {
        long since = now - horn.lastSampleTick;
        if (since < POSITION_SYNC_INTERVAL) return;
        Vec3 velocity = horn.pos.subtract(horn.lastSamplePos).scale(1.0 / since);
        horn.lastSamplePos = horn.pos;
        horn.lastSampleTick = now;
        if (horn.listeners.isEmpty()) return;
        boolean moved = horn.pos.distanceToSqr(horn.lastSentPos) >= POSITION_SYNC_DISTANCE * POSITION_SYNC_DISTANCE;
        boolean changedSpeed = velocity.distanceToSqr(horn.lastSentVelocity) >= POSITION_SYNC_VELOCITY * POSITION_SYNC_VELOCITY;
        if (!moved && !changedSpeed) return;
        horn.lastSentPos = horn.pos;
        horn.lastSentVelocity = velocity;
        sendToListeners(level, horn, new HornPositionPayload(horn.source, horn.pos, velocity));
    }

    private static boolean canJoinLate(ActiveHorn horn, long now) {
        return switch (horn.phase) {
            case SUSTAIN -> true;
            case ATTACK -> true; // the client skips straight to the loop when it joins late
            case ONESHOT -> horn.elapsed(now) <= LATE_JOIN_TICKS;
            default -> false;
        };
    }

    private static HornStartPayload startPayload(ActiveHorn horn, long now, boolean sync) {
        return new HornStartPayload(horn.source, horn.definition.id(), horn.pos, horn.note, horn.pitch, horn.phase,
                horn.elapsed(now), horn.maxDistance, horn.volume, sync);
    }

    private static void sendToListeners(ServerLevel level, ActiveHorn horn, net.minecraft.network.protocol.common.custom.CustomPacketPayload payload) {
        for (UUID id : horn.listeners) {
            if (level.getPlayerByUUID(id) instanceof ServerPlayer player) PacketDistributor.sendToPlayer(player, payload);
        }
    }
}
