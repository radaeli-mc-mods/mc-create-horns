package com.radaeli.create_horns.client.anim;

import java.util.List;

import com.radaeli.create_horns.api.HornPhase;

/**
 * {@code truck_airhorn}: the weather caps blow open to 75 deg with an underdamped spring (peak ~88 deg), the
 * right cap 2 ticks after the left; they flutter +-4 deg in the air flow during the loop; on release they fall
 * shut under a "gravity" spring and bounce on the rim (velocity x 0.35 per hit). The trumpets kick back on the
 * attack and jitter while sounding (left = low/slow, right = high/fast).
 */
public final class TruckAirhornAnimator extends HornAnimator {
    public static final int HORN_LEFT = 0, CAP_LEFT = 1, HORN_RIGHT = 2, CAP_RIGHT = 3;
    private static final List<Part> PARTS = List.of(
            new Part("horn_left", 4, 10, 12, -1),
            new Part("cap_left", 4, 13.5f, 0.5f, HORN_LEFT),
            new Part("horn_right", 12, 10, 12, -1),
            new Part("cap_right", 12, 13.5f, 3.5f, HORN_RIGHT));
    private static final List<Emitter> EMITTERS = List.of(
            new Emitter("emitter_left", 4, 10, 1, 0, 0, -1),
            new Emitter("emitter_right", 12, 10, 4, 0, 0, -1));

    // --- tuning (mirrored in blockbench/tools/render_anim.py) ---
    static final float CAP_OPEN = 75f;
    static final float OPEN_OMEGA = 30f, OPEN_ZETA = 0.49f;
    /** Closing: pulled toward a target below the rim (acts like gravity), bouncing on the rim at 0. */
    static final float CLOSE_TARGET = -30f, CLOSE_OMEGA = 10f, CLOSE_ZETA = 0.15f, BOUNCE = 0.35f;
    static final int RIGHT_DELAY_TICKS = 2;
    static final float FLUTTER_DEG = 4f;
    static final float RECOIL_OMEGA = 28f, RECOIL_ZETA = 0.35f, RECOIL_PX = 0.35f;
    static final float JITTER_PX = 0.15f, JITTER_DEG = 0.6f;

    private final SpringDamper capLeft = new SpringDamper(OPEN_OMEGA, OPEN_ZETA).floor(0, BOUNCE);
    private final SpringDamper capRight = new SpringDamper(OPEN_OMEGA, OPEN_ZETA).floor(0, BOUNCE);
    private final SpringDamper recoilLeft = new SpringDamper(RECOIL_OMEGA, RECOIL_ZETA);
    private final SpringDamper recoilRight = new SpringDamper(RECOIL_OMEGA, RECOIL_ZETA);
    private final HarmonicJitter flutterLeft = new HarmonicJitter(0.65f, 11f, 0f, 0.35f, 17.5f, 0.7f);
    private final HarmonicJitter flutterRight = new HarmonicJitter(0.6f, 12.3f, 1.9f, 0.4f, 19.1f, 0.3f);
    // left trumpet: lower, slower; right: higher, faster
    private final HarmonicJitter[] jitterLeft = {
            new HarmonicJitter(1f, 7f, 0f), new HarmonicJitter(1f, 9.1f, 0.5f),
            new HarmonicJitter(1f, 6.2f, 1f), new HarmonicJitter(1f, 8.4f, 2.1f)};
    private final HarmonicJitter[] jitterRight = {
            new HarmonicJitter(1f, 11f, 0.3f), new HarmonicJitter(1f, 13.5f, 1.4f),
            new HarmonicJitter(1f, 10.2f, 2.6f), new HarmonicJitter(1f, 12.7f, 0.9f)};
    private boolean open;
    private int rightPending = -1;
    private float envelope;

    public TruckAirhornAnimator() {
        super(PARTS);
    }

    @Override
    public List<Emitter> emitters() {
        return EMITTERS;
    }

    @Override
    public void seed(float seed) {
        super.seed(seed);
        flutterLeft.seed(seed);
        flutterRight.seed(seed * 1.3f);
        for (int i = 0; i < 4; i++) {
            jitterLeft[i].seed(seed * (1 + i * 0.37f));
            jitterRight[i].seed(seed * (1.2f + i * 0.41f));
        }
    }

    @Override
    protected void onPhase(HornPhase from, HornPhase to, EnvelopeProgress e) {
        boolean nowOpen = e.sounding();
        if (nowOpen && !open) {
            setCap(capLeft, true);
            if (to != HornPhase.SUSTAIN) { // a fresh attack kicks the trumpets back
                recoilLeft.kickToPeak(RECOIL_PX);
                recoilRight.kickToPeak(RECOIL_PX * 0.85f);
            }
        } else if (!nowOpen && open) {
            setCap(capLeft, false);
        }
        if (nowOpen != open) rightPending = RIGHT_DELAY_TICKS;
        open = nowOpen;
    }

    private static void setCap(SpringDamper cap, boolean open) {
        if (open) cap.tune(OPEN_OMEGA, OPEN_ZETA).target(CAP_OPEN);
        else cap.tune(CLOSE_OMEGA, CLOSE_ZETA).target(CLOSE_TARGET);
    }

    @Override
    protected void onTick(EnvelopeProgress e) {
        if (rightPending >= 0 && rightPending-- == 0) setCap(capRight, open);
        envelope = e.envelope;
        capLeft.tick();
        capRight.tick();
        recoilLeft.tick();
        recoilRight.tick();
    }

    @Override
    protected void animate(EnvelopeProgress frame, float partialTick) {
        float t = frame.seconds;
        float a = frame.envelope;
        float cl = capLeft.value(partialTick);
        float cr = capRight.value(partialTick);
        motion[CAP_LEFT].rotX = cl + FLUTTER_DEG * a * clamp01(cl / CAP_OPEN) * flutterLeft.sample(t);
        motion[CAP_RIGHT].rotX = cr + FLUTTER_DEG * a * clamp01(cr / CAP_OPEN) * flutterRight.sample(t);
        jitter(motion[HORN_LEFT], jitterLeft, a, t);
        jitter(motion[HORN_RIGHT], jitterRight, a, t);
        motion[HORN_LEFT].moveZ += recoilLeft.value(partialTick);
        motion[HORN_RIGHT].moveZ += recoilRight.value(partialTick);
    }

    private static void jitter(Motion m, HarmonicJitter[] j, float a, float t) {
        if (a <= 0.001f) return;
        m.moveX = JITTER_PX * a * j[0].sample(t);
        m.moveY = JITTER_PX * a * j[1].sample(t);
        m.rotX = JITTER_DEG * a * j[2].sample(t);
        m.rotY = JITTER_DEG * a * j[3].sample(t);
    }

    @Override
    public boolean isAtRest() {
        return !open && rightPending < 0 && envelope <= 0.0001f && capLeft.isSettled() && capRight.isSettled()
                && recoilLeft.isSettled() && recoilRight.isSettled();
    }
}
