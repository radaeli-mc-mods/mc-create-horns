package com.radaeli.create_horns.showcase.film;

import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.LockSupport;

/**
 * Time for a film. While it runs, each picture is 1/60 of a second after the one before, however long the game takes to
 * draw it, and the server waits for the ticks of the client. Live, the pictures keep to the clock of the computer instead,
 * so that the sound goes with them, and one that comes late takes the place of those it missed. The mixins of the showcase
 * ask for it.
 */
public final class FrameClock {
    public static final int FPS = 60;
    private static final int FRAMES_PER_TICK = FPS / 20;

    private static volatile boolean running, live;
    private static final Semaphore TICKS = new Semaphore(0);
    private static int frame, step;
    private static long start;

    private FrameClock() {}

    public static boolean running() {
        return running;
    }

    /** The picture on the way, from 0. Before the first tick it is -1. */
    static int frame() {
        return frame;
    }

    /** Sixtieths of a second from the picture before to this one: more than 1 when the game was late. */
    static int step() {
        return step;
    }

    static void start(boolean live) {
        FrameClock.live = live;
        frame = -1;
        step = 1;
        start = System.nanoTime();
        TICKS.drainPermits();
        running = true;
    }

    static void stop() {
        running = false;
    }

    /** Goes to the next picture. Returns how many ticks of the game come before it. */
    public static int advance() {
        return advanceTo(live ? due() : frame + 1);
    }

    /** Every tick on the way counts, also when pictures are missed. */
    public static int advanceTo(int next) {
        int before = frame;
        frame = next;
        step = next - before;
        return Math.floorDiv(next, FRAMES_PER_TICK) - Math.floorDiv(before, FRAMES_PER_TICK);
    }

    /** Waits for the time of the next picture, or goes to the one whose time it is already. */
    private static int due() {
        long time = start + (frame + 1) * 1_000_000_000L / FPS;
        for (long left = time - System.nanoTime(); left > 0; left = time - System.nanoTime()) {
            // The computer may wake up more than a millisecond late
            if (left > 2_500_000) LockSupport.parkNanos(left - 2_000_000);
            else Thread.onSpinWait();
        }
        return Math.max(frame + 1, (int) ((System.nanoTime() - start) * FPS / 1_000_000_000L));
    }

    public static float partialTick() {
        return Math.max(0, frame) % FRAMES_PER_TICK / (float) FRAMES_PER_TICK;
    }

    public static float deltaTicks() {
        return (float) step / FRAMES_PER_TICK;
    }

    /** For what moves by the clock of the computer, like the shaders. */
    public static long nanos() {
        return start + (frame + 1) * 1_000_000_000L / FPS;
    }

    static void clientTicked() {
        TICKS.release();
    }

    /** On the server, before a tick. */
    static void awaitClient() {
        try {
            while (running && !live && !TICKS.tryAcquire(50, TimeUnit.MILLISECONDS)) Thread.onSpinWait();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
