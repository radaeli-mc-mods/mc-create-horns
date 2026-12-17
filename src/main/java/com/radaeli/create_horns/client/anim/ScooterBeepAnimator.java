package com.radaeli.create_horns.client.anim;

import java.util.List;

import com.radaeli.create_horns.api.HornPhase;

/**
 * {@code scooter_beep}: crisp initial forward push (-0.4 px Z) on the disc, continuous ultra-high-frequency
 * vibration (~38 Hz) on the front grille while sounding, and a dry heavily-damped stop on release.
 */
public final class ScooterBeepAnimator extends HornAnimator {
    public static final int DISC = 0, GRILLE = 1;
    private static final List<Part> PARTS = List.of(
            new Part("disc", 8, 9, 11, -1),
            new Part("grille", 8, 9, 8.5f, DISC));
    private static final List<Emitter> EMITTERS = List.of(new Emitter("emitter_grille", 8, 9, 7, 0, 0, -1));

    // --- tuning (mirrored in blockbench/tools/render_anim.py) ---
    static final float PUSH_PX = -0.4f, HOLD_PX = -0.15f;
    static final float PUSH_OMEGA = 60f, PUSH_ZETA = 0.85f;
    static final float STOP_OMEGA = 55f, STOP_ZETA = 1.0f;
    static final float BUZZ_HZ = 38f, BUZZ_Z_PX = 0.12f, BUZZ_SCALE = 0.03f;

    private final SpringDamper push = new SpringDamper(STOP_OMEGA, STOP_ZETA);
    private final HarmonicJitter buzzZ = new HarmonicJitter(0.7f, BUZZ_HZ, 0f, 0.3f, 53f, 1.2f);
    private boolean sounding;
    private float envelope;

    public ScooterBeepAnimator() {
        super(PARTS);
    }

    @Override
    public List<Emitter> emitters() {
        return EMITTERS;
    }

    @Override
    public void seed(float seed) {
        super.seed(seed);
        buzzZ.seed(seed);
    }

    @Override
    protected void onPhase(HornPhase from, HornPhase to, EnvelopeProgress e) {
        boolean now = e.sounding();
        if (now && (!sounding || to != HornPhase.SUSTAIN)) {
            push.tune(PUSH_OMEGA, PUSH_ZETA).target(HOLD_PX);
            if (to != HornPhase.SUSTAIN) push.kickToPeak(PUSH_PX - HOLD_PX);
        } else if (!now && sounding) {
            push.tune(STOP_OMEGA, STOP_ZETA).target(0f);
        }
        sounding = now;
    }

    @Override
    protected void onTick(EnvelopeProgress e) {
        envelope = e.envelope;
        push.tick();
    }

    @Override
    protected void animate(EnvelopeProgress frame, float partialTick) {
        motion[DISC].moveZ = push.value(partialTick);
        float a = frame.envelope;
        if (a > 0.01f) {
            float t = frame.seconds;
            motion[GRILLE].moveZ = BUZZ_Z_PX * a * buzzZ.sample(t);
            float s = 1f + BUZZ_SCALE * 0.5f * a * (1f + (float) Math.sin(2 * Math.PI * BUZZ_HZ * t + seed));
            motion[GRILLE].scaleX = s;
            motion[GRILLE].scaleY = s;
        }
    }

    @Override
    public boolean isAtRest() {
        return !sounding && envelope <= 0.001f && push.isSettled();
    }
}
