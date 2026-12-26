package com.radaeli.create_horns.server;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import com.radaeli.create_horns.api.HornDefinition;
import com.radaeli.create_horns.api.HornPhase;
import com.radaeli.create_horns.api.HornSource;
import com.radaeli.create_horns.tuning.BlastStyle;
import com.radaeli.create_horns.tuning.HornTuning;

/** One entry of the server's active-horn registry (PRD §4.3). */
final class ActiveHorn {
    final HornSource source;
    final HornDefinition definition;
    /** With the signal that holds a tunable horn, kept up to date for an Expressive one. */
    int note;
    final float pitch;
    final float maxDistance;
    final float volume;
    final boolean effects;
    final long startTick;

    HornPhase phase;
    long phaseStartTick;
    /** How a tunable horn answers its input; {@code null} for the others. */
    final @Nullable BlastStyle style;
    /** When a tap on a tunable horn lets go. */
    long tapEnd;
    /** Input still held (redstone on, key down). */
    boolean held;
    /** Released as a tap/pulse: play start -> minimum sustain -> end to completion. */
    boolean shortCycle;
    Vec3 pos;
    long lastEffectTick;
    /** Last position and velocity sent with a position update (moving sources only). */
    Vec3 lastSentPos;
    Vec3 lastSentVelocity = Vec3.ZERO;
    /** Previous position sample and when it was taken, to measure velocity. */
    Vec3 lastSamplePos;
    long lastSampleTick;
    /** Players that received the start/sync and get phase/stop updates. */
    final Set<UUID> listeners = new HashSet<>();

    ActiveHorn(HornSource source, HornDefinition definition, int note, float maxDistance, float volume, boolean effects,
               long now, Vec3 pos) {
        this.source = source;
        this.definition = definition;
        this.note = note;
        this.pitch = definition.note(note).pitch();
        this.maxDistance = maxDistance;
        this.volume = volume;
        this.effects = effects;
        this.startTick = now;
        this.phaseStartTick = now;
        this.pos = pos;
        this.lastEffectTick = now;
        this.lastSentPos = pos;
        this.lastSamplePos = pos;
        this.lastSampleTick = now;
        this.style = definition.isTunable() ? HornTuning.decode(note).style() : null;
        this.tapEnd = style == null ? 0 : now + style.tapTicks(definition);
    }

    /** A tunable horn whose input ended. Unlike the others it may stop during its attack, for a shorter toot. */
    boolean letGo(long now) {
        return style != null && !held && (!shortCycle || now >= tapEnd);
    }

    int elapsed(long now) {
        return (int) Math.max(0, now - phaseStartTick);
    }

    /** A clip duration at this horn's pitch (lower notes play longer). */
    int ticks(int baseTicks) {
        return Math.round(baseTicks / Math.max(0.5f, pitch));
    }

    double broadcastRadius() {
        return maxDistance + 16.0;
    }
}
