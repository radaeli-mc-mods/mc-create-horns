package com.radaeli.create_horns.tuning;

import java.util.Locale;

import net.minecraft.util.Mth;

import com.radaeli.create_horns.api.HornDefinition;

/** How a tunable horn answers a click or a signal. Saved by order. */
public enum BlastStyle {
    /** One toot per click or rising signal. */
    SHORT,
    /** Full blast for as long as the signal lasts. */
    NORMAL,
    /** Quilling: like {@link #NORMAL}, but the signal strength is the air pressure. */
    EXPRESSIVE;

    private static final int TOOT_TICKS = 4;
    private static final int SWELL_TICKS = 50;
    private static final float MIN_GAIN = 0.2f;
    /** How flat the lightest pressure plays, in semitones. */
    private static final double MAX_BEND = 2;

    /** How long a click holds the horn, from the start of the attack. */
    public int tapTicks(HornDefinition horn) {
        int usual = horn.startTicks() + horn.minSustainTicks();
        return switch (this) {
            case SHORT -> TOOT_TICKS;
            case NORMAL -> usual;
            case EXPRESSIVE -> Math.max(SWELL_TICKS, usual);
        };
    }

    /** Pressure, 0 to 1, of a blast with no signal to follow: Expressive demonstrates itself with two swells. */
    public float freePressure(int age, int tapTicks) {
        if (this != EXPRESSIVE || age > tapTicks + TOOT_TICKS) return 1;
        return (float) (0.55 - 0.45 * Math.cos(4 * Math.PI * Mth.clamp(age / (double) tapTicks, 0, 1)));
    }

    /** Share of its full strength, 0 to 1, that the horn blows with at a pressure from 0 to 1. */
    public float power(float pressure) {
        return this == EXPRESSIVE ? pressure : 1;
    }

    /** Volume multiplier for a pressure from 0 to 1. */
    public float gain(float pressure) {
        return this == EXPRESSIVE ? Mth.lerp(pressure, MIN_GAIN, 1) : 1;
    }

    /** Pitch multiplier for a pressure from 0 to 1: a weak blow plays flat. */
    public float bend(float pressure) {
        return this == EXPRESSIVE ? (float) Math.pow(2, -MAX_BEND * Math.pow(1 - pressure, 1.5) / HornTuning.OCTAVE) : 1;
    }

    public static BlastStyle byId(int id) {
        return id >= 0 && id < values().length ? values()[id] : NORMAL;
    }

    public String translationKey() {
        return "create_horns.style." + name().toLowerCase(Locale.ROOT);
    }
}
