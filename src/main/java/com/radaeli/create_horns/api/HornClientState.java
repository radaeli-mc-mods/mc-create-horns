package com.radaeli.create_horns.api;

import net.minecraft.util.Mth;

/**
 * Client-side sound/animation state of one horn: the single source the animation reads (PRD §6,
 * "Estado de animação"). It lives on the client {@code HornBlockEntity}; contraption/sublevel stand-ins hold
 * their own instance. Only the client horn sound manager writes it, once per client tick; renderers read it
 * with a partial tick.
 */
public final class HornClientState {
    private HornPhase phase = HornPhase.IDLE;
    /** Client level game time when {@link #phase} began. */
    private long phaseStartTick;
    /** Envelope 0..1 at the last tick and the tick before, for interpolation. */
    private float envelope;
    private float prevEnvelope;
    /** Note index into the horn's {@link HornDefinition#notes()}. */
    private int note;
    /** Pitch of the playing note (1 = untuned). */
    private float pitch = 1f;
    /** Gain heard at the camera this tick (0..1), after rolloff; handy for distance-based animation LOD. */
    private float audibleGain;
    /** Redstone strength (0..15) at a tunable horn, its air pressure while it is held. */
    private int signal;

    public HornPhase phase() { return phase; }
    public long phaseStartTick() { return phaseStartTick; }
    public float envelope() { return envelope; }
    public float prevEnvelope() { return prevEnvelope; }
    public int note() { return note; }
    public float pitch() { return pitch; }
    public float audibleGain() { return audibleGain; }
    public int signal() { return signal; }

    /** Envelope interpolated between the last two ticks. */
    public float envelope(float partialTick) {
        return Mth.lerp(partialTick, prevEnvelope, envelope);
    }

    /** Ticks (with fraction) since the current phase began. */
    public float ticksInPhase(long gameTime, float partialTick) {
        return Math.max(0, gameTime - phaseStartTick) + partialTick;
    }

    public boolean isActive() {
        return phase != HornPhase.IDLE || envelope > 0.001f || prevEnvelope > 0.001f;
    }

    // --- writers (client sound manager only) ---

    public void setPhase(HornPhase phase, long gameTime) {
        if (this.phase != phase) {
            this.phase = phase;
            this.phaseStartTick = gameTime;
        }
    }

    public void tickEnvelope(float value) {
        this.prevEnvelope = this.envelope;
        this.envelope = Mth.clamp(value, 0f, 1f);
    }

    public void setNote(int note, float pitch) {
        this.note = note;
        this.pitch = pitch;
    }

    public void setAudibleGain(float gain) {
        this.audibleGain = gain;
    }

    /** Written by the block entity from its synced data, not by the sound manager. */
    public void setSignal(int signal) {
        this.signal = signal;
    }

    /** Copies everything from another state (e.g. when a stand-in takes over a block's horn). */
    public void copyFrom(HornClientState other) {
        this.phase = other.phase;
        this.phaseStartTick = other.phaseStartTick;
        this.envelope = other.envelope;
        this.prevEnvelope = other.prevEnvelope;
        this.note = other.note;
        this.pitch = other.pitch;
        this.audibleGain = other.audibleGain;
        this.signal = other.signal;
    }
}
