package com.radaeli.create_horns.client.anim;

import java.util.List;

import com.radaeli.create_horns.api.HornPhase;

/**
 * {@code ocean_liner_whistle} and {@code british_whistle}: the bells are bolted down, so only the valve lever moves.
 * It is pulled while steam flows, trembles slightly under pressure and springs back on release.
 */
public final class UprightWhistleAnimator extends HornAnimator {
    public static final int LEVER = 0;

    // --- tuning ---
    static final float LINER_PULL = -20f, BRITISH_PULL = 24f;
    static final float PULL_OMEGA = 30f, PULL_ZETA = 0.65f;
    static final float SNAP_OMEGA = 38f, SNAP_ZETA = 0.6f, STOP_BOUNCE = 0.2f;
    static final float SHUDDER_DEG = 0.8f;

    private final List<Emitter> emitters;
    private final float pull;
    private final SpringDamper lever = new SpringDamper(PULL_OMEGA, PULL_ZETA);
    private final HarmonicJitter shudder = new HarmonicJitter(0.6f, 12.5f, 0f, 0.4f, 18.1f, 1.3f);
    private boolean open;
    private float envelope;

    private UprightWhistleAnimator(Part leverPart, float pull, List<Emitter> emitters) {
        super(List.of(leverPart));
        this.pull = pull;
        this.emitters = emitters;
        // The closed valve is a hard stop.
        if (pull < 0) lever.ceiling(0f, STOP_BOUNCE);
        else lever.floor(0f, STOP_BOUNCE);
    }

    public static UprightWhistleAnimator oceanLiner() {
        return new UprightWhistleAnimator(new Part("lever", 8, 5.5f, 13, -1), LINER_PULL, List.of(
                new Emitter("emitter_low_front", 8, 5, 10, 0, -0.9f, -0.44f),
                new Emitter("emitter_low_back", 8, 11, 10, 0, 0.9f, -0.44f),
                new Emitter("emitter_mid", 0, 8, 10, -0.9f, 0, -0.44f),
                new Emitter("emitter_high", 16, 8, 10, 0.9f, 0, -0.44f)));
    }

    public static UprightWhistleAnimator british() {
        return new UprightWhistleAnimator(new Part("lever", 9.5f, 8, 14, -1), BRITISH_PULL, List.of(
                new Emitter("emitter_low_front", 5, 5, 10, 0, -0.9f, -0.44f),
                new Emitter("emitter_low_back", 5, 11, 10, 0, 0.9f, -0.44f),
                new Emitter("emitter_high_front", 13, 6, 11, 0, -0.9f, -0.44f),
                new Emitter("emitter_high_back", 13, 10, 11, 0, 0.9f, -0.44f)));
    }

    @Override
    public List<Emitter> emitters() {
        return emitters;
    }

    @Override
    public void seed(float seed) {
        super.seed(seed);
        shudder.seed(seed);
    }

    @Override
    protected void onPhase(HornPhase from, HornPhase to, EnvelopeProgress e) {
        boolean now = e.sounding();
        if (now && !open) lever.tune(PULL_OMEGA, PULL_ZETA).target(pull);
        else if (!now && open) lever.tune(SNAP_OMEGA, SNAP_ZETA).target(0f);
        open = now;
    }

    @Override
    protected void onTick(EnvelopeProgress e) {
        envelope = e.envelope;
        lever.tick();
    }

    @Override
    protected void animate(EnvelopeProgress frame, float partialTick) {
        float angle = lever.value(partialTick);
        // The tremor fades with the opening, so it never pushes the lever past the closed stop.
        float opening = clamp01(angle / pull);
        motion[LEVER].rotX = angle + SHUDDER_DEG * frame.envelope * opening * shudder.sample(frame.seconds);
    }

    @Override
    public boolean isAtRest() {
        return !open && envelope <= 0.0001f && lever.isSettled();
    }
}
