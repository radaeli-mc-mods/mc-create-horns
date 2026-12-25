package com.radaeli.create_horns.client.sound.doppler;

import com.radaeli.create_horns.api.HornMath;

/**
 * Doppler physics as plain arithmetic: no game types, no state, no allocation. Speeds are blocks per second
 * (1 block = 1 m). The result multiplies the note pitch; it never goes through OpenAL's own Doppler, whose
 * global settings belong to other mods (Sable changes them).
 */
public final class DopplerModel {
    public static final double SPEED_OF_SOUND = 343.0;
    /** Bounds that keep every note (0.75..1.33) inside the engine's 0.5..2.0 pitch range. */
    public static final float MIN_FACTOR = 0.67f;
    public static final float MAX_FACTOR = 1.5f;

    /** Each side is capped well below the speed of sound, where the formula diverges. */
    private static final double MAX_SPEED = SPEED_OF_SOUND * 0.5;
    /** Closing speeds under this are inaudible (about 1 cent) and mostly interpolation noise. */
    private static final double DEAD_ZONE = 0.25;
    /** Softens the direction flip when source and listener almost touch. */
    private static final double SOFTENING_SQR = 1.5 * 1.5;

    private DopplerModel() {}

    /** Component of velocity {@code v} along the offset {@code d}: positive when moving towards its far end. */
    public static double speedAlong(double dx, double dy, double dz, double vx, double vy, double vz) {
        return (dx * vx + dy * vy + dz * vz) / Math.sqrt(dx * dx + dy * dy + dz * dz + SOFTENING_SQR);
    }

    /**
     * Perceived pitch multiplier.
     *
     * @param sourceSpeed   speed of the source towards the listener
     * @param listenerSpeed speed of the listener towards the source
     * @param strength      0 disables, 1 is physical, 2 doubles the shift in semitones
     */
    public static float factor(double sourceSpeed, double listenerSpeed, double strength) {
        if (!(strength > 0) || !(Math.abs(sourceSpeed + listenerSpeed) >= DEAD_ZONE)) return 1f;
        double source = HornMath.clamp(sourceSpeed, -MAX_SPEED, MAX_SPEED);
        double listener = HornMath.clamp(listenerSpeed, -MAX_SPEED, MAX_SPEED);
        double factor = (SPEED_OF_SOUND + listener) / (SPEED_OF_SOUND - source);
        if (strength != 1.0) factor = Math.pow(factor, strength);
        return (float) HornMath.clamp(factor, MIN_FACTOR, MAX_FACTOR);
    }
}
