package com.radaeli.create_horns.api;

/** Arithmetic for the classes that do not depend on the game. */
public final class HornMath {
    private HornMath() {}

    public static float clamp(float value, float min, float max) {
        return Math.min(max, Math.max(value, min));
    }

    public static double clamp(double value, double min, double max) {
        return Math.min(max, Math.max(value, min));
    }

    public static float lerp(float delta, float from, float to) {
        return from + delta * (to - from);
    }
}
