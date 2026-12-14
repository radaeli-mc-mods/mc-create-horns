package com.radaeli.create_horns.client.anim;

import java.util.List;

import com.radaeli.create_horns.api.HornPhase;

/**
 * {@code bulb_horn}: aggressive squash & stretch on the rubber bulb (-35% Y, +20% X/Z) with an elastic damped
 * spring return; the brass/copper mouth dilates (+10% X/Y) slightly behind the squeeze peak.
 */
public final class BulbHornAnimator extends HornAnimator {
    public static final int HORN = 0, BULB = 1;
    private static final List<Part> PARTS = List.of(
            new Part("horn", 8, 9, 8, -1),
            new Part("bulb", 8, 9, 12.5f, -1));
    private static final List<Emitter> EMITTERS = List.of(new Emitter("emitter_mouth", 8, 9, 2, 0, 0, -1));

    // --- tuning (mirrored in blockbench/tools/render_anim.py) ---
    static final float SQUEEZE_OMEGA = 55f, SQUEEZE_ZETA = 0.85f;
    static final float RETURN_OMEGA = 22f, RETURN_ZETA = 0.38f;
    static final int HOLD_TICKS = 3;
    static final float BULB_Y = -0.35f, BULB_XZ = 0.20f;
    static final float MOUTH_OMEGA = 28f, MOUTH_ZETA = 0.35f, MOUTH_PEAK = 0.10f;
    static final int MOUTH_DELAY = 1;

    private final SpringDamper squeeze = new SpringDamper(RETURN_OMEGA, RETURN_ZETA);
    private final SpringDamper mouth = new SpringDamper(MOUTH_OMEGA, MOUTH_ZETA);
    private int honkTicks = -1;
    private boolean squeezing;

    public BulbHornAnimator() {
        super(PARTS);
    }

    @Override
    public List<Emitter> emitters() {
        return EMITTERS;
    }

    @Override
    protected void onPhase(HornPhase from, HornPhase to, EnvelopeProgress e) {
        if (to == HornPhase.ONESHOT || to == HornPhase.ATTACK) {
            honkTicks = 0;
            squeezing = true;
            squeeze.tune(SQUEEZE_OMEGA, SQUEEZE_ZETA).target(1f);
        }
    }

    @Override
    protected void onTick(EnvelopeProgress e) {
        if (honkTicks >= 0) {
            if (honkTicks == MOUTH_DELAY) mouth.kickToPeak(MOUTH_PEAK);
            if (squeezing && honkTicks >= HOLD_TICKS) {
                squeezing = false;
                squeeze.tune(RETURN_OMEGA, RETURN_ZETA).target(0f);
            }
            if (honkTicks < 10_000) honkTicks++;
        }
        squeeze.tick();
        mouth.tick();
    }

    @Override
    protected void animate(EnvelopeProgress frame, float partialTick) {
        float s = squeeze.value(partialTick);
        motion[BULB].scaleY = Math.max(0.55f, 1f + BULB_Y * s);
        float xz = Math.max(0.85f, 1f + BULB_XZ * s);
        motion[BULB].scaleX = xz;
        motion[BULB].scaleZ = xz;

        float m = mouth.value(partialTick);
        motion[HORN].scaleX = 1f + m;
        motion[HORN].scaleY = 1f + m;
        motion[HORN].scaleZ = 1f + m * 0.4f;
    }

    @Override
    public boolean isAtRest() {
        return !squeezing && squeeze.isSettled() && mouth.isSettled();
    }
}
