package com.radaeli.create_horns.api;

import org.jetbrains.annotations.Nullable;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

import com.radaeli.create_horns.server.HornService;

/**
 * Public server-side API to sound horns from any source: blocks, handheld items, and later Create carriages,
 * Sable sublevels and the vehicle key. All calls must run on the server thread.
 *
 * <p>The horn is tracked in the server's active-horn registry, broadcast to every player in the dimension
 * within {@code maxDistance + 16}, positioned each tick by the {@link PositionResolver} of
 * {@code source.kind()}, and drives world effects (PRD §4.6) unless triggered as {@link HornTrigger#PREVIEW}.
 */
public final class HornsApi {
    private HornsApi() {}

    /**
     * Starts (or re-triggers) a horn.
     *
     * @param anchor    initial world position; used as the position for {@link HornSource#FIXED} sources and
     *                  as a fallback whenever the resolver returns {@code null}
     * @param noteIndex an encoded {@link com.radaeli.create_horns.tuning.HornTuning} for a {@linkplain HornDefinition#isTunable() tunable} horn,
     *                  as every horn of the mod is; for others an index into {@link HornDefinition#notes()}.
     *                  {@link HornDefinition#defaultNote()} fits both
     * @param trigger   {@link HornTrigger#HELD} sustains until {@link #release}
     * @param bypassAntispam skip the cooldown / tier-4 concurrency checks (config disables still apply)
     * @return whether the horn is now sounding (false if disabled, rate limited or unknown)
     */
    public static boolean start(ServerLevel level, HornSource source, Vec3 anchor, ResourceLocation hornId,
                                int noteIndex, HornTrigger trigger, boolean bypassAntispam) {
        return HornService.start(level, source, anchor, hornId, noteIndex, trigger, bypassAntispam);
    }

    public static boolean start(ServerLevel level, HornSource source, Vec3 anchor, ResourceLocation hornId,
                                int noteIndex, HornTrigger trigger) {
        return start(level, source, anchor, hornId, noteIndex, trigger, false);
    }

    /**
     * Ends a held horn. {@code pulse = true} when the input lasted less than the 5-tick pulse threshold: the
     * short cycle then plays to its natural end. Otherwise a sustaining horn cross-fades to its end clip.
     */
    public static void release(ServerLevel level, HornSource source, boolean pulse) {
        HornService.release(level, source, pulse);
    }

    /** The redstone strength that holds a horn changed, 1 to 15: an Expressive one blows harder or softer. */
    public static void setSignal(ServerLevel level, HornSource source, int signal) {
        HornService.setSignal(level, source, signal);
    }

    /** Stops a horn right away (short fade on clients), e.g. when its block is removed. */
    public static void stop(ServerLevel level, HornSource source) {
        HornService.stop(level, source);
    }

    public static boolean isActive(ServerLevel level, HornSource source) {
        return HornService.phase(level, source) != HornPhase.IDLE;
    }

    public static HornPhase phase(ServerLevel level, HornSource source) {
        return HornService.phase(level, source);
    }

    /** Whether {@code source} is currently held by a continuous input (redstone, vehicle key or train whistle). */
    public static boolean isHeld(ServerLevel level, HornSource source) {
        return HornService.isHeld(level, source);
    }

    /** Looks up a definition by id; {@code null} if unknown. */
    public static @Nullable HornDefinition definition(ResourceLocation hornId) {
        return HornRegistry.get(hornId);
    }
}
