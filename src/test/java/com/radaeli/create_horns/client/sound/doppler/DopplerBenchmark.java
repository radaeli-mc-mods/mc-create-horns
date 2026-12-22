package com.radaeli.create_horns.client.sound.doppler;

import java.util.Arrays;

/** Timing report for {@code gradlew dopplerBenchmark}. Reports only: wall time is too noisy to fail a build on. */
public final class DopplerBenchmark {
    private DopplerBenchmark() {}

    public static void main(String[] args) {
        for (int voices : new int[]{1, 24, 100, 1000}) {
            MotionSampler[] sources = new MotionSampler[voices];
            DopplerTracker[] trackers = new DopplerTracker[voices];
            for (int i = 0; i < voices; i++) {
                sources[i] = new MotionSampler();
                trackers[i] = new DopplerTracker();
            }
            MotionSampler listener = new MotionSampler();
            for (int t = 0; t < 20_000; t++) DopplerCoreTest.tick(sources, trackers, listener, t);
            long[] nanos = new long[20_000];
            for (int t = 0; t < nanos.length; t++) {
                long start = System.nanoTime();
                DopplerCoreTest.tick(sources, trackers, listener, t);
                nanos[t] = System.nanoTime() - start;
            }
            Arrays.sort(nanos);
            System.out.printf("Doppler core, %4d voices: median %.4f ms, p99 %.4f ms per tick%n", voices,
                    nanos[nanos.length / 2] / 1e6, nanos[(int) (nanos.length * 0.99)] / 1e6);
        }
    }
}
