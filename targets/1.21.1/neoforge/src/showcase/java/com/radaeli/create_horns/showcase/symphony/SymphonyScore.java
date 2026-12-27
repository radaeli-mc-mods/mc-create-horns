package com.radaeli.create_horns.showcase.symphony;

import java.util.ArrayList;
import java.util.List;

import com.radaeli.create_horns.api.HornDefinition;
import com.radaeli.create_horns.registry.HornDefinitions;
import com.radaeli.create_horns.tuning.BlastStyle;
import com.radaeli.create_horns.tuning.HornTuning;
import com.radaeli.create_horns.tuning.HornTuning.Mood;

/**
 * The opening of Beethoven's Fifth, at half its speed so that the short notes stay apart. One tick is exactly the unit of
 * the arrangement. Every note has horns of its own, which are tuned to it once and wait for their signal.
 */
public final class SymphonyScore {
    /** When the last note is let go, counted from the first one. */
    public static final int LAST_RELEASE = 112;

    /**
     * A horn and all the times it sounds.
     *
     * @param column 0 to 3 from the left, by the note: E flat, G, F, D
     * @param note   of {@link HornTuning}
     * @param midi   the key it sounds, to check the note against the horn
     * @param ticks  how long each blast lasts
     */
    public record Part(HornDefinition horn, int column, int note, int midi, BlastStyle style, int ticks, int... starts) {
        public HornTuning tuning() {
            return new HornTuning(Mood.SINGLE, note, style);
        }
    }

    public static final List<Part> PARTS = parts();

    private SymphonyScore() {}

    private static List<Part> parts() {
        List<Part> parts = new ArrayList<>();
        shortNotes(parts, 1, 14, 11, 55, 0, 6, 12);
        longNote(parts, 0, 10, 7, 5, 15, 10, 51, 28, 18);
        shortNotes(parts, 2, 12, 9, 53, 54, 60, 66);
        longNote(parts, 3, 9, 6, 4, 14, 9, 50, 40, 72);
        return List.copyOf(parts);
    }

    private static void shortNotes(List<Part> parts, int column, int klaxon, int scooter, int midi, int... starts) {
        parts.add(new Part(HornDefinitions.KLAXON_HORN, column, klaxon, midi, BlastStyle.SHORT, 4, starts));
        parts.add(new Part(HornDefinitions.SCOOTER_BEEP, column, scooter, midi + 12, BlastStyle.SHORT, 4, starts));
    }

    /** The big horns let go a little before the small ones. */
    private static void longNote(List<Part> parts, int column, int klaxon, int scooter, int bugle, int tyfon, int foghorn, int midi,
                                 int ticks, int start) {
        parts.add(new Part(HornDefinitions.KLAXON_HORN, column, klaxon, midi, BlastStyle.NORMAL, ticks, start));
        parts.add(new Part(HornDefinitions.SCOOTER_BEEP, column, scooter, midi + 12, BlastStyle.NORMAL, ticks, start));
        parts.add(new Part(HornDefinitions.BRASS_BUGLE, column, bugle, midi + 12, BlastStyle.NORMAL, ticks - 2, start));
        parts.add(new Part(HornDefinitions.AIRSHIP_TYFON, column, tyfon, midi, BlastStyle.NORMAL, ticks - 2, start));
        parts.add(new Part(HornDefinitions.SHIP_FOGHORN, column, foghorn, midi - 12, BlastStyle.NORMAL, ticks - 2, start));
    }
}
