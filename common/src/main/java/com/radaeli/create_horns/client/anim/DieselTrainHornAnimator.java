package com.radaeli.create_horns.client.anim;

import java.util.List;

import com.radaeli.create_horns.api.HornPhase;

/**
 * {@code diesel_train_horn}: the Nathan K5LA manifold recoils solidly +1.5 px along +Z on attack (carrying all
 * 5 chimes), while each chime vibrates at its own phase and frequency proportional to its length (chime 1
 * slowest/deepest through chime 5 fastest/highest).
 */
public final class DieselTrainHornAnimator extends HornAnimator {
    public static final int MANIFOLD = 0, CHIME_1 = 1, CHIME_2 = 2, CHIME_3 = 3, CHIME_4 = 4, CHIME_5 = 5;
    private static final List<Part> PARTS = List.of(
            new Part("manifold", 8, 7.5f, 10, -1),
            new Part("chime_1", 3, 8, 8, MANIFOLD),
            new Part("chime_2", 8, 8, 8, MANIFOLD),
            new Part("chime_3", 13, 8, 8, MANIFOLD),
            new Part("chime_4", 5, 12, 10, MANIFOLD),
            new Part("chime_5", 11, 12, 10, MANIFOLD));
    private static final List<Emitter> EMITTERS = List.of(
            new Emitter("emitter_1", 3, 8, 0, 0, 0, -1),
            new Emitter("emitter_2", 8, 8, 1, 0, 0, -1),
            new Emitter("emitter_3", 13, 8, 3, 0, 0, -1),
            new Emitter("emitter_4", 5, 12, 14, 0, 0, 1),
            new Emitter("emitter_5", 11, 12, 13, 0, 0, 1));

    // --- tuning (mirrored in blockbench/tools/render_anim.py) ---
    static final float RECOIL_PX = 1.5f, THRUST_PX = 0.35f;
    static final float RECOIL_OMEGA = 30f, RECOIL_ZETA = 0.42f;
    static final float RETURN_OMEGA = 16f, RETURN_ZETA = 0.65f;
    static final float CHIME_DEG = 0.85f, CHIME_PX = 0.12f;
    // frequency (Hz) and amplitude multiplier from longest (chime 1) to shortest (chime 5)
    private static final float[] FREQ_X = {6.4f, 8.2f, 10.3f, 12.9f, 15.8f};
    private static final float[] FREQ_Y = {7.3f, 9.4f, 11.7f, 14.1f, 17.2f};
    private static final float[] AMP = {1.15f, 1.0f, 0.9f, 0.8f, 0.7f};

    private final SpringDamper recoil = new SpringDamper(RETURN_OMEGA, RETURN_ZETA);
    private final HarmonicJitter[] jx = new HarmonicJitter[5];
    private final HarmonicJitter[] jy = new HarmonicJitter[5];
    private boolean sounding;
    private float envelope;

    public DieselTrainHornAnimator() {
        super(PARTS);
        for (int i = 0; i < 5; i++) {
            jx[i] = new HarmonicJitter(0.7f, FREQ_X[i], i * 1.1f, 0.3f, FREQ_X[i] * 1.63f, i * 0.7f);
            jy[i] = new HarmonicJitter(0.7f, FREQ_Y[i], i * 1.7f + 0.5f, 0.3f, FREQ_Y[i] * 1.49f, i * 1.3f);
        }
    }

    @Override
    public List<Emitter> emitters() {
        return EMITTERS;
    }

    @Override
    public void seed(float seed) {
        super.seed(seed);
        for (int i = 0; i < 5; i++) {
            jx[i].seed(seed * (1f + i * 0.23f));
            jy[i].seed(seed * (1.15f + i * 0.31f));
        }
    }

    @Override
    protected void onPhase(HornPhase from, HornPhase to, EnvelopeProgress e) {
        boolean now = e.sounding();
        if (now && (!sounding || to != HornPhase.SUSTAIN)) {
            recoil.tune(RECOIL_OMEGA, RECOIL_ZETA).target(THRUST_PX);
            if (to != HornPhase.SUSTAIN) recoil.kickToPeak(RECOIL_PX - THRUST_PX);
        } else if (!now && sounding) {
            recoil.tune(RETURN_OMEGA, RETURN_ZETA).target(0f);
        }
        sounding = now;
    }

    @Override
    protected void onTick(EnvelopeProgress e) {
        envelope = e.envelope;
        recoil.tick();
    }

    @Override
    protected void animate(EnvelopeProgress frame, float partialTick) {
        motion[MANIFOLD].moveZ = recoil.value(partialTick);
        float a = frame.envelope;
        if (a <= 0.001f) return;
        float t = frame.seconds;
        for (int i = 0; i < 5; i++) {
            Motion m = motion[CHIME_1 + i];
            float k = a * AMP[i];
            float sx = jx[i].sample(t);
            float sy = jy[i].sample(t);
            m.rotX = CHIME_DEG * k * sx;
            m.rotY = CHIME_DEG * k * sy;
            m.moveX = CHIME_PX * k * sy;
            m.moveY = CHIME_PX * k * sx;
        }
    }

    @Override
    public boolean isAtRest() {
        return !sounding && envelope <= 0.0001f && recoil.isSettled();
    }
}
