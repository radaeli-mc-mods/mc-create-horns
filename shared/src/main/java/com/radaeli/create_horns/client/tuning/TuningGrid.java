package com.radaeli.create_horns.client.tuning;

import net.minecraft.util.Mth;

import com.radaeli.create_horns.tuning.HornTuning;
import com.radaeli.create_horns.tuning.HornTuning.Mood;

/** Where the notes are on the tuning screen: a row per mood and a column per note, from the corner of the first track. */
record TuningGrid(int left, int top) {
    static final int ROW = 11;
    /** Create's distance between two marks with 4 values between them. */
    static final int COLUMN = 12;
    private static final int MARK = 7;
    static final int WIDTH = HornTuning.MAX_NOTE * COLUMN + MARK;
    static final int HEIGHT = Mood.values().length * ROW;
    /** Width of the brass frame, which still counts as part of the tracks. */
    private static final int EDGE = 4;

    int markX(int note) {
        return left + note * COLUMN;
    }

    int centerX(int note) {
        return markX(note) + MARK / 2;
    }

    int rowY(Mood mood) {
        return top + mood.ordinal() * ROW;
    }

    boolean contains(double x, double y) {
        return x >= left - EDGE && x < left + WIDTH + EDGE && y >= top - EDGE && y < top + HEIGHT + EDGE;
    }

    /** The cell closest to a point, which may be outside the tracks. */
    HornTuning at(double x, double y, HornTuning tuning) {
        int row = Mth.floor((y - top) / ROW);
        int note = Mth.floor((x - centerX(0) + COLUMN / 2.0) / COLUMN);
        return tuning.with(row, Mth.clamp(note, 0, HornTuning.MAX_NOTE));
    }
}
