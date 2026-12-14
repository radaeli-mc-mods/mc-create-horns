package com.radaeli.create_horns.client.anim;

import java.util.List;

import com.radaeli.create_horns.api.HornPhase;

/**
 * {@code klaxon_horn}: the rotor's angular speed follows the audio envelope (spin-up on {@code start}, full
 * ~720 deg/s through the loop, spin-down with the pitch drop of {@code end}; the angle is kept, never snapped
 * back). The cone pulses (scale Z 1..1.06, X/Y 1..1.03, ~9 Hz) and wobbles +-1 deg while sounding, with a
 * spring "pop" on the attack.
 */
public final class KlaxonAnimator extends HornAnimator {
    public static final int ROTOR = 0, CONE = 1;
    private static final List<Part> PARTS = List.of(
            new Part("rotor", 8, 8, 12, -1),
            new Part("cone", 8, 8, 10, -1));
    private static final List<Emitter> EMITTERS = List.of(new Emitter("emitter_mouth", 8, 8, 2, 0, 0, -1));

    // --- tuning (mirrored in blockbench/tools/render_anim.py) ---
    static final float MAX_DEG_PER_SECOND = 720f;
    static final float PULSE_HZ = 9f, PULSE_Z = 0.06f, PULSE_XY = 0.03f, WOBBLE_DEG = 1f;
    static final float POP_OMEGA = 30f, POP_ZETA = 0.3f, POP_PEAK = 0.05f;

    private final SpringDamper pop = new SpringDamper(POP_OMEGA, POP_ZETA);
    private final HarmonicJitter wobbleX = new HarmonicJitter(1f, 6.3f, 0f);
    private final HarmonicJitter wobbleY = new HarmonicJitter(1f, 7.7f, 2f);
    private float angle;
    private float prevAngle;
    private float speed;

    public KlaxonAnimator() {
        super(PARTS);
    }

    @Override
    public List<Emitter> emitters() {
        return EMITTERS;
    }

    @Override
    public void seed(float seed) {
        super.seed(seed);
        wobbleX.seed(seed);
        wobbleY.seed(seed * 1.3f);
        angle = prevAngle = (seed * 57.3f) % 360f; // rest angle differs per horn
    }

    @Override
    protected void onPhase(HornPhase from, HornPhase to, EnvelopeProgress e) {
        if (to == HornPhase.ATTACK || (to == HornPhase.ONESHOT)) pop.kickToPeak(POP_PEAK);
    }

    @Override
    protected void onTick(EnvelopeProgress e) {
        speed = e.envelope;
        prevAngle = angle;
        angle += MAX_DEG_PER_SECOND * SpringDamper.TICK_SECONDS * speed;
        if (angle >= 360f) {
            angle -= 360f;
            prevAngle -= 360f;
        }
        pop.tick();
    }

    @Override
    protected void animate(EnvelopeProgress frame, float partialTick) {
        motion[ROTOR].rotZ = -(prevAngle + (angle - prevAngle) * partialTick);
        float a = frame.envelope;
        float p = pop.value(partialTick);
        if (a > 0.001f || Math.abs(p) > 0.0005f) {
            float t = frame.seconds;
            double w = 2 * Math.PI * PULSE_HZ * t;
            motion[CONE].scaleZ = 1 + PULSE_Z * 0.5f * a * (1 + (float) Math.sin(w)) + p;
            float xy = 1 + PULSE_XY * 0.5f * a * (1 + (float) Math.sin(w + 0.6)) + p * 0.5f;
            motion[CONE].scaleX = xy;
            motion[CONE].scaleY = xy;
            motion[CONE].rotX = WOBBLE_DEG * a * wobbleX.sample(t);
            motion[CONE].rotY = WOBBLE_DEG * a * wobbleY.sample(t);
        }
    }

    @Override
    public boolean isAtRest() {
        return speed <= 0.0001f && angle == prevAngle && pop.isSettled();
    }
}
