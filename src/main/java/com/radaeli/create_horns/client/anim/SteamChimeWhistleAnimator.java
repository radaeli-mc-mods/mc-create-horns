package com.radaeli.create_horns.client.anim;

import java.util.List;

import com.radaeli.create_horns.api.HornPhase;

/**
 * {@code steam_chime_whistle}: the side brass valve arm pulls -32 deg under steam tension while stretching the
 * external chrome return spring, and the 3-chamber whistle cluster lifts slightly (-0.25 px Z) and vibrates
 * with harmonic steam resonance before snapping shut with a final relief puff.
 */
public final class SteamChimeWhistleAnimator extends HornAnimator {
    public static final int CHIMES = 0, VALVE_ARM = 1, VALVE_SPRING = 2;
    private static final List<Part> PARTS = List.of(
            new Part("chimes", 8, 8, 10, -1),
            new Part("valve_arm", 13.5f, 8, 13, -1),
            new Part("valve_spring", 13.5f, 11, 11.5f, -1));
    private static final List<Emitter> EMITTERS = List.of(
            new Emitter("emitter_chime_1", 8, 11, 9, 0, 0.35f, -0.94f),
            new Emitter("emitter_chime_2", 4.5f, 6.5f, 9, -0.35f, -0.2f, -0.91f),
            new Emitter("emitter_chime_3", 11.5f, 6.5f, 9, 0.35f, -0.2f, -0.91f),
            new Emitter("emitter_relief", 13, 8, 13.5f, 1, 0, 0));

    // --- tuning (mirrored in blockbench/tools/render_anim.py) ---
    static final float VALVE_PULLED = -32f;
    static final float PULL_OMEGA = 32f, PULL_ZETA = 0.62f;
    static final float SNAP_OMEGA = 45f, SNAP_ZETA = 0.55f, STOP_BOUNCE = 0.25f;
    static final float SHUDDER_DEG = 1.5f, SPRING_STRETCH = 0.35f;
    static final float LIFT_PX = -0.25f, CHIME_SCALE = 0.03f, CHIME_WOB_DEG = 0.7f;

    private final SpringDamper valve = new SpringDamper(SNAP_OMEGA, SNAP_ZETA).ceiling(0f, STOP_BOUNCE);
    private final SpringDamper lift = new SpringDamper(28f, 0.5f);
    private final HarmonicJitter shudder = new HarmonicJitter(0.6f, 13.5f, 0f, 0.4f, 19.2f, 1.1f);
    private final HarmonicJitter wobX = new HarmonicJitter(1f, 8.7f, 0.3f);
    private final HarmonicJitter wobY = new HarmonicJitter(1f, 10.4f, 2.0f);
    private boolean open;
    private float envelope;

    public SteamChimeWhistleAnimator() {
        super(PARTS);
    }

    @Override
    public List<Emitter> emitters() {
        return EMITTERS;
    }

    @Override
    public void seed(float seed) {
        super.seed(seed);
        shudder.seed(seed);
        wobX.seed(seed * 1.2f);
        wobY.seed(seed * 1.6f);
    }

    @Override
    protected void onPhase(HornPhase from, HornPhase to, EnvelopeProgress e) {
        boolean now = e.sounding();
        if (now && !open) {
            valve.tune(PULL_OMEGA, PULL_ZETA).target(VALVE_PULLED);
            lift.target(LIFT_PX);
        } else if (!now && open) {
            valve.tune(SNAP_OMEGA, SNAP_ZETA).target(0f);
            lift.target(0f);
        }
        open = now;
    }

    @Override
    protected void onTick(EnvelopeProgress e) {
        envelope = e.envelope;
        valve.tick();
        lift.tick();
    }

    @Override
    protected void animate(EnvelopeProgress frame, float partialTick) {
        float t = frame.seconds;
        float a = frame.envelope;
        float armAngle = valve.value(partialTick) + SHUDDER_DEG * a * shudder.sample(t);
        motion[VALVE_ARM].rotX = armAngle;
        motion[VALVE_SPRING].scaleY = Math.max(0.85f, 1f + SPRING_STRETCH * (-armAngle / Math.abs(VALVE_PULLED)));

        Motion ch = motion[CHIMES];
        ch.moveZ = lift.value(partialTick);
        if (a > 0.001f) {
            float s = 1f + CHIME_SCALE * 0.5f * a * (1f + (float) Math.sin(2 * Math.PI * 11 * t + seed));
            ch.scaleX = s;
            ch.scaleY = s;
            ch.rotX = CHIME_WOB_DEG * a * wobX.sample(t);
            ch.rotY = CHIME_WOB_DEG * a * wobY.sample(t);
        }
    }

    @Override
    public boolean isAtRest() {
        return !open && envelope <= 0.0001f && valve.isSettled() && lift.isSettled();
    }
}
