package com.radaeli.create_horns.client.anim;

import java.util.List;

import com.radaeli.create_horns.api.HornPhase;

/**
 * {@code brass_bugle}: the side rotary valve opens +35 deg, an expansion wave (+3%) travels along the coiled loop
 * and arrives at the wide bell mouth (~2 ticks later), pulsing continuously through sustain before a brisk close.
 */
public final class BrassBugleAnimator extends HornAnimator {
    public static final int LOOP = 0, BELL = 1, VALVE = 2;
    private static final List<Part> PARTS = List.of(
            new Part("loop", 8, 8, 12, -1),
            new Part("bell", 8, 10, 6, LOOP),
            new Part("valve", 10.5f, 10, 12, -1));
    private static final List<Emitter> EMITTERS = List.of(new Emitter("emitter_mouth", 8, 10, 1, 0, 0, -1));

    // --- tuning (mirrored in blockbench/tools/render_anim.py) ---
    static final float VALVE_OPEN = 35f;
    static final float VALVE_OPEN_W = 42f, VALVE_OPEN_Z = 0.58f;
    static final float VALVE_CLOSE_W = 55f, VALVE_CLOSE_Z = 0.85f;
    static final float WAVE_W = 30f, WAVE_Z = 0.35f;
    static final float LOOP_WAVE = 0.03f, BELL_WAVE = 0.045f;
    static final int BELL_DELAY = 2;
    static final float PULSE_HZ = 7.5f, LOOP_PULSE = 0.02f, BELL_PULSE = 0.03f, WOB_DEG = 0.8f;

    private final SpringDamper valve = new SpringDamper(VALVE_CLOSE_W, VALVE_CLOSE_Z);
    private final SpringDamper loopWave = new SpringDamper(WAVE_W, WAVE_Z);
    private final SpringDamper bellWave = new SpringDamper(WAVE_W, WAVE_Z);
    private final HarmonicJitter wobbleX = new HarmonicJitter(1f, 6.2f, 0f);
    private final HarmonicJitter wobbleY = new HarmonicJitter(1f, 8.1f, 1.5f);
    private boolean open;
    private int bellPending = -1;
    private float envelope;

    public BrassBugleAnimator() {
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
        if (now && !open) {
            valve.tune(VALVE_OPEN_W, VALVE_OPEN_Z).target(VALVE_OPEN);
            if (to != HornPhase.SUSTAIN) {
                loopWave.kickToPeak(LOOP_WAVE);
                bellPending = BELL_DELAY;
            }
        } else if (!now && open) {
            valve.tune(VALVE_CLOSE_W, VALVE_CLOSE_Z).target(0f);
            bellPending = -1;
        }
        open = now;
    }

    @Override
    protected void onTick(EnvelopeProgress e) {
        if (bellPending >= 0 && bellPending-- == 0) bellWave.kickToPeak(BELL_WAVE);
        envelope = e.envelope;
        valve.tick();
        loopWave.tick();
        bellWave.tick();
    }

    @Override
    protected void animate(EnvelopeProgress frame, float partialTick) {
        float t = frame.seconds;
        float a = frame.envelope;
        motion[VALVE].rotX = valve.value(partialTick) + 1.2f * a * (float) Math.sin(2 * Math.PI * 14 * t + seed);

        float lw = loopWave.value(partialTick);
        float lp = LOOP_PULSE * 0.5f * a * (1f + (float) Math.sin(2 * Math.PI * PULSE_HZ * t + seed));
        float ls = 1f + lw + lp;
        motion[LOOP].scaleX = ls;
        motion[LOOP].scaleY = ls;
        motion[LOOP].scaleZ = 1f + (lw + lp) * 0.6f;

        float bw = bellWave.value(partialTick);
        float bp = BELL_PULSE * 0.5f * a * (1f + (float) Math.sin(2 * Math.PI * PULSE_HZ * t - 0.9 + seed));
        float bs = 1f + bw + bp;
        motion[BELL].scaleX = bs;
        motion[BELL].scaleY = bs;
        motion[BELL].scaleZ = 1f + (bw + bp) * 0.8f;
        if (a > 0.001f) {
            motion[BELL].rotX = WOB_DEG * a * wobbleX.sample(t);
            motion[BELL].rotY = WOB_DEG * a * wobbleY.sample(t);
        }
    }

    @Override
    public boolean isAtRest() {
        return !open && bellPending < 0 && envelope <= 0.0001f
                && valve.isSettled() && loopWave.isSettled() && bellWave.isSettled();
    }
}
