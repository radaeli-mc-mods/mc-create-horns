package com.radaeli.create_horns.gametest;

import java.util.Objects;

import net.minecraft.gametest.framework.GameTestAssertException;

/** Assertions that end a scenario. */
final class Check {
    private Check() {}

    static void that(boolean condition, String problem) {
        if (!condition) throw new GameTestAssertException(problem);
    }

    static void equal(Object expected, Object actual, String what) {
        that(Objects.equals(expected, actual), what + ": expected " + expected + ", got " + actual);
    }

    static void near(double expected, double actual, double tolerance, String what) {
        that(Math.abs(expected - actual) <= tolerance, what + ": expected " + expected + ", got " + actual);
    }
}
