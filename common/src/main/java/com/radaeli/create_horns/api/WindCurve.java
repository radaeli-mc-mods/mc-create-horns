package com.radaeli.create_horns.api;

/**
 * How loud a wind-driven horn sounds at an airspeed: silent below {@link #START}, then up in equal steps to
 * {@link #FULL}, where it blows as with a redstone signal of 15.
 */
public final class WindCurve {
    /** Airspeed that starts the horn, in blocks per second. */
    public static final double START = 15;
    /** Airspeed of its full strength. */
    public static final double FULL = 35;
    public static final int LEVELS = 15;
    /** A level is only left this much below the speed that it starts at, so that the horn does not flicker between two. */
    public static final double MARGIN = 1;

    private WindCurve() {}

    /** Level from 0, silent, to {@link #LEVELS}, for a horn that is at {@code current}. */
    public static int level(double speed, int current) {
        int level = level(speed);
        return level >= current ? level : Math.min(current, level(speed + MARGIN));
    }

    private static int level(double speed) {
        if (speed < START) return 0;
        return Math.min(LEVELS, 1 + (int) ((speed - START) * (LEVELS - 1) / (FULL - START)));
    }
}
