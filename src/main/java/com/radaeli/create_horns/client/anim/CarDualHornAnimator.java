package com.radaeli.create_horns.client.anim;

import java.util.List;

import com.radaeli.create_horns.api.HornPhase;

/**
 * {@code car_dual_horn}: the asymmetric snail shells splay outward +-2 deg on the Y-bracket at attack, then
 * vibrate out of phase — the larger low-tone shell slowly and widely, the smaller high-tone shell fast and fine.
 */
public final class CarDualHornAnimator extends HornAnimator {
    public static final int SHELL_LOW = 0, SHELL_HIGH = 1;
    private static final List<Part> PARTS = List.of(
            new Part("shell_low", 7, 6, 13, -1),
            new Part("shell_high", 9, 6, 13, -1));
    private static final List<Emitter> EMITTERS = List.of(
            new Emitter("emitter_low", 3.5f, 7, 4, 0, 0, -1),
            new Emitter("emitter_high", 12, 7.5f, 5, 0, 0, -1));

    // --- tuning (mirrored in blockbench/tools/render_anim.py) ---
    static final float SPLAY_DEG = 2.0f;
    static final float OPEN_OMEGA = 36f, OPEN_ZETA = 0.5f;
    static final float CLOSE_OMEGA = 22f, CLOSE_ZETA = 0.65f;
    static final float LOW_WOB_DEG = 1.2f, HIGH_WOB_DEG = 0.7f;
    static final float LOW_SCALE = 0.03f, HIGH_SCALE = 0.02f;

    private final SpringDamper splay = new SpringDamper(CLOSE_OMEGA, CLOSE_ZETA);
    private final HarmonicJitter lowX = new HarmonicJitter(0.7f, 6.4f, 0f, 0.3f, 8.1f, 0.9f);
    private final HarmonicJitter lowZ = new HarmonicJitter(1f, 7.2f, 1.7f);
    private final HarmonicJitter highX = new HarmonicJitter(0.65f, 14.3f, 1.1f, 0.35f, 17.2f, 2.4f);
    private final HarmonicJitter highZ = new HarmonicJitter(1f, 15.8f, 0.4f);
    private boolean sounding;
    private float envelope;

    public CarDualHornAnimator() {
        super(PARTS);
    }

    @Override
    public List<Emitter> emitters() {
        return EMITTERS;
    }

    @Override
    public void seed(float seed) {
        super.seed(seed);
        lowX.seed(seed);
        lowZ.seed(seed * 1.3f);
        highX.seed(seed * 1.7f);
        highZ.seed(seed * 2.1f);
    }

    @Override
    protected void onPhase(HornPhase from, HornPhase to, EnvelopeProgress e) {
        boolean now = e.sounding();
        if (now && !sounding) {
            splay.tune(OPEN_OMEGA, OPEN_ZETA).target(SPLAY_DEG);
        } else if (!now && sounding) {
            splay.tune(CLOSE_OMEGA, CLOSE_ZETA).target(0f);
        }
        sounding = now;
    }

    @Override
    protected void onTick(EnvelopeProgress e) {
        envelope = e.envelope;
        splay.tick();
    }

    @Override
    protected void animate(EnvelopeProgress frame, float partialTick) {
        float sp = splay.value(partialTick);
        float a = frame.envelope;
        float t = frame.seconds;

        motion[SHELL_LOW].rotY = sp;
        motion[SHELL_HIGH].rotY = -sp;
        if (a > 0.001f) {
            motion[SHELL_LOW].rotX = LOW_WOB_DEG * a * lowX.sample(t);
            motion[SHELL_LOW].rotZ = LOW_WOB_DEG * 0.6f * a * lowZ.sample(t);
            float sl = 1f + LOW_SCALE * 0.5f * a * (1f + (float) Math.sin(2 * Math.PI * 6.8 * t + seed));
            motion[SHELL_LOW].scaleX = sl;
            motion[SHELL_LOW].scaleY = sl;

            motion[SHELL_HIGH].rotX = HIGH_WOB_DEG * a * highX.sample(t);
            motion[SHELL_HIGH].rotZ = HIGH_WOB_DEG * 0.6f * a * highZ.sample(t);
            float sh = 1f + HIGH_SCALE * 0.5f * a * (1f + (float) Math.sin(2 * Math.PI * 15.2 * t + seed + 1.8));
            motion[SHELL_HIGH].scaleX = sh;
            motion[SHELL_HIGH].scaleY = sh;
        }
    }

    @Override
    public boolean isAtRest() {
        return !sounding && envelope <= 0.0001f && splay.isSettled();
    }
}
