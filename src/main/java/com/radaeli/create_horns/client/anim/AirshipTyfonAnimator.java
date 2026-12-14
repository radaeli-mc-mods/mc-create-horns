package com.radaeli.create_horns.client.anim;

import java.util.List;

import com.radaeli.create_horns.api.HornPhase;

/**
 * {@code airship_tyfon}: the manometer needle snaps clockwise (-175 deg, overshoot -190) into the crimson red
 * zone and trembles violently under pressure; the twin giant resonators recoil and breathe out of phase; on
 * release the west side bleed valve pops outward (-1.2 px X) as pressure drops.
 */
public final class AirshipTyfonAnimator extends HornAnimator {
    public static final int BELL_LEFT = 0, BELL_RIGHT = 1, NEEDLE = 2, VALVE = 3;
    private static final List<Part> PARTS = List.of(
            new Part("bell_left", 4, 9, 0, -1),
            new Part("bell_right", 12, 9, 0, -1),
            new Part("needle", 15.5f, 9, 8, -1),
            new Part("valve", 1, 9, 8, -1));
    private static final List<Emitter> EMITTERS = List.of(
            new Emitter("emitter_left", 4, 9, -16, 0, 0, -1),
            new Emitter("emitter_right", 12, 9, -16, 0, 0, -1),
            new Emitter("emitter_bleed", 0, 9, 8, -1, 0, 0));

    // --- tuning (mirrored in blockbench/tools/render_anim.py) ---
    static final float NEEDLE_RED = -175f;
    static final float NEEDLE_UP_W = 28f, NEEDLE_UP_Z = 0.42f;
    static final float NEEDLE_DN_W = 10f, NEEDLE_DN_Z = 0.72f;
    static final float NEEDLE_TREMBLE = 8f;
    static final float BELL_JOLT_W = 30f, BELL_JOLT_Z = 0.30f, BELL_JOLT_PX = 0.4f;
    static final int RIGHT_DELAY = 2;
    static final float BELL_WOB_DEG = 0.55f, BELL_BREATH = 0.025f, BELL_HZ = 4.6f;
    static final float VALVE_W = 24f, VALVE_Z = 0.45f, VALVE_POP_PX = -1.2f;

    private final SpringDamper needle = new SpringDamper(NEEDLE_DN_W, NEEDLE_DN_Z).ceiling(0f, 0.15f);
    private final SpringDamper joltLeft = new SpringDamper(BELL_JOLT_W, BELL_JOLT_Z);
    private final SpringDamper joltRight = new SpringDamper(BELL_JOLT_W, BELL_JOLT_Z);
    private final SpringDamper valve = new SpringDamper(VALVE_W, VALVE_Z);
    private final HarmonicJitter needleJitter = new HarmonicJitter(0.6f, 14f, 0f, 0.4f, 23f, 1.3f);
    private final HarmonicJitter wobL = new HarmonicJitter(0.65f, 4.1f, 0f, 0.35f, 5.7f, 1.1f);
    private final HarmonicJitter wobR = new HarmonicJitter(0.65f, 4.5f, 2.2f, 0.35f, 6.1f, 0.4f);
    private boolean pressurised;
    private int rightPending = -1;
    private float envelope;

    public AirshipTyfonAnimator() {
        super(PARTS);
    }

    @Override
    public List<Emitter> emitters() {
        return EMITTERS;
    }

    @Override
    public void seed(float seed) {
        super.seed(seed);
        needleJitter.seed(seed);
        wobL.seed(seed * 1.1f);
        wobR.seed(seed * 1.5f);
    }

    @Override
    protected void onPhase(HornPhase from, HornPhase to, EnvelopeProgress e) {
        boolean now = e.sounding();
        if (now && !pressurised) {
            needle.tune(NEEDLE_UP_W, NEEDLE_UP_Z).target(NEEDLE_RED);
            if (to != HornPhase.SUSTAIN) {
                joltLeft.kickToPeak(BELL_JOLT_PX);
                rightPending = RIGHT_DELAY;
            }
        } else if (!now && pressurised) {
            needle.tune(NEEDLE_DN_W, NEEDLE_DN_Z).target(0f);
            valve.kickToPeak(VALVE_POP_PX);
            rightPending = -1;
        }
        pressurised = now;
    }

    @Override
    protected void onTick(EnvelopeProgress e) {
        if (rightPending >= 0 && rightPending-- == 0) joltRight.kickToPeak(BELL_JOLT_PX);
        envelope = e.envelope;
        needle.tick();
        joltLeft.tick();
        joltRight.tick();
        valve.tick();
    }

    @Override
    protected void animate(EnvelopeProgress frame, float partialTick) {
        float t = frame.seconds;
        float a = frame.envelope;
        motion[NEEDLE].rotX = needle.value(partialTick) + NEEDLE_TREMBLE * a * needleJitter.sample(t);
        motion[VALVE].moveX = valve.value(partialTick);

        motion[BELL_LEFT].moveZ = joltLeft.value(partialTick);
        motion[BELL_RIGHT].moveZ = joltRight.value(partialTick);
        if (a > 0.001f) {
            float sl = 1f + BELL_BREATH * 0.5f * a * (1f + (float) Math.sin(2 * Math.PI * BELL_HZ * t + seed));
            motion[BELL_LEFT].scaleX = sl;
            motion[BELL_LEFT].scaleY = sl;
            motion[BELL_LEFT].rotX = BELL_WOB_DEG * a * wobL.sample(t);

            float sr = 1f + BELL_BREATH * 0.5f * a * (1f + (float) Math.sin(2 * Math.PI * BELL_HZ * t + Math.PI + seed));
            motion[BELL_RIGHT].scaleX = sr;
            motion[BELL_RIGHT].scaleY = sr;
            motion[BELL_RIGHT].rotX = BELL_WOB_DEG * a * wobR.sample(t);
        }
    }

    @Override
    public boolean isAtRest() {
        return !pressurised && rightPending < 0 && envelope <= 0.0001f
                && needle.isSettled() && joltLeft.isSettled() && joltRight.isSettled() && valve.isSettled();
    }
}
