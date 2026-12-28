package com.radaeli.create_horns.showcase.symphony;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import com.radaeli.create_horns.showcase.symphony.Act.Prop;
import com.radaeli.create_horns.showcase.symphony.Baton.Arm;
import com.radaeli.create_horns.showcase.symphony.Baton.Stance;

/**
 * What the conductor does before the movement: starts it, hears a horn out of tune, tunes it with the Wrench, and goes back
 * to the podium to start again. All times are ticks of the clip, and any frame may ask for its own.
 */
public final class Prelude {
    /** First of the three short notes of the start that fails. The horn out of tune comes in on the third. */
    public static final int FALSE_NOTE = 17, SOUR = FALSE_NOTE + 6, SOUR_END = SOUR + 19;
    /** The heads of the audience turn to the horn. */
    static final int STARE = 34;
    /** The picture jumps to the horn, with the conductor one step away from it. */
    public static final int CUT = 100;
    /**
     * The Wrench points at the horn all the time, as with the tuning screen open, and the horn plays each choice: the note as
     * it was, one step up, and the one of the score.
     */
    public static final List<Integer> CHOICES = List.of(124, 144, 164);
    static final List<Integer> BLASTS = List.of(9, 10, 20);
    /** The way back to the podium, slow enough for the title of the video. */
    public static final int LEAVE = 206, ARRIVE = 303;
    /** First note of the movement. */
    public static final int LEAD = 358;

    private static final int WRENCH_OUT = 78, WRENCH_AWAY = 204, STICKS_OUT = 322;
    private static final double BEHIND = -30;
    /** Radians of the legs for each block, and on the slow way back, with shorter steps. */
    private static final double STEPS = 2.66, SHORT_STEPS = 4.5, SHORT = 0.6;

    private record Walk(double from, double to) {
        private static final double RAMP = 5;

        double pace(double time) {
            return Mth.clamp(Math.min(time - from, to - time) / RAMP, 0, 1);
        }

        /** Ticks at full speed that would take as far. */
        double gone(double time) {
            double t = Mth.clamp(time, from, to) - from, length = to - from;
            if (t < RAMP) return t * t / (2 * RAMP);
            if (t <= length - RAMP) return t - RAMP / 2;
            double left = length - t;
            return length - RAMP - left * left / (2 * RAMP);
        }

        double all() {
            return to - from - RAMP;
        }
    }

    private static final double SPEED = 0.1;
    /** The first one does not end: the cut leaves the middle of the way out. */
    private static final Walk AWAY = new Walk(80, 160), CLOSER = new Walk(90, 113), BACK = new Walk(LEAVE, ARRIVE);

    private final Baton baton;
    private final Vec3 podium, horn;
    private final double way, heading;

    /** @param horn where to stand to tune, on the floor */
    public Prelude(Baton baton, Vec3 podium, Vec3 horn) {
        this.baton = baton;
        this.podium = podium;
        this.horn = horn;
        Vec3 to = horn.subtract(podium);
        way = to.horizontalDistance();
        heading = Mth.positiveModulo(Math.toDegrees(Math.atan2(-to.x, to.z)), 360);
    }

    public Act at(double time) {
        if (time >= STICKS_OUT + 6) return Act.conducting(podium, baton.at(time - LEAD));
        // A frame between two ticks shows the time before the second one
        boolean near = time >= CUT - 1;
        double walked = walked(time), pace = (time < CUT - 1 ? AWAY : time < LEAVE ? CLOSER : BACK).pace(time);
        double stride = Math.sin(legs(time)) * (time < LEAVE ? 1 : SHORT);
        double out = heading, back = heading - 180;
        double yaw = near ? track(time, 109, out, 117, 180, 197, 180, 209, back, ARRIVE - 5, back, ARRIVE + 8, 180) : track(time, 74, 180, 85, out);
        Stance stance = acted(time, pace * stride);
        if (time < SOUR + 5) stance = blend(baton.at(Math.min(time, SOUR) - FALSE_NOTE), stance, Baton.smooth((time - SOUR) / 5));
        if (time > STICKS_OUT) stance = blend(stance, baton.at(time - LEAD), Baton.smooth((time - STICKS_OUT) / 6));
        return new Act(feet(walked), yaw, pace, stride, prop(time), stance);
    }

    /** Blocks from the podium, along the way to the horn. */
    private double walked(double time) {
        if (time < CUT - 1) return SPEED * AWAY.gone(time);
        if (time < LEAVE) return way - SPEED * (CLOSER.all() - CLOSER.gone(time));
        return way * (1 - BACK.gone(time) / BACK.all());
    }

    private double legs(double time) {
        return walked(time) * (time < LEAVE ? STEPS : SHORT_STEPS);
    }

    private Vec3 feet(double walked) {
        double part = walked / way, ahead = Math.abs(podium.z - Mth.lerp(part, podium.z, horn.z));
        // The podium ends one block and a half from its middle
        return new Vec3(Mth.lerp(part, podium.x, horn.x), Mth.lerp(Baton.smooth((ahead - 1.25) / 0.5), podium.y, horn.y), Mth.lerp(part, podium.z, horn.z));
    }

    private static Prop prop(double time) {
        return time < WRENCH_OUT ? Prop.STICKS : time < WRENCH_AWAY ? Prop.WRENCH : time < STICKS_OUT ? Prop.NOTHING : Prop.STICKS;
    }

    private static Stance acted(double time, double swing) {
        double right = track(time, SOUR, 74, 48, 70, 61, 5, 71, 5, WRENCH_OUT, BEHIND, 85, 8, 113, 8, 121, 86, 186, 86, 195, 8,
                198, 8, WRENCH_AWAY, BEHIND, 211, 6, STICKS_OUT - 7, 6, STICKS_OUT, BEHIND, STICKS_OUT + 6, 6);
        double left = track(time, SOUR, 74, 48, 70, 61, 5, 71, 5, WRENCH_OUT, BEHIND, 85, 6, STICKS_OUT - 7, 6, STICKS_OUT, BEHIND, STICKS_OUT + 6, 6);
        double out = track(time, SOUR, 34, 48, 30, 61, 6);
        // Shrinks at the note, looks for the horn, and nods when it is right
        double lean = track(time, SOUR, 0, SOUR + 4, -7, 48, -3, 61, 0, 113, 0, 121, 5, 186, 5, 195, 0);
        double look = track(time, 54, 0, 68, -42, 74, -42, 85, 0);
        double nod = track(time, SOUR, 0, SOUR + 4, -9, 48, -4, 61, 6, 74, 6, 85, 4, 113, 4, 119, 9, 172, 9, 176, 22, 180, 6, 184, 20, 189, 4);
        double arms = 23 * swing;
        return new Stance(new Arm(right - arms, out, 0), new Arm(left + arms, out, 0), 0, lean, 0, look, nod);
    }

    /** When a foot comes down, for its sound. */
    List<Integer> footsteps() {
        List<Integer> steps = new ArrayList<>();
        for (int tick = 1; tick < ARRIVE; tick++) {
            if (tick == CUT || tick == CUT - 1 || tick == LEAVE) continue;
            if (Math.floor(legs(tick) / Math.PI + 0.5) != Math.floor(legs(tick - 1) / Math.PI + 0.5)) steps.add(tick);
        }
        return steps;
    }

    /** Times and values in turns. It rests on each value before it leaves for the next one. */
    static double track(double time, double... keys) {
        if (time <= keys[0]) return keys[1];
        for (int i = 2; i < keys.length; i += 2) {
            if (time < keys[i]) return Mth.lerp(Baton.smooth((time - keys[i - 2]) / (keys[i] - keys[i - 2])), keys[i - 1], keys[i + 1]);
        }
        return keys[keys.length - 1];
    }

    static Stance blend(Stance a, Stance b, double part) {
        return new Stance(a.right().to(b.right(), part), a.left().to(b.left(), part), Mth.lerp(part, a.turn(), b.turn()), Mth.lerp(part, a.lean(), b.lean()),
                Mth.lerp(part, a.sway(), b.sway()), Mth.lerp(part, a.look(), b.look()), Mth.lerp(part, a.nod(), b.nod()));
    }
}
