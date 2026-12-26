package com.radaeli.create_horns.api;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Covers matrix ID VENTO-01. */
class WindCurveTest {
    @Test
    @DisplayName("VENTO-01: silent below 15 blocks/s, then 15 levels in equal steps up to 35")
    void equalSteps() {
        for (double speed : new double[] {-40, 0, 1, 14.99}) assertEquals(0, WindCurve.level(speed, 0));
        double step = 20 / 14.0;
        for (int level = 1; level <= 15; level++) {
            double from = 15 + (level - 1) * step;
            assertEquals(level, WindCurve.level(from + 1e-9, 0));
            assertEquals(level - 1, WindCurve.level(from - 1e-6, 0));
        }
        assertEquals(15, WindCurve.level(35, 0));
        assertEquals(15, WindCurve.level(200, 15));
    }

    @Test
    @DisplayName("VENTO-01: a speed that wavers around a step neither flickers nor cuts the siren")
    void hysteresis() {
        int level = WindCurve.level(15, 0);
        for (double speed : new double[] {14.8, 15.1, 14.1, 15}) assertEquals(1, level = WindCurve.level(speed, level));
        assertEquals(0, WindCurve.level(13.9, level));
        assertEquals(15, WindCurve.level(34.2, 15));
        assertEquals(14, WindCurve.level(33.9, 15));
        assertEquals(0, WindCurve.level(0, 15), "an abrupt stop goes straight to silence");
    }
}
