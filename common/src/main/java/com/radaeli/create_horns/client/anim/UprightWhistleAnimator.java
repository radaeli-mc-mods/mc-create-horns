package com.radaeli.create_horns.client.anim;

import java.util.List;
import java.util.stream.Stream;

import com.radaeli.create_horns.api.HornPhase;

/**
 * {@code ocean_liner_whistle} and {@code british_whistle}: the valve lever is pulled while steam flows, trembles
 * slightly under pressure and springs back on release. Steam lifts each bell off its seat and makes it tremble and
 * swell, like the pipes of {@link SteamChimeWhistleAnimator}, until the tail of the sound dies out.
 *
 * <p>Every bell moves on its own around the foot of its rod: the large ones slowly, the small ones fast. They drop
 * back onto the seat with a small bounce.
 */
public final class UprightWhistleAnimator extends HornAnimator {
    public static final int LEVER = 0;

    // --- tuning ---
    static final float LINER_PULL = -20f, BRITISH_PULL = 24f;
    static final float PULL_OMEGA = 30f, PULL_ZETA = 0.65f;
    static final float SNAP_OMEGA = 38f, SNAP_ZETA = 0.6f, STOP_BOUNCE = 0.2f;
    static final float SHUDDER_DEG = 0.8f;
    static final float LIFT_PX = -0.25f, LIFT_ZETA = 0.5f, SEAT_BOUNCE = 0.3f, SWELL = 0.03f;
    /** Share of the full tremor left at the lightest pressure of an expressive blast. */
    static final float LIGHT_BLOW = 0.35f;

    /** One bell, on the part after the lever's: its tremor in degrees and Hz, and how briskly steam lifts it (rad/s). */
    private static final class Bell {
        final Part part;
        final float degrees, hz;
        final SpringDamper lift;
        final HarmonicJitter trembleX, trembleY;
        float seed;

        Bell(String name, float x, float z, float degrees, float hz, float omega) {
            part = new Part(name, x, 8, z, -1);
            this.degrees = degrees;
            this.hz = hz;
            lift = new SpringDamper(omega, LIFT_ZETA).ceiling(0f, SEAT_BOUNCE);
            trembleX = new HarmonicJitter(0.8f, hz, 0.3f, 0.2f, hz * 1.63f, 1.1f);
            trembleY = new HarmonicJitter(0.8f, hz * 1.19f, 2.0f, 0.2f, hz * 1.87f, 0.4f);
        }

        void seed(float value) {
            seed = value;
            trembleX.seed(value * 1.2f);
            trembleY.seed(value * 1.6f);
        }

        void animate(Motion m, float strength, float seconds, float partialTick) {
            m.moveZ = lift.value(partialTick);
            if (strength <= 0.001f) return;
            float swell = 1f + SWELL * 0.5f * strength * (1f + (float) Math.sin(2 * Math.PI * hz * 1.27f * seconds + seed));
            m.scaleX = swell;
            m.scaleY = swell;
            m.rotX = degrees * strength * trembleX.sample(seconds);
            m.rotY = degrees * strength * trembleY.sample(seconds);
        }
    }

    private final List<Bell> bells;
    private final List<Emitter> emitters;
    private final float pull;
    private final SpringDamper lever = new SpringDamper(PULL_OMEGA, PULL_ZETA);
    private final HarmonicJitter shudder = new HarmonicJitter(0.6f, 12.5f, 0f, 0.4f, 18.1f, 1.3f);
    /** Glides between the strengths of an expressive blast, which only change once per tick. */
    private final SpringDamper pressure = new SpringDamper(24f, 1f);
    private boolean open;
    private float envelope;

    private UprightWhistleAnimator(Part leverPart, float pull, List<Bell> bells, List<Emitter> emitters) {
        super(Stream.concat(Stream.of(leverPart), bells.stream().map(bell -> bell.part)).toList());
        this.pull = pull;
        this.bells = bells;
        this.emitters = emitters;
        // The closed valve is a hard stop.
        if (pull < 0) lever.ceiling(0f, STOP_BOUNCE);
        else lever.floor(0f, STOP_BOUNCE);
        pressure.target(1f).snap(1f);
    }

    public static UprightWhistleAnimator oceanLiner() {
        return new UprightWhistleAnimator(new Part("lever", 8, 5.5f, 13, -1), LINER_PULL, List.of(
                new Bell("bell_low", 8, 11, 0.75f, 7.4f, 24f),
                new Bell("bell_mid", 1.5f, 11, 1.0f, 9.1f, 29f),
                new Bell("bell_high", 14.5f, 11, 1.3f, 11.3f, 34f)), List.of(
                new Emitter("emitter_low_front", 8, 5, 10, 0, -0.9f, -0.44f),
                new Emitter("emitter_low_back", 8, 11, 10, 0, 0.9f, -0.44f),
                new Emitter("emitter_mid", 0, 8, 10, -0.9f, 0, -0.44f),
                new Emitter("emitter_high", 16, 8, 10, 0.9f, 0, -0.44f)));
    }

    public static UprightWhistleAnimator british() {
        return new UprightWhistleAnimator(new Part("lever", 9.5f, 8, 14, -1), BRITISH_PULL, List.of(
                new Bell("bell_low", 5, 11, 0.8f, 8.3f, 26f),
                new Bell("bell_high", 13, 12, 1.1f, 11.9f, 33f)), List.of(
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
        for (int i = 0; i < bells.size(); i++) bells.get(i).seed(seed + i * 2.1f);
    }

    @Override
    protected void onPhase(HornPhase from, HornPhase to, EnvelopeProgress e) {
        boolean now = e.sounding();
        if (now && !open) lever.tune(PULL_OMEGA, PULL_ZETA).target(pull);
        else if (!now && open) lever.tune(SNAP_OMEGA, SNAP_ZETA).target(0f);
        if (now != open) for (Bell bell : bells) bell.lift.target(now ? LIFT_PX : 0f);
        open = now;
    }

    @Override
    protected void onTick(EnvelopeProgress e) {
        envelope = e.envelope;
        lever.tick();
        pressure.target(e.pressure).tick();
        for (Bell bell : bells) bell.lift.tick();
    }

    @Override
    protected void animate(EnvelopeProgress frame, float partialTick) {
        float angle = lever.value(partialTick);
        // The tremor fades with the opening, so it never pushes the lever past the closed stop.
        float opening = clamp01(angle / pull);
        motion[LEVER].rotX = angle + SHUDDER_DEG * frame.envelope * opening * shudder.sample(frame.seconds);

        float strength = frame.envelope * (LIGHT_BLOW + (1 - LIGHT_BLOW) * clamp01(pressure.value(partialTick)));
        for (int i = 0; i < bells.size(); i++) {
            bells.get(i).animate(motion[LEVER + 1 + i], strength, frame.seconds, partialTick);
        }
    }

    @Override
    public boolean isAtRest() {
        if (open || envelope > 0.0001f || !lever.isSettled()) return false;
        for (Bell bell : bells) if (!bell.lift.isSettled()) return false;
        return true;
    }
}
