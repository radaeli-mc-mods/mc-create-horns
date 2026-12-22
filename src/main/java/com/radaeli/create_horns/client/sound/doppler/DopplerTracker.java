package com.radaeli.create_horns.client.sound.doppler;

/** Smoothed Doppler factor of one voice. Holds primitives only; does no arithmetic while nothing moves. */
public final class DopplerTracker {
    /** Per-tick share of the gap to close: a time constant of about 100 ms. */
    private static final float SMOOTHING = 0.4f;
    private static final float SETTLED = 1e-4f;
    /** Ticks the last factor survives without a usable velocity (teleport, re-created carriage). */
    private static final int HOLD_TICKS = 2;

    private float factor = 1f;
    private boolean primed;
    private int heldTicks;

    public float factor() {
        return factor;
    }

    /** Advances one tick. The first tick with a known velocity adopts its factor at once, without a glide. */
    public void update(MotionSampler source, MotionSampler listener, double strength) {
        if (!source.valid() || !listener.valid()) {
            if (heldTicks++ >= HOLD_TICKS) approach(1f);
            primed = true;
            return;
        }
        heldTicks = 0;
        if (source.still() && listener.still()) {
            approach(1f);
            return;
        }
        double dx = listener.x() - source.x(), dy = listener.y() - source.y(), dz = listener.z() - source.z();
        approach(DopplerModel.factor(
                DopplerModel.speedAlong(dx, dy, dz, source.vx(), source.vy(), source.vz()),
                -DopplerModel.speedAlong(dx, dy, dz, listener.vx(), listener.vy(), listener.vz()),
                strength));
    }

    /** Glides back to the plain note (effect disabled, or source and listener on the same vehicle). */
    public void relax() {
        heldTicks = 0;
        approach(1f);
    }

    public void reset() {
        factor = 1f;
        primed = false;
        heldTicks = 0;
    }

    private void approach(float target) {
        if (!primed) {
            primed = true;
            factor = target;
        } else if (factor != target) {
            float gap = target - factor;
            factor = Math.abs(gap) < SETTLED ? target : factor + gap * SMOOTHING;
        }
    }
}
