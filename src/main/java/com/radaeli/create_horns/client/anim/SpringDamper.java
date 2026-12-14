package com.radaeli.create_horns.client.anim;

/**
 * Damped spring on one scalar, stepped once per game tick (with fixed substeps) and read with a partial tick.
 * Like a CSS spring transition, but the target can change at any time and the motion keeps its velocity.
 *
 * <p>Each {@link #tick()} advances the spring from time {@code t} to {@code t + 1 tick}; {@link #value(float)}
 * interpolates between the two, so a frame at {@code gameTime + partialTick} reads the value at that instant.
 *
 * <p>Optional hard stops ({@link #floor}, {@link #ceiling}) reflect the velocity with a restitution factor,
 * which gives physical bounces (weather caps falling shut, a piston hitting its cylinder end).
 *
 * <p>Mirrored in {@code blockbench/tools/render_anim.py}; keep both in step.
 */
public final class SpringDamper {
    public static final float TICK_SECONDS = 0.05f;
    private static final int SUBSTEPS = 8;

    private float omega;
    private float zeta;
    private float target;
    private float pos;
    private float prevPos;
    private float vel;
    private float floor = Float.NEGATIVE_INFINITY;
    private float ceiling = Float.POSITIVE_INFINITY;
    private float restitution = 0.3f;

    /**
     * @param omega natural frequency in rad/s (higher = snappier)
     * @param zeta  damping ratio (1 = critical, below 1 overshoots)
     */
    public SpringDamper(float omega, float zeta) {
        this.omega = omega;
        this.zeta = zeta;
    }

    /** Changes stiffness/damping without touching position or velocity. */
    public SpringDamper tune(float omega, float zeta) {
        this.omega = omega;
        this.zeta = zeta;
        return this;
    }

    public SpringDamper target(float target) {
        this.target = target;
        return this;
    }

    public SpringDamper floor(float floor, float restitution) {
        this.floor = floor;
        this.restitution = restitution;
        return this;
    }

    public SpringDamper ceiling(float ceiling, float restitution) {
        this.ceiling = ceiling;
        this.restitution = restitution;
        return this;
    }

    public float target() {
        return target;
    }

    public float position() {
        return pos;
    }

    public float velocity() {
        return vel;
    }

    /** Adds velocity (units per second), e.g. a structural jolt. */
    public void impulse(float velocity) {
        vel += velocity;
    }

    /**
     * Velocity kick that makes a spring at rest peak at {@code peak} (same sign) before settling back. Uses the
     * analytic impulse response of the damped oscillator, so the peak is exact for the current tuning.
     */
    public void kickToPeak(float peak) {
        vel += peak / impulsePeakPerVelocity(omega, zeta);
    }

    /** Peak displacement per unit initial velocity of a spring released at its target. */
    static float impulsePeakPerVelocity(float omega, float zeta) {
        if (zeta >= 0.999f) return (float) (1.0 / (omega * Math.E)); // critical: peak at t = 1/omega
        double wd = omega * Math.sqrt(1 - zeta * zeta);
        double tPeak = Math.atan2(Math.sqrt(1 - zeta * zeta), zeta) / wd;
        return (float) (Math.exp(-zeta * omega * tPeak) * Math.sin(wd * tPeak) / wd);
    }

    /** Jumps to a value with no motion (also clears the interpolation history). */
    public void snap(float value) {
        pos = prevPos = value;
        vel = 0;
    }

    public void tick() {
        prevPos = pos;
        float dt = TICK_SECONDS / SUBSTEPS;
        float k = omega * omega;
        float c = 2 * zeta * omega;
        for (int i = 0; i < SUBSTEPS; i++) {
            vel += (-k * (pos - target) - c * vel) * dt;
            pos += vel * dt;
            if (pos < floor) {
                pos = floor;
                if (vel < 0) vel = restingContact(-vel * restitution, k * (floor - target), dt);
            } else if (pos > ceiling) {
                pos = ceiling;
                if (vel > 0) vel = -restingContact(vel * restitution, k * (target - ceiling), dt);
            }
        }
    }

    /**
     * Bounce speed after hitting a stop, or 0 when the spring presses into the stop harder than the bounce
     * could lift off (resting contact; avoids endless micro-bounces).
     */
    private static float restingContact(float bounceSpeed, float pressAcceleration, float dt) {
        return bounceSpeed < Math.max(0, pressAcceleration) * dt * 2 ? 0 : bounceSpeed;
    }

    public float value(float partialTick) {
        return prevPos + (pos - prevPos) * partialTick;
    }

    public boolean isSettled() {
        return Math.abs(pos - target) < 0.01f && Math.abs(vel) < 0.05f && Math.abs(pos - prevPos) < 0.001f
                || (pos == floor && target <= floor && Math.abs(vel) < 0.05f && pos == prevPos);
    }
}
