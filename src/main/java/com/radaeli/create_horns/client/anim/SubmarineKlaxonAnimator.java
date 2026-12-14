package com.radaeli.create_horns.client.anim;

import java.util.List;

import com.radaeli.create_horns.api.HornPhase;

/**
 * {@code submarine_klaxon}: the top crimson beacon lights up fullbright and rotates continuously (~420 deg/s);
 * the 3 front louvers open and close in sync with the rhythmic submarine dive pulse (~1.35 Hz) and slam shut
 * with a crisp bounce on release.
 */
public final class SubmarineKlaxonAnimator extends HornAnimator {
    public static final int LAMP = 0, LOUVER_TOP = 1, LOUVER_MID = 2, LOUVER_BOT = 3;
    private static final List<Part> PARTS = List.of(
            new Part("lamp", 8, 13.5f, 9, -1),
            new Part("louver_top", 8, 9.5f, 3.5f, -1),
            new Part("louver_mid", 8, 7.5f, 3.5f, -1),
            new Part("louver_bot", 8, 5.5f, 3.5f, -1));
    private static final List<Emitter> EMITTERS = List.of(new Emitter("emitter_mouth", 8, 6.5f, 1, 0, 0, -1));

    // --- tuning (mirrored in blockbench/tools/render_anim.py) ---
    static final float MAX_DEG_PER_SECOND = 420f;
    static final float LOUVER_OPEN = 50f, LOUVER_HALF = 12f;
    static final float PULSE_HZ = 1.25f; // rhythmic dive alarm pulse cycle (0.8 s)
    static final float OPEN_OMEGA = 36f, OPEN_ZETA = 0.55f;
    static final float CLOSE_OMEGA = 24f, CLOSE_ZETA = 0.35f, CLOSE_BOUNCE = 0.28f;

    private final SpringDamper[] louvers = {
            new SpringDamper(CLOSE_OMEGA, CLOSE_ZETA).floor(0f, CLOSE_BOUNCE),
            new SpringDamper(CLOSE_OMEGA, CLOSE_ZETA).floor(0f, CLOSE_BOUNCE),
            new SpringDamper(CLOSE_OMEGA, CLOSE_ZETA).floor(0f, CLOSE_BOUNCE)
    };
    private float angle;
    private float prevAngle;
    private float speed;
    private boolean lit;

    public SubmarineKlaxonAnimator() {
        super(PARTS);
    }

    @Override
    public List<Emitter> emitters() {
        return EMITTERS;
    }

    @Override
    public boolean hasEmissiveParts() {
        return true;
    }

    @Override
    public boolean isPartEmissive(int partIndex) {
        return partIndex == LAMP && lit;
    }

    @Override
    public void seed(float seed) {
        super.seed(seed);
        angle = prevAngle = (seed * 57.3f) % 360f;
    }

    @Override
    protected void onPhase(HornPhase from, HornPhase to, EnvelopeProgress e) {
        if (!e.sounding()) {
            for (SpringDamper l : louvers) l.tune(CLOSE_OMEGA, CLOSE_ZETA).target(-8f);
        }
    }

    @Override
    protected void onTick(EnvelopeProgress e) {
        speed = e.envelope;
        lit = e.sounding() || speed > 0.08f;
        prevAngle = angle;
        angle += MAX_DEG_PER_SECOND * SpringDamper.TICK_SECONDS * speed;
        if (angle >= 360f) {
            angle -= 360f;
            prevAngle -= 360f;
        }

        if (e.sounding()) {
            // Rhythmic dive-pulse wave: each louver opens briskly on the pulse peak and dips between pulses
            for (int i = 0; i < 3; i++) {
                double phase = 2 * Math.PI * PULSE_HZ * e.seconds - i * 0.25;
                float pulse = 0.5f * (1f + (float) Math.sin(phase));
                // sharpen the open-close rhythm so it reads like distinct dive blasts
                float shaped = pulse > 0.35f ? 1f : 0f;
                float target = LOUVER_HALF + (LOUVER_OPEN - LOUVER_HALF) * shaped;
                louvers[i].tune(OPEN_OMEGA, OPEN_ZETA).target(target);
            }
        }
        for (SpringDamper l : louvers) l.tick();
    }

    @Override
    protected void animate(EnvelopeProgress frame, float partialTick) {
        motion[LAMP].rotY = prevAngle + (angle - prevAngle) * partialTick;
        for (int i = 0; i < 3; i++) {
            motion[LOUVER_TOP + i].rotX = Math.max(0f, louvers[i].value(partialTick));
        }
    }

    @Override
    public boolean isAtRest() {
        if (lit || speed > 0.0001f || angle != prevAngle) return false;
        for (SpringDamper l : louvers) {
            if (!l.isSettled()) return false;
        }
        return true;
    }
}
