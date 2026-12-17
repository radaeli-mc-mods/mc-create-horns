package com.radaeli.create_horns.client.anim;

import java.util.List;

import com.radaeli.create_horns.api.HornPhase;

/**
 * {@code ship_foghorn}: the side piston snaps back 2 px into its cylinder in ~1-2 ticks and thunks against the
 * end stop, holds through the loop with a faint throb, and returns on a heavy damped spring at release. The
 * attack jolts the whole bell +0.5 px (fast underdamped spring); during the loop the bell vibrates slowly and
 * heavily (+-0.6 deg at 4-6 Hz, scale 1..1.02 breathing).
 */
public final class ShipFoghornAnimator extends HornAnimator {
    public static final int BELL = 0, PISTON = 1;
    private static final List<Part> PARTS = List.of(
            new Part("bell", 8, 9, 0, -1),
            new Part("piston", 15, 10, 5, -1));
    private static final List<Emitter> EMITTERS = List.of(
            new Emitter("emitter_mouth", 8, 9, -16, 0, 0, -1),
            new Emitter("emitter_exhaust", 0, 11, 10.5f, -1, 0, 0));

    // --- tuning (mirrored in blockbench/tools/render_anim.py) ---
    static final float PISTON_PX = 2f;
    static final float SNAP_OMEGA = 55f, SNAP_ZETA = 0.7f, STOP_BOUNCE = 0.25f;
    static final float RETURN_OMEGA = 9f, RETURN_ZETA = 0.8f;
    static final float THROB_PX = 0.06f, THROB_HZ = 5f;
    static final float JOLT_OMEGA = 32f, JOLT_ZETA = 0.28f, JOLT_PX = 0.5f, RELEASE_JOLT_PX = -0.2f;
    static final float WOBBLE_DEG = 0.6f, BREATH_SCALE = 0.02f, BREATH_HZ = 5f;

    private final SpringDamper piston = new SpringDamper(RETURN_OMEGA, RETURN_ZETA).ceiling(PISTON_PX, STOP_BOUNCE);
    private final SpringDamper jolt = new SpringDamper(JOLT_OMEGA, JOLT_ZETA);
    private final HarmonicJitter wobbleX = new HarmonicJitter(0.65f, 4.3f, 0f, 0.35f, 5.9f, 1.3f);
    private final HarmonicJitter wobbleY = new HarmonicJitter(0.6f, 4.9f, 0.4f, 0.4f, 5.3f, 2.2f);
    private boolean pressurised;
    private float envelope;

    public ShipFoghornAnimator() {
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
        wobbleY.seed(seed * 1.4f);
    }

    @Override
    protected void onPhase(HornPhase from, HornPhase to, EnvelopeProgress e) {
        boolean now = e.sounding();
        if (now && !pressurised) {
            piston.tune(SNAP_OMEGA, SNAP_ZETA).target(PISTON_PX);
        } else if (!now && pressurised) {
            piston.tune(RETURN_OMEGA, RETURN_ZETA).target(0);
            jolt.kickToPeak(RELEASE_JOLT_PX);
        }
        if (now && to != HornPhase.SUSTAIN) jolt.kickToPeak(JOLT_PX);
        pressurised = now;
    }

    @Override
    protected void onTick(EnvelopeProgress e) {
        envelope = e.envelope;
        piston.tick();
        jolt.tick();
    }

    @Override
    protected void animate(EnvelopeProgress frame, float partialTick) {
        float t = frame.seconds;
        float a = frame.envelope;
        motion[PISTON].moveZ = piston.value(partialTick) - THROB_PX * a * 0.5f * (1 + (float) Math.sin(2 * Math.PI * THROB_HZ * t));
        Motion bell = motion[BELL];
        bell.moveZ = jolt.value(partialTick);
        if (a > 0.001f) {
            bell.rotX = WOBBLE_DEG * a * wobbleX.sample(t);
            bell.rotY = WOBBLE_DEG * a * wobbleY.sample(t);
            float s = 1 + BREATH_SCALE * 0.5f * a * (1 + (float) Math.sin(2 * Math.PI * BREATH_HZ * t + seed));
            bell.scaleX = s;
            bell.scaleY = s;
        }
    }

    @Override
    public boolean isAtRest() {
        return !pressurised && envelope <= 0.0001f && piston.isSettled() && jolt.isSettled();
    }
}
