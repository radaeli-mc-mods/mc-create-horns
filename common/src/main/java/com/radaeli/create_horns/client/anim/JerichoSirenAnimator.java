package com.radaeli.create_horns.client.anim;

import java.util.List;

import com.radaeli.create_horns.api.HornMath;
import com.radaeli.create_horns.api.HornPhase;
import com.radaeli.create_horns.api.WindCurve;

/**
 * {@code jericho_siren}: propeller, shaft and impeller turn as one piece, as fast as the siren sounds. The speed is read
 * from the pitch of the playing clip, up to 256 RPM, and in Expressive from the air pressure too. The propeller stops
 * with the sound, on a half turn. Set to {@code HornMode.WIND}, it turns freely with the airspeed instead, sounding or not.
 */
public final class JerichoSirenAnimator extends HornAnimator {
    public static final int PROPELLER = 0;
    private static final List<Part> PARTS = List.of(new Part("propeller", 8, 8, 2, -1));
    private static final List<Emitter> EMITTERS = List.of(
            new Emitter("emitter_west", 4, 8, 9.5f, -1, 0, 0),
            new Emitter("emitter_east", 12, 8, 9.5f, 1, 0, 0));

    /** 256 RPM. */
    static final float MAX_DEG_PER_TICK = 256 * 360 / 60f * SpringDamper.TICK_SECONDS;

    /** Pitch of the start and end clips, as [seconds, cents]: the glides of {@code jericho()} in drafts.mjs. */
    static final Spin SPIN_UP = new Spin(new float[][] {{0, -1200}, {.45f, -860}, {.9f, -510}, {1.35f, -180}, {1.65f, -35}, {1.8f, 0}});
    static final Spin SPIN_DOWN = new Spin(new float[][] {{0, 0}, {.2f, 0}, {.35f, -20}, {.55f, -70}, {1.2f, -300}, {2.2f, -720}, {2.7f, -930}});

    // --- tuning ---
    /** Share of the speed difference closed per tick, so that no change of the sound jolts the propeller. */
    private static final float RESPONSE = 0.5f;
    /** The same when a new blast starts while it still turns faster than the sound. */
    private static final float RESPONSE_DOWN = 0.15f;
    /** Share of the remaining angle covered per tick once there is no sound to follow. */
    private static final float BRAKE = 0.35f;
    private static final float STOP_ANGLE = 0.2f;
    private static final float MIN_STEP = 0.02f, MAX_STEP = 0.08f;
    /** Share of the speed difference closed per tick: the wind takes hold sooner than the propeller runs out. */
    private static final float WIND_UP = 0.15f, COAST = 0.05f;
    /** Below this, in degrees per tick, it has run out. */
    private static final float WIND_STOP = 0.5f;

    private float angle;
    private float prevAngle;
    private float speed; // degrees per tick
    /** Half turn to stop at; not a number until the horn is let go. */
    private float stopAngle = Float.NaN;
    private float clipSeconds;
    /** Seconds of the clip that go by in a tick: low notes and Doppler play it slower. */
    private float step = SpringDamper.TICK_SECONDS;

    public JerichoSirenAnimator() {
        super(PARTS);
    }

    @Override
    public List<Emitter> emitters() {
        return EMITTERS;
    }

    @Override
    protected void onPhase(HornPhase from, HornPhase to, EnvelopeProgress e) {
        clipSeconds = e.clipSeconds;
        stopAngle = Float.NaN;
    }

    @Override
    protected void onTick(EnvelopeProgress e) {
        prevAngle = angle;
        if (e.clipSeconds > clipSeconds) step = HornMath.clamp(e.clipSeconds - clipSeconds, MIN_STEP, MAX_STEP);
        clipSeconds = e.clipSeconds;
        float top = MAX_DEG_PER_TICK * e.pressure;
        if (e.wind >= 0) {
            float wanted = MAX_DEG_PER_TICK * clamp01(e.wind / (float) WindCurve.FULL);
            speed += (wanted - speed) * (wanted > speed ? WIND_UP : COAST);
            if (speed < WIND_STOP && wanted < WIND_STOP) speed = 0;
            stopAngle = Float.NaN;
            angle += speed;
        } else if (e.sounding()) {
            float wanted = e.phase == HornPhase.ATTACK ? top * SPIN_UP.speed(clipSeconds + step / 2) : top;
            speed += (wanted - speed) * (e.phase == HornPhase.ATTACK && wanted < speed ? RESPONSE_DOWN : RESPONSE);
            angle += speed;
        } else if (speed > 0) {
            slowDown(e.phase == HornPhase.RELEASE ? SPIN_DOWN.turnsLeft(clipSeconds) / step : 0, top);
        }
        if (angle >= 360f) {
            angle -= 360f;
            prevAngle -= 360f;
            stopAngle -= 360f;
        }
    }

    /** @param ticksLeft how many ticks at full speed cover what is left of the end clip; 0 without a sound to follow */
    private void slowDown(float ticksLeft, float top) {
        if (Float.isNaN(stopAngle)) {
            stopAngle = 180f * Math.round((angle + Math.max(top * ticksLeft, speed / BRAKE)) / 180f);
            if (stopAngle <= angle) stopAngle += 180f;
        }
        float remaining = stopAngle - angle;
        // Splitting what remains the way the clip does lands on the stop exactly when the sound ends.
        float share = ticksLeft > 0 ? SPIN_DOWN.speed(clipSeconds + step / 2) / ticksLeft : BRAKE;
        speed = Math.min(speed + (remaining * share - speed) * RESPONSE, Math.min(remaining, MAX_DEG_PER_TICK));
        if (remaining - speed < STOP_ANGLE) {
            // Stays at this half turn. Its contour equals the rest pose, but the pixels of the hub do not.
            angle = stopAngle;
            speed = 0;
        } else {
            angle += speed;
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

    /** Speed of the rotor, 0..1, that belongs to the pitch of a clip: 0 where the clip is silent, 1 at the siren's full pitch. */
    static final class Spin {
        private static final float RESOLUTION = 0.005f;

        private final float[][] cents;
        private final double silent;
        /** Integral of {@link #speed} from each point to the end of the clip. */
        private final float[] left;

        Spin(float[][] cents) {
            this.cents = cents;
            float[] first = cents[0], last = cents[cents.length - 1];
            this.silent = ratio(Math.min(first[1], last[1]));
            this.left = new float[Math.round(last[0] / RESOLUTION) + 1];
            for (int i = left.length - 2; i >= 0; i--) {
                left[i] = left[i + 1] + RESOLUTION * (speed(i * RESOLUTION) + speed((i + 1) * RESOLUTION)) / 2;
            }
        }

        private static double ratio(double cents) {
            return Math.pow(2, cents / 1200);
        }

        float speed(float seconds) {
            int i = 1;
            while (i < cents.length - 1 && seconds > cents[i][0]) i++;
            float[] a = cents[i - 1], b = cents[i];
            float t = clamp01((seconds - a[0]) / (b[0] - a[0]));
            return clamp01((float) ((ratio(a[1] + (b[1] - a[1]) * t) - silent) / (1 - silent)));
        }

        /** Seconds at full speed that turn the rotor as far as the rest of the clip does. */
        float turnsLeft(float seconds) {
            float at = Math.max(0, seconds) / RESOLUTION;
            int i = (int) at;
            return i >= left.length - 1 ? 0 : left[i] + (left[i + 1] - left[i]) * (at - i);
        }
    }
}
