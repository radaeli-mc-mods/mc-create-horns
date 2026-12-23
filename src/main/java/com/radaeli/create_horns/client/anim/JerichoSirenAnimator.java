package com.radaeli.create_horns.client.anim;

import java.util.List;

import com.radaeli.create_horns.api.HornPhase;

/**
 * {@code jericho_siren}: propeller, shaft and impeller turn as one piece, up to 900 deg/s with the envelope. On
 * release the propeller coasts to the next half turn. Its two blades are identical, so every half turn matches
 * the rest pose that the selection outline follows.
 */
public final class JerichoSirenAnimator extends HornAnimator {
    public static final int PROPELLER = 0;
    private static final List<Part> PARTS = List.of(new Part("propeller", 8, 8, 2, -1));
    private static final List<Emitter> EMITTERS = List.of(
            new Emitter("emitter_west", 4, 8, 9.5f, -1, 0, 0),
            new Emitter("emitter_east", 12, 8, 9.5f, 1, 0, 0));

    // --- tuning ---
    static final float MAX_DEG_PER_TICK = 900f * SpringDamper.TICK_SECONDS;
    /** Share of the speed difference closed per tick, the inertia of the propeller. */
    static final float RESPONSE = 0.3f;
    static final float COAST_ENVELOPE = 0.3f;
    /** Share of the remaining angle covered per tick while coasting. */
    static final float BRAKE = 0.2f;
    static final float MIN_COAST_SPEED = 3f, STOP_ANGLE = 0.2f;

    private float angle;
    private float prevAngle;
    private float speed; // degrees per tick
    private float stopAngle;
    private boolean coasting;

    public JerichoSirenAnimator() {
        super(PARTS);
    }

    @Override
    public List<Emitter> emitters() {
        return EMITTERS;
    }

    @Override
    protected void onPhase(HornPhase from, HornPhase to, EnvelopeProgress e) {}

    @Override
    protected void onTick(EnvelopeProgress e) {
        prevAngle = angle;
        if (e.sounding() || e.envelope > COAST_ENVELOPE) {
            coasting = false;
            speed += (MAX_DEG_PER_TICK * e.envelope - speed) * RESPONSE;
            angle += speed;
        } else if (angle != 0 || speed > 0) {
            if (!coasting) {
                coasting = true;
                speed = Math.max(speed, MIN_COAST_SPEED);
                // Far enough ahead that braking never has to be harsher than BRAKE.
                stopAngle = 180f * (float) Math.ceil((angle + speed / BRAKE) / 180f);
            }
            float remaining = stopAngle - angle;
            speed = Math.min(speed, remaining * BRAKE);
            angle += speed;
            if (stopAngle - angle < STOP_ANGLE) {
                // Same pose as zero. Shift the previous angle too, so the last frame does not jump.
                prevAngle -= stopAngle;
                angle = 0;
                speed = 0;
                coasting = false;
            }
        }
        if (angle >= 360f) {
            angle -= 360f;
            prevAngle -= 360f;
            stopAngle -= 360f;
        }
    }

    @Override
    protected void animate(EnvelopeProgress frame, float partialTick) {
        motion[PROPELLER].rotZ = -(prevAngle + (angle - prevAngle) * partialTick);
    }

    @Override
    public boolean isAtRest() {
        return angle == 0 && prevAngle == 0 && speed == 0;
    }
}
