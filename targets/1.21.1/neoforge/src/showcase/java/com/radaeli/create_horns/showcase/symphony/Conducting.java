package com.radaeli.create_horns.showcase.symphony;

import java.util.List;

/**
 * What the score asks from the one who conducts it, in the ticks of its notes.
 *
 * @param bars    one beat each
 * @param taps    short notes that get a flick of the wrist
 * @param entries kinds of horns that come back after a long rest
 */
public record Conducting(List<Gesture> gestures, List<Bar> bars, List<Tap> taps, List<Entry> entries) {
    public enum Move {
        /** The arms rise and the orchestra breathes in. */
        PREPARE,
        /** The lowest point of the hand, right on the tick. */
        BEAT,
        /** A fermata: open arms, almost still until the next cut. */
        HOLD,
        /** Closes the sound. */
        CUT
    }

    /**
     * @param strength from 0 to 1
     * @param step     1 to 4: down, in, out and up, so that four bars in a row are not the same
     */
    public record Gesture(int tick, Move move, double strength, int step) {}

    /**
     * @param trend  1 when the music grows and -1 when it fades
     * @param smooth from 0 for a dry beat to 1 for a round one
     * @param focus  horn with the melody
     */
    public record Bar(int tick, double strength, double trend, double smooth, String focus) {}

    public record Tap(int tick, double strength) {}

    public record Entry(int tick, String horn) {}

    public static Conducting load(String name) {
        ScoreFile file = new ScoreFile(name);
        return new Conducting(
                file.list("gestures", g -> new Gesture(g.get(0).getAsInt(), Move.valueOf(g.get(1).getAsString()), g.get(2).getAsDouble(), g.get(3).getAsInt())),
                file.list("bars", b -> new Bar(b.get(0).getAsInt(), b.get(1).getAsDouble(), b.get(2).getAsDouble(), b.get(3).getAsDouble(), b.get(4).getAsString())),
                file.list("taps", t -> new Tap(t.get(0).getAsInt(), t.get(1).getAsDouble())),
                file.list("entries", e -> new Entry(e.get(0).getAsInt(), e.get(1).getAsString())));
    }

    /** The bar that sounds at a time, or the first one before them all. */
    public Bar bar(double time) {
        int low = 0, high = bars.size() - 1;
        while (low < high) {
            int middle = (low + high + 1) / 2;
            if (bars.get(middle).tick <= time) low = middle;
            else high = middle - 1;
        }
        return bars.get(low);
    }
}
