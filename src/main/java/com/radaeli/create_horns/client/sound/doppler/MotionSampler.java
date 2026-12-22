package com.radaeli.create_horns.client.sound.doppler;

/**
 * Position and velocity (blocks per second) of one moving point, sampled once per tick. Holds primitives only.
 * This is the seam for a future propagation delay: a delayed sampler can feed {@link DopplerTracker} as is.
 */
public final class MotionSampler {
    /** A larger step in one tick is a teleport or a re-created entity, not movement. */
    static final double MAX_STEP = 5.0;

    private double x, y, z;
    private double vx, vy, vz;
    private boolean hasPosition;
    private boolean valid;

    /** Starts from a known previous-tick position, so the velocity is right from the first sample. */
    public void seed(double prevX, double prevY, double prevZ) {
        x = prevX;
        y = prevY;
        z = prevZ;
        hasPosition = true;
        valid = false;
    }

    /** Measures velocity from the previous sample. A first sample or a jump has position but no velocity. */
    public void sample(double newX, double newY, double newZ, double ticksPerSecond) {
        double dx = newX - x, dy = newY - y, dz = newZ - z;
        valid = hasPosition && dx * dx + dy * dy + dz * dz <= MAX_STEP * MAX_STEP;
        vx = valid ? dx * ticksPerSecond : 0;
        vy = valid ? dy * ticksPerSecond : 0;
        vz = valid ? dz * ticksPerSecond : 0;
        x = newX;
        y = newY;
        z = newZ;
        hasPosition = true;
    }

    /** Takes a velocity measured elsewhere (the server's updates). */
    public void set(double newX, double newY, double newZ, double newVx, double newVy, double newVz) {
        x = newX;
        y = newY;
        z = newZ;
        vx = newVx;
        vy = newVy;
        vz = newVz;
        hasPosition = true;
        valid = true;
    }

    public void reset() {
        hasPosition = false;
        valid = false;
        vx = vy = vz = 0;
    }

    public boolean hasPosition() { return hasPosition; }
    /** Whether the velocity is usable. */
    public boolean valid() { return valid; }
    public boolean still() { return vx == 0 && vy == 0 && vz == 0; }
    public double x() { return x; }
    public double y() { return y; }
    public double z() { return z; }
    public double vx() { return vx; }
    public double vy() { return vy; }
    public double vz() { return vz; }
}
