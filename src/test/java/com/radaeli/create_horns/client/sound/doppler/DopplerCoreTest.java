package com.radaeli.create_horns.client.sound.doppler;

import java.lang.management.ManagementFactory;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Matrix IDs DOP-01..DOP-03: Doppler arithmetic, smoothing and its zero-allocation guarantee. */
class DopplerCoreTest {
    private static double semitones(double factor) {
        return 12 * Math.log(factor) / Math.log(2);
    }

    @Test
    @DisplayName("DOP-01: Physical shift at train speeds, symmetry, strength, bounds and hostile input")
    void dop01Model() {
        assertEquals(1.47, semitones(DopplerModel.factor(28, 0, 1)), 0.02);
        assertEquals(-1.36, semitones(DopplerModel.factor(-28, 0, 1)), 0.02);
        assertEquals(1.36, semitones(DopplerModel.factor(0, 28, 1)), 0.02);
        assertEquals(2.83, semitones(DopplerModel.factor(28, 28, 1)), 0.02);

        // Moving together cancels out exactly, whatever the speed
        for (double v = -160; v <= 160; v += 7) assertEquals(1f, DopplerModel.factor(v, -v, 1));

        assertEquals(1f, DopplerModel.factor(28, 0, 0));
        assertEquals(2 * semitones(DopplerModel.factor(20, 0, 1)), semitones(DopplerModel.factor(20, 0, 2)), 1e-4);
        assertEquals(1f, DopplerModel.factor(0.1, 0, 1));

        float previous = 0;
        for (double v = -2000; v <= 2000; v += 5) {
            float f = DopplerModel.factor(v, 0, 1);
            assertTrue(f >= DopplerModel.MIN_FACTOR && f <= DopplerModel.MAX_FACTOR, "factor at " + v);
            assertTrue(f >= previous, "monotonic at " + v);
            previous = f;
        }
        // Every note stays inside the engine's pitch range without clipping
        assertTrue(1.33f * DopplerModel.MAX_FACTOR <= 2.0f);
        assertTrue(0.75f * DopplerModel.MIN_FACTOR >= 0.5f);

        assertEquals(1f, DopplerModel.factor(Double.NaN, 0, 1));
        assertEquals(1f, DopplerModel.factor(28, 0, Double.NaN));
        assertTrue(Float.isFinite(DopplerModel.factor(Double.POSITIVE_INFINITY, 0, 2)));
        assertEquals(0, DopplerModel.speedAlong(0, 0, 0, 40, 0, 0));
    }

    @Test
    @DisplayName("DOP-02: Pass-by glides without steps, jumps are held then relaxed, and first sample needs no glide")
    void dop02Tracker() {
        MotionSampler source = new MotionSampler();
        MotionSampler listener = new MotionSampler();
        DopplerTracker tracker = new DopplerTracker();
        listener.set(0, 0, 0, 0, 0, 0);

        // 28 blocks/s straight through the listener, the worst case for the direction flip
        double x = -60;
        source.seed(x - 1.4, 0, 0);
        source.sample(x, 0, 0, 20);
        tracker.update(source, listener, 1);
        assertEquals(1.0889, tracker.factor(), 0.001);
        float previous = tracker.factor();
        while (x < 60) {
            x += 1.4;
            source.sample(x, 0, 0, 20);
            tracker.update(source, listener, 1);
            assertTrue(tracker.factor() <= previous + 1e-6, "never bounces back");
            assertTrue(Math.abs(semitones(tracker.factor() / previous)) < 0.9, "no step at " + x);
            previous = tracker.factor();
        }
        assertEquals(0.9245, previous, 0.001);

        // Teleport: held for two ticks, and the new place starts from a clean sample
        source.sample(5000, 0, 0, 20);
        assertFalse(source.valid());
        tracker.update(source, listener, 1);
        assertEquals(previous, tracker.factor());
        for (int i = 0; i < 40; i++) {
            source.sample(5000, 0, 0, 20);
            tracker.update(source, listener, 1);
        }
        assertEquals(1f, tracker.factor());
    }

    /** One tick of {@code voices} horns on a moving vehicle with a moving listener. */
    static void tick(MotionSampler[] sources, DopplerTracker[] trackers, MotionSampler listener, int tick) {
        double x = (tick % 200) - 100;
        listener.sample(0, 0, tick * 0.2, 20);
        for (int i = 0; i < sources.length; i++) {
            sources[i].sample(x, i, 3, 20);
            trackers[i].update(sources[i], listener, 1.5);
        }
    }

    @Test
    @DisplayName("DOP-03: 100 voices for 1000 ticks allocate nothing")
    void dop03NoAllocation() {
        MotionSampler[] sources = new MotionSampler[100];
        DopplerTracker[] trackers = new DopplerTracker[100];
        for (int i = 0; i < 100; i++) {
            sources[i] = new MotionSampler();
            trackers[i] = new DopplerTracker();
        }
        MotionSampler listener = new MotionSampler();
        var threads = (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();
        threads.getCurrentThreadAllocatedBytes();
        // The JVM may charge the thread a few one-off bytes (JIT, lazy linking) on some platforms. An
        // allocation made by the code itself shows up in every window, so one clean window proves there is none.
        long fewest = Long.MAX_VALUE;
        for (int window = 0; window < 10 && fewest != 0; window++) {
            long before = threads.getCurrentThreadAllocatedBytes();
            for (int t = window * 1000; t < (window + 1) * 1000; t++) tick(sources, trackers, listener, t);
            fewest = Math.min(fewest, threads.getCurrentThreadAllocatedBytes() - before);
        }
        assertEquals(0, fewest, "bytes allocated in the cleanest window of 1000 ticks");
    }
}
