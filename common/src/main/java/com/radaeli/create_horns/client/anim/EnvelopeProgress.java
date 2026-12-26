package com.radaeli.create_horns.client.anim;

import org.jetbrains.annotations.Nullable;

import com.radaeli.create_horns.api.ClipTimings;
import com.radaeli.create_horns.api.HornClientState;
import com.radaeli.create_horns.api.HornMath;
import com.radaeli.create_horns.api.HornPhase;

/**
 * Snapshot of a horn's audio state as the animation sees it: phase, time in phase, eased envelope (0..1) and
 * progress through the current clip (0..1). Read from {@link HornClientState} at a tick (for springs) or at a
 * frame (for continuous motion). Mutable and reused to avoid allocation per frame.
 */
public final class EnvelopeProgress {
    public HornPhase phase = HornPhase.IDLE;
    /** Client game tick the phase began; changes on re-trigger even when the phase name stays the same. */
    public long phaseStart;
    /** Ticks (with fraction) since the phase began. */
    public float ticksInPhase;
    /** Audio envelope 0..1. */
    public float envelope;
    /** 0..1 through the clip of the current phase (1 during the open-ended loop). */
    public float progress;
    /** Position in the playing clip, in seconds of the recording. */
    public float clipSeconds;
    /** Air pressure 0..1 of an expressive blast; 1 for any other. */
    public float pressure = 1f;
    /** Airspeed that turns the horn, in blocks per second; {@link HornClientState#NO_WIND} if the wind does not. */
    public float wind = HornClientState.NO_WIND;
    /** Absolute animation time in seconds (game time + partial tick), the clock for jitter. */
    public float seconds;

    public EnvelopeProgress read(@Nullable HornClientState state, ClipTimings def, long gameTime, float partialTick) {
        seconds = (float) ((gameTime % 1_000_000L) + partialTick) * SpringDamper.TICK_SECONDS;
        if (state == null) {
            phase = HornPhase.IDLE;
            phaseStart = 0;
            ticksInPhase = 0;
            envelope = 0;
            progress = 0;
            clipSeconds = 0;
            pressure = 1f;
            wind = HornClientState.NO_WIND;
            return this;
        }
        phase = state.phase();
        phaseStart = state.phaseStartTick();
        ticksInPhase = state.ticksInPhase(gameTime, partialTick);
        envelope = state.envelope(partialTick);
        clipSeconds = state.clipSeconds();
        pressure = state.pressure();
        wind = state.wind();
        int clip = clipTicks(def, phase);
        progress = clip <= 0 ? 1f : HornMath.clamp(ticksInPhase / clip, 0f, 1f);
        return this;
    }

    public static int clipTicks(ClipTimings def, HornPhase phase) {
        return switch (phase) {
            case ONESHOT -> def.oneshotTicks();
            case ATTACK -> def.startTicks();
            case RELEASE -> def.endTicks();
            default -> 0;
        };
    }

    /** True while air is flowing: attack or loop (or a one-shot). */
    public boolean sounding() {
        return phase == HornPhase.ATTACK || phase == HornPhase.SUSTAIN || phase == HornPhase.ONESHOT;
    }

    public void copyFrom(EnvelopeProgress o) {
        phase = o.phase;
        phaseStart = o.phaseStart;
        ticksInPhase = o.ticksInPhase;
        envelope = o.envelope;
        progress = o.progress;
        clipSeconds = o.clipSeconds;
        pressure = o.pressure;
        wind = o.wind;
        seconds = o.seconds;
    }
}
