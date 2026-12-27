package com.radaeli.create_horns.showcase.symphony;

/**
 * Horns that sound the same wherever the camera is: from no side, at no distance and without the Doppler effect. For music,
 * where every cut would change the mix. The mixins of the showcase ask for it. It goes off as soon as the clip ends, and a
 * source is thrown away after its sound, so nothing of it is left.
 */
public final class FlatSound {
    private static volatile boolean on;

    private FlatSound() {}

    public static boolean on() {
        return on;
    }

    static void set(boolean flat) {
        on = flat;
    }
}
