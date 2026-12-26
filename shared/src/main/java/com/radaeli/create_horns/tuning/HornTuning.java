package com.radaeli.create_horns.tuning;

import java.util.Locale;

import net.minecraft.util.Mth;

/**
 * Setting of a tunable horn: a mood (chord), a note (semitones above the lowest one), a blast style and a mode. Everywhere a horn
 * carries a note index (block entity, contraption, packets), a tunable horn carries {@link #encode()} instead, so vehicles
 * and trains play it as tuned.
 *
 * @param signalEngages what a signal does in {@link HornMode#WIND}: engage the siren, or, as by default, disengage it. Kept
 *                      in the other mode.
 */
public record HornTuning(Mood mood, int note, BlastStyle style, HornMode mode, boolean signalEngages) {
    public static final int OCTAVE = 12;
    /** Two octaves, with the recorded note in the middle. */
    public static final int MAX_NOTE = 2 * OCTAVE;
    public static final HornTuning DEFAULT = new HornTuning(Mood.SINGLE, OCTAVE, BlastStyle.NORMAL);

    private static final String[] NAMES = {"C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B"};
    /** The redstone strength that started a blast travels above the setting. */
    private static final int SIGNAL_SHIFT = 16;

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
            return "create_horns." + (advanced ? "chord." : "mood.") + name().toLowerCase(Locale.ROOT);
        }
    }

    public HornTuning {
        note = Mth.clamp(note, 0, MAX_NOTE);
    }

    public HornTuning(Mood mood, int note, BlastStyle style) {
        this(mood, note, style, HornMode.REDSTONE, false);
    }

    public HornTuning with(int moodIndex, int note) {
        return new HornTuning(Mood.values()[Mth.clamp(moodIndex, 0, Mood.values().length - 1)], note, style, mode, signalEngages);
    }

    public HornTuning with(BlastStyle style) {
        return new HornTuning(mood, note, style, mode, signalEngages);
    }

    public HornTuning with(HornMode mode) {
        return new HornTuning(mood, note, style, mode, signalEngages);
    }

    public HornTuning withSignalEngages(boolean signalEngages) {
        return new HornTuning(mood, note, style, mode, signalEngages);
    }

    /** Whether a siren in {@link HornMode#WIND} is ready to sound. */
    public boolean engaged(boolean powered) {
        return powered == signalEngages;
    }

    /** The same setting at the note closest to a playback speed. */
    public HornTuning atPitch(double pitch) {
        return with(mood.ordinal(), OCTAVE + (int) Math.round(OCTAVE * Math.log(pitch) / Math.log(2)));
    }

    /** Accepts anything, since it reads packets and NBT. */
    public static HornTuning decode(int value) {
        int notes = MAX_NOTE + 1;
        int moods = Mood.values().length;
        int styles = BlastStyle.values().length;
        int setting = value & (1 << SIGNAL_SHIFT) - 1;
        int modes = HornMode.values().length;
        if (value < 0 || setting >= notes * moods * styles * modes * 2) return DEFAULT;
        return new HornTuning(Mood.values()[setting / notes % moods], setting % notes, BlastStyle.byId(setting / (notes * moods) % styles),
                HornMode.byId(setting / (notes * moods * styles) % modes), setting >= notes * moods * styles * modes);
    }

    public int encode() {
        int modeAndSignal = (signalEngages ? HornMode.values().length : 0) + mode.ordinal();
        return ((modeAndSignal * BlastStyle.values().length + style.ordinal()) * Mood.values().length + mood.ordinal()) * (MAX_NOTE + 1) + note;
    }

    public static int withSignal(int encoded, int signal) {
        return encoded | Mth.clamp(signal, 0, 15) << SIGNAL_SHIFT;
    }

    public static int signal(int value) {
        return value < 0 ? 0 : value >> SIGNAL_SHIFT & 15;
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

    /** Pitch of a note against the recorded one. */
    public static double pitch(int note) {
        return Math.pow(2, (note - OCTAVE) / (double) OCTAVE);
    }

    /** @param rootKey the horn's recorded note as a MIDI key ({@code HornDefinition#rootKey}) */
    public String noteName(int rootKey) {
        return NAMES[Math.floorMod(rootKey + note - OCTAVE, OCTAVE)];
    }

    /** With its octave number, e.g. {@code C#5}. */
    public String scientificName(int rootKey) {
        return noteName(rootKey) + (Math.floorDiv(rootKey + note - OCTAVE, OCTAVE) - 1);
    }

    /** Distance from the recorded note, e.g. {@code +3}. */
    public String steps() {
        int steps = note - OCTAVE;
        return steps > 0 ? "+" + steps : Integer.toString(steps);
    }
}
