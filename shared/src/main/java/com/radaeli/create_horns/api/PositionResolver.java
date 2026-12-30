package com.radaeli.create_horns.api;

import org.jetbrains.annotations.Nullable;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Turns a {@link HornSource} into a world position every tick (PRD §4.4). Used for sound position, particles
 * and the server's distance checks. Implementations must be safe to call on both logical sides; on the
 * client the source may be far outside the loaded area (a foghorn 300 blocks away), so prefer pure math over
 * level lookups where possible.
 *
 * <p>Register with {@link PositionResolvers#register}. The vanilla implementation resolves block sources to
 * the block centre; compat modules add kinds for Sable sublevels and Create carriages.
 */
public interface PositionResolver {
    /**
     * Current world position of the source, or {@code null} if it cannot be resolved right now (the caller
     * then keeps the last known position).
     */
    @Nullable Vec3 resolve(Level level, HornSource source);

    /**
     * Client side: where the source was one tick ago, so a horn that starts on a moving vehicle has the right
     * Doppler pitch from its first moment. {@code null} if unknown: the pitch then settles over a few ticks.
     */
    default @Nullable Vec3 previousPosition(Level level, HornSource source) {
        return null;
    }

    /**
     * Client side, once per rendered frame: where the frame being drawn shows the source, for a vehicle that can say so
     * itself. {@code null} to interpolate between the last two ticks.
     */
    default @Nullable Vec3 renderPosition(Level level, HornSource source, float partialTick) {
        return null;
    }

    /** Client side: whether the listener rides the vehicle carrying the source, and so hears no Doppler effect. */
    default boolean sharesVehicle(Level level, HornSource source, Entity listener) {
        return false;
    }

    /**
     * Server side: whether the source still exists. Returning {@code false} stops the horn immediately.
     * Only called on the server, where the source's chunk is loaded if it matters.
     */
    default boolean isValid(Level level, HornSource source) {
        return true;
    }

    /** Unit vector the horn's mouth points to, for particles; {@code null} for none. */
    default @Nullable Vec3 forward(Level level, HornSource source) {
        return null;
    }

    /**
     * Unit vector the top of the horn's north-facing model points to, square to {@link #forward}, for particles that leave
     * it away from its axis; {@code null} if unknown.
     */
    default @Nullable Vec3 top(Level level, HornSource source) {
        return null;
    }

    /**
     * Speed in blocks per second that the source moves at towards where its mouth points; negative backwards, 0 if
     * unknown. The same measure as the Velocity Sensor of Create Aeronautics: the axis tilts with the vehicle, so a dive
     * counts in full.
     */
    default double airspeed(Level level, HornSource source) {
        Vec3 now = resolve(level, source), before = previousPosition(level, source), forward = forward(level, source);
        return now == null || before == null || forward == null ? 0 : now.subtract(before).dot(forward) * 20;
    }

    /** Whether the horn is underwater (for the muffled variant, PRD §4.9). */
    default boolean isSubmerged(Level level, HornSource source) {
        return false;
    }

    /**
     * Whether the source moves and the client may be unable to resolve it itself (a train carriage outside
     * entity tracking range, a sublevel the client has not loaded). The server then sends a modest-rate
     * position update to listeners while the horn sounds, which the client uses whenever
     * {@link #resolve} returns {@code null}.
     */
    default boolean syncsPosition() {
        return false;
    }

    /**
     * Client side: the animation state the sound should drive (usually the one held by the rendered
     * {@code HornBlockEntity}). {@code null} lets the client keep a detached state, reachable through
     * {@code ClientHornManager#stateFor}.
     */
    default @Nullable HornClientState clientState(Level level, HornSource source) {
        return null;
    }
}
