package com.radaeli.create_horns.client.anim;

import java.util.List;

import com.radaeli.create_horns.api.HornPhase;

/**
 * {@code bike_bell}: the thumb lever snaps to -45 deg in ~2 ticks, then springs back with a light overshoot;
 * when the hammer hits (lever bottom) the dome rings: a decaying radial pulse (scale X/Y 1..1.04) plus a small
 * wobble. Each ring (block or handheld) re-triggers both motions.
 */
public final class BikeBellAnimator extends HornAnimator {
    public static final int DOME = 0, LEVER = 1;
    private static final List<Part> PARTS = List.of(
            new Part("dome", 8, 8, 13, -1),
            new Part("lever", 8, 8, 13.5f, -1));
    private static final List<Emitter> EMITTERS = List.of(new Emitter("emitter_dome", 8, 8, 8, 0, 0, -1));

    // --- tuning (mirrored in blockbench/tools/render_anim.py) ---
    static final float LEVER_PRESSED = -45f;
    static final float PRESS_OMEGA = 70f, PRESS_ZETA = 0.9f;
    static final float RETURN_OMEGA = 26f, RETURN_ZETA = 0.54f;
    static final int HOLD_TICKS = 2;
    /** The dome is struck when the lever bottoms out. */
    static final int STRIKE_TICK = 2;
    static final float RING_TAU = 0.45f;
    static final float RING_HZ = 15f, RING_SCALE = 0.04f, WOBBLE_DEG = 1.5f;

    private final SpringDamper lever = new SpringDamper(RETURN_OMEGA, RETURN_ZETA);
    private final HarmonicJitter wobbleX = new HarmonicJitter(1f, 13f, 0f);
    private final HarmonicJitter wobbleY = new HarmonicJitter(1f, 17f, 1.1f);
    /** Ticks since the last ring, or -1 before the first. */
    private int ringTicks = -1;
    private boolean pressing;

    public BikeBellAnimator() {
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
        wobbleY.seed(seed * 1.7f);
    }

    @Override
    protected void onPhase(HornPhase from, HornPhase to, EnvelopeProgress e) {
        if (to == HornPhase.ONESHOT || to == HornPhase.ATTACK) {
            ringTicks = 0;
            pressing = true;
            lever.tune(PRESS_OMEGA, PRESS_ZETA).target(LEVER_PRESSED);
        }
    }

    @Override
    protected void onTick(EnvelopeProgress e) {
        if (ringTicks >= 0) {
            if (pressing && ringTicks >= HOLD_TICKS) {
                pressing = false;
                lever.tune(RETURN_OMEGA, RETURN_ZETA).target(0);
            }
            if (ringTicks < 10_000) ringTicks++;
        }
        lever.tick();
    }

    @Override
    protected void animate(EnvelopeProgress frame, float partialTick) {
        motion[LEVER].rotZ = lever.value(partialTick);
        if (ringTicks >= 0) {
            // ringTicks was already advanced past the tick being interpolated
            float since = (ringTicks - 1 + partialTick - STRIKE_TICK) * SpringDamper.TICK_SECONDS;
            float d = decay(since, RING_TAU);
            if (d > 0.002f) {
                float s = 1 + RING_SCALE * 0.5f * d * (1 - (float) Math.cos(2 * Math.PI * RING_HZ * since));
                motion[DOME].scaleX = s;
                motion[DOME].scaleY = s;
                motion[DOME].rotX = WOBBLE_DEG * d * wobbleX.sample(since);
                motion[DOME].rotY = WOBBLE_DEG * d * wobbleY.sample(since);
            }
        }
    }

    @Override
    public boolean isAtRest() {
        return !pressing && lever.isSettled() && (ringTicks < 0 || ringTicks > STRIKE_TICK + 60);
    }
}
