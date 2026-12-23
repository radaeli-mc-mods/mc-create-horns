package com.radaeli.create_horns.showcase.tuning;

import java.util.Locale;

import net.minecraft.util.Mth;

/**
 * What the tuning panel edits: a mood (chord, the panel's row) and a note (semitones above the lowest one, the
 * panel's column). Prototype of the horn tuning model; values are clamped because they come from packets and NBT.
 */
public record BellTuning(Mood mood, int note) {
    /** Two octaves, the most one clip can cover: the sound engine only accepts pitches from 0.5 to 2. */
    public static final int MAX_NOTE = 24;
    public static final int OCTAVE = 12;
    public static final BellTuning DEFAULT = new BellTuning(Mood.SINGLE, OCTAVE);

    /** The bugle was recorded on an A#4, so the panel goes from A#3 to A#5. */
    private static final String[] NAMES = {"A#", "B", "C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A"};
    /** The recording is 18 cents flat (measured 461.4 Hz, A#4 is 466.2 Hz); this brings it in tune. */
    public static final float TUNING_FIX = 1.0105f;
    /** Pitches the sound engine accepts. */
    private static final float MIN_PITCH = 0.5f;
    private static final float MAX_PITCH = 2f;

    /** Simple names tell how the chord feels, advanced ones its musical name; intervals are semitones above the note. */
    public enum Mood {
        SINGLE(0),
        HAPPY(0, 4, 7),
        DARK(0, 3, 7),
        TENSE(0, 3, 6),
        TRAIN(0, 4, 7, 9);

        private final int[] intervals;

        Mood(int... intervals) {
            this.intervals = intervals;
        }

        public String translationKey(boolean advanced) {
            return "create_horns_showcase." + (advanced ? "chord." : "mood.") + name().toLowerCase(Locale.ROOT);
        }
    }

    public BellTuning {
        note = Mth.clamp(note, 0, MAX_NOTE);
    }

    public static BellTuning of(int row, int column) {
        return new BellTuning(Mood.values()[Mth.clamp(row, 0, Mood.values().length - 1)], column);
    }

    public static BellTuning decode(int value) {
        int safe = Math.max(0, value);
        return of(safe / (MAX_NOTE + 1), safe % (MAX_NOTE + 1));
    }

    /** Fits in the unsigned byte of a block event. */
    public int encode() {
        return mood.ordinal() * (MAX_NOTE + 1) + note;
    }

    public String noteName() {
        return NAMES[note % OCTAVE];
    }

    /** With its octave number, e.g. {@code C#5}: the octave changes at C, not at A#. */
    public String scientificName() {
        return noteName() + (3 + (note + 10) / OCTAVE);
    }

    /** Distance from the untuned sound, e.g. {@code +3}. */
    public String steps() {
        int steps = note - OCTAVE;
        return steps > 0 ? "+" + steps : Integer.toString(steps);
    }

    /** Note of each voice. One past the top of the range drops an octave, which keeps the mood. */
    public int[] notes() {
        int[] notes = new int[mood.intervals.length];
        for (int i = 0; i < notes.length; i++) {
            notes[i] = note + mood.intervals[i];
            if (notes[i] > MAX_NOTE) notes[i] -= OCTAVE;
        }
        return notes;
    }

    /** One playback pitch per voice, for the bugle. */
    public float[] pitches() {
        return pitches(TUNING_FIX);
    }

    public float[] pitches(float tuningFix) {
        int[] notes = notes();
        float[] pitches = new float[notes.length];
        for (int i = 0; i < pitches.length; i++) pitches[i] = (float) Math.pow(2, (notes[i] - OCTAVE) / (double) OCTAVE);
        return scale(pitches, tuningFix);
    }

    /** Factor the whole chord can take without a voice leaving the engine's range, which would put it out of tune. */
    public static float fit(float[] pitches, float factor) {
        float low = Float.MAX_VALUE;
        float high = 0;
        for (float pitch : pitches) {
            low = Math.min(low, pitch);
            high = Math.max(high, pitch);
        }
        return Mth.clamp(factor, MIN_PITCH / low, MAX_PITCH / high);
    }

    private static float[] scale(float[] pitches, float factor) {
        float fitting = fit(pitches, factor);
        for (int i = 0; i < pitches.length; i++) pitches[i] *= fitting;
        return pitches;
    }
}
