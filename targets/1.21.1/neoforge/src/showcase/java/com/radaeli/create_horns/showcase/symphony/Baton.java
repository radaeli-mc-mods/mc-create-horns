package com.radaeli.create_horns.showcase.symphony;

import java.util.List;
import java.util.function.Function;
import java.util.function.ToDoubleFunction;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import com.radaeli.create_horns.showcase.symphony.Conducting.Bar;
import com.radaeli.create_horns.showcase.symphony.Conducting.Entry;
import com.radaeli.create_horns.showcase.symphony.Conducting.Gesture;
import com.radaeli.create_horns.showcase.symphony.Conducting.Move;
import com.radaeli.create_horns.showcase.symphony.Conducting.Tap;

/**
 * Turns the score into the body of the conductor. Everything comes from the time alone, so any frame may ask for its own
 * moment and nothing trembles between two ticks.
 */
public final class Baton {
    /**
     * Degrees.
     *
     * @param raise 0 hangs, 90 points ahead and 180 straight up
     * @param out   away from the middle of the body
     * @param wrist how much the stick bends down from the hand
     */
    public record Arm(double raise, double out, double wrist) {
        Arm to(Arm other, double part) {
            return new Arm(Mth.lerp(part, raise, other.raise), Mth.lerp(part, out, other.out), Mth.lerp(part, wrist, other.wrist));
        }
    }

    /**
     * Degrees. Left is the left of the conductor.
     *
     * @param turn of the whole body to the left
     * @param lean forward
     * @param sway to the left
     * @param look of the head to the left, on top of the turn
     * @param nod  of the head, down
     */
    public record Stance(Arm right, Arm left, double turn, double lean, double sway, double look, double nod) {}

    /** Degrees to the left and up. */
    private record Aim(double left, double up) {}

    private static final Arm HANGING = new Arm(6, 6, 0), READY = new Arm(66, 4, 0), CLOSED = new Arm(84, -16, 0), QUIET = new Arm(46, -14, 0);
    private static final double[] SIDES = {8, -12, 30, 10}, LIFTS = {0, 4, 2, 12};
    /** Ticks for the arms to come up before the first gesture, and to rest after the last one. */
    private static final double RISE = 14, REST = 14, LOWER = 40;

    private final Conducting score;
    private final Function<String, Vec3> horns;
    private final Vec3 chest;

    /**
     * @param chest where the arms start. The conductor faces north
     * @param horns where a kind of horn is
     */
    public Baton(Conducting score, Vec3 chest, Function<String, Vec3> horns) {
        this.score = score;
        this.chest = chest;
        this.horns = horns;
    }

    /** @param time ticks from the first note */
    public Stance at(double time) {
        double strength = around(time, Bar::strength), trend = around(time, Bar::trend);
        double presence = presence(time);
        Aim focus = focus(time);
        double turn = Mth.clamp(focus.left * 0.4, -22, 22) * presence;

        double tap = pulse(score.taps(), time, Tap::tick, Tap::strength, 1.4, 2.4);
        double beat = pulse(score.gestures(), time, Gesture::tick, g -> g.move() == Move.BEAT || g.move() == Move.HOLD ? g.strength() : 0, 1.5, 5);
        Arm path = path(time), before = path(time - 1.2);
        // The stick comes a little after the hand
        double wrist = Mth.clamp((path.raise - before.raise) * 0.9, -38, 30) + tap * 42;
        Arm right = new Arm(path.raise - tap * 13, path.out, wrist);

        double both = smooth((strength - 0.42) / 0.4);
        Arm rest = new Arm(QUIET.raise + 44 * Math.max(0, trend) - 14 * Math.max(0, -trend), QUIET.out + 14 * Math.max(0, trend), 0);
        Arm left = HANGING.to(rest, presence).to(new Arm(path.raise - tap * 9, path.out, wrist), both);

        // Shows who comes in. A whole group at once gets both arms
        Entry entry = entry(time);
        double looked = 0;
        Aim call = focus;
        if (entry != null) {
            double part = smooth((time - entry.tick() + 7) / 6) * (1 - smooth((time - entry.tick() - 5) / 7));
            long together = score.entries().stream().filter(e -> e.tick() == entry.tick()).count();
            if (together >= 3) {
                Arm open = new Arm(112, 42, -10);
                left = left.to(open, part * 0.85);
                right = right.to(open, part * 0.45);
            } else {
                call = aim(entry.horn());
                left = left.to(new Arm(Mth.clamp(90 + call.up, 80, 135), Mth.clamp(call.left - turn, -38, 50), 8), part * 0.92);
                looked = part * 0.8;
            }
        }
        double look = Mth.lerp(looked, focus.left, call.left) * presence - turn, up = Mth.lerp(looked, focus.up, call.up);
        double ended = 1 - presence;
        return new Stance(right, left, turn, (1 - strength) * 5 * presence + beat * 4 - 2 * strength, (path.out - 8) * 0.07,
                Mth.clamp(look, -50, 50), Mth.clamp(-up * 0.7, -32, 20) * presence + beat * 9 + ended * 14);
    }

    // --- the hands ---

    /** Where the right hand is, before the flicks of the wrist. The left one mirrors it. */
    private Arm path(double time) {
        List<Gesture> gestures = score.gestures();
        Gesture first = gestures.get(0), end = gestures.get(gestures.size() - 1);
        if (time < first.tick()) return HANGING.to(READY, smooth((time - first.tick() + RISE) / (RISE - 2)));
        if (time >= end.tick()) return CLOSED.to(HANGING, smooth((time - end.tick() - REST) / LOWER));
        int i = index(time);
        Gesture from = gestures.get(i), to = gestures.get(i + 1);
        double part = (time - from.tick()) / (to.tick() - from.tick());
        if (from.move() == Move.HOLD) return hold(from, to, time);
        if (from.move() == Move.CUT) return CLOSED.to(READY, smooth(part));
        boolean closed = i > 0 && gestures.get(i - 1).tick() == from.tick();
        Arm start = from.move() == Move.PREPARE ? closed ? CLOSED : READY : ictus(from), stop = to.move() == Move.CUT ? CLOSED : ictus(to);
        Arm base = start.to(stop, smooth(part));
        // A dry beat bounces like a ball. A round one slows down at the bottom too
        double early = Math.pow(part, 0.85), bounce = 4 * early * (1 - early), round = Math.pow(Math.sin(Math.PI * part), 2);
        double height = Mth.lerp(score.bar(time).smooth(), bounce, round), strength = (from.strength() + 2 * to.strength()) / 3;
        return new Arm(base.raise + height * Math.max(8, 94 + 58 * strength - base.raise), base.out + height * 10 * strength, 0);
    }

    private static Arm ictus(Gesture beat) {
        return new Arm(78 - 28 * beat.strength() + LIFTS[beat.step() - 1], SIDES[beat.step() - 1], 0);
    }

    private static Arm hold(Gesture from, Gesture to, double time) {
        double age = time - from.tick(), opening = Math.min(9, (to.tick() - from.tick()) * 0.5);
        double open = 1 - Math.pow(1 - Mth.clamp(age / opening, 0, 1), 3);
        Arm wide = new Arm(104 + 20 * from.strength() + 3 * Math.sin(age / 11) + Math.min(8, age * 0.12), 10 + 44 * from.strength(), 0);
        Arm held = ictus(from).to(wide, open);
        // A small circle, and the sound is gone
        double closing = Mth.clamp((time - to.tick() + 6) / 6, 0, 1);
        Arm shut = held.to(CLOSED, closing * closing * closing);
        return new Arm(shut.raise + 20 * Math.sin(Math.PI * closing), shut.out, 0);
    }

    /** The last gesture that has started. */
    private int index(double time) {
        List<Gesture> gestures = score.gestures();
        int low = 0, high = gestures.size() - 1;
        while (low < high) {
            int middle = (low + high + 1) / 2;
            if (gestures.get(middle).tick() <= time) low = middle;
            else high = middle - 1;
        }
        return low;
    }

    // --- the rest of the body ---

    /** 0 before and after the music, with the arms down. */
    private double presence(double time) {
        int first = score.gestures().get(0).tick(), end = score.gestures().get(score.gestures().size() - 1).tick();
        return smooth((time - first + RISE) / RISE) * (1 - smooth((time - end - REST) / LOWER));
    }

    /** Softened over the bars around a time. */
    private double around(double time, ToDoubleFunction<Bar> value) {
        double sum = 0;
        for (int i = -6; i <= 6; i++) sum += value.applyAsDouble(score.bar(time + 1 + i));
        return sum / 13;
    }

    private Aim focus(double time) {
        double left = 0, up = 0;
        for (int i = -6; i <= 6; i++) {
            Aim aim = aim(score.bar(time - 1 + i).focus());
            left += aim.left;
            up += aim.up;
        }
        return new Aim(left / 13, up / 13);
    }

    private Aim aim(String horn) {
        Vec3 way = horns.apply(horn).subtract(chest);
        return new Aim(Math.toDegrees(Math.atan2(-way.x, -way.z)), Math.toDegrees(Math.atan2(way.y, way.horizontalDistance())));
    }

    /** The one whose sign shows at this time. */
    private Entry entry(double time) {
        Entry found = null;
        for (Entry entry : score.entries()) {
            if (entry.tick() - 7 > time) break;
            if (time < entry.tick() + 12 && (found == null || found.tick() != entry.tick())) found = entry;
        }
        return found;
    }

    /** 1 on the tick of something, after a short way up and before a way down. */
    private static <T> double pulse(List<T> all, double time, ToDoubleFunction<T> tick, ToDoubleFunction<T> strength, double rise, double fall) {
        double most = 0;
        for (T one : all) {
            double age = time - tick.applyAsDouble(one);
            if (age < -rise) break;
            if (age > fall) continue;
            most = Math.max(most, strength.applyAsDouble(one) * (age < 0 ? smooth(1 + age / rise) : 1 - smooth(age / fall)));
        }
        return most;
    }

    static double smooth(double part) {
        double c = Mth.clamp(part, 0, 1);
        return c * c * (3 - 2 * c);
    }
}
