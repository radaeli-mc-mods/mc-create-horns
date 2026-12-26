package com.radaeli.create_horns.client.anim;

import java.util.List;

import com.radaeli.create_horns.api.HornPhase;
import com.radaeli.create_horns.api.WindCurve;

/** The propeller of a wind-driven siren: turns freely with the airspeed, whether or not the siren sounds. */
public final class WindSirenAnimator extends HornAnimator {
    public static final int PROPELLER = 0;
    private static final List<Part> PARTS = List.of(new Part("propeller", 8, 8, 2, -1));

    // --- tuning ---
    /** Share of the speed difference closed per tick: the wind takes hold sooner than the propeller runs out. */
    private static final float SPIN_UP = 0.15f, COAST = 0.05f;
    /** Below this, in degrees per tick, it stops. */
    private static final float STOP = 0.5f;

    private float angle;
    private float prevAngle;
    private float speed; // degrees per tick

    public WindSirenAnimator() {
        super(PARTS);
    }

    @Override
    public List<Emitter> emitters() {
        return JerichoSirenAnimator.EMITTERS;
    }

    @Override
    protected void onPhase(HornPhase from, HornPhase to, EnvelopeProgress e) {}

    @Override
    protected void onTick(EnvelopeProgress e) {
        float wanted = JerichoSirenAnimator.MAX_DEG_PER_TICK * clamp01(e.wind / (float) WindCurve.FULL);
        speed += (wanted - speed) * (wanted > speed ? SPIN_UP : COAST);
        if (speed < STOP && wanted < STOP) speed = 0;
        prevAngle = angle;
        angle += speed;
        if (angle >= 360f) {
            angle -= 360f;
            prevAngle -= 360f;
        }
    }

    @Override
    protected void animate(EnvelopeProgress frame, float partialTick) {
        motion[PROPELLER].rotZ = -(prevAngle + (angle - prevAngle) * partialTick);
    }

    @Override
    public boolean isAtRest() {
        return speed == 0 && angle == prevAngle;
    }
}
