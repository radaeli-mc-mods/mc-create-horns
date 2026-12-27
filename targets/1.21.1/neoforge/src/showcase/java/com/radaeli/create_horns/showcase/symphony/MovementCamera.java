package com.radaeli.create_horns.showcase.symphony;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.DoubleFunction;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import com.radaeli.create_horns.showcase.clip.Take;
import com.radaeli.create_horns.showcase.symphony.Conducting.Bar;
import com.radaeli.create_horns.showcase.symphony.Conducting.Gesture;
import com.radaeli.create_horns.showcase.symphony.Conducting.Move;
import com.radaeli.create_horns.showcase.symphony.MovementScore.Note;

/**
 * Films the movement around the one who conducts it. The score decides the cuts, how long the shots are, how much the
 * camera moves, and which horns get a shot of their own.
 */
public final class MovementCamera {
    /** Slow shots for the soft music and short ones for the loud. */
    private static final double SOFT = 128, LOUD = 54;
    /** No cut comes closer than this to another one. */
    private static final int SHORTEST = 18;
    /** A cut comes this much before its beat, so that the eye is there when it sounds. */
    private static final int EARLY = 1;

    /** What a shot is about. */
    public enum Kind {
        /** The face, from between the horns. */
        FACE,
        /** From the side, with the windows behind. */
        PROFILE,
        /** Over the shoulder, to the horns that have the melody. */
        SHOULDER,
        /** From the floor behind the podium, with the wall of horns over the conductor. */
        TOWER,
        /** Around the podium. */
        ORBIT,
        /** Goes up over the podium. */
        CRANE,
        /** Down from the big horns to the conductor and the empty seats. */
        CHOIR,
        /** The horns alone. */
        HORNS,
        /** All of them, from over the seats. */
        WIDE,
        /** From the back rows, over the heads of the audience. */
        HOUSE
    }

    private static final Set<Kind> WITHOUT_FACE = Set.of(Kind.HORNS, Kind.WIDE);

    /** @param path where the camera is along the shot, from 0 to 1 */
    public record Shot(Kind kind, int from, int to, int fov, DoubleFunction<Take.Pose> path) {}

    private final MovementScore score;
    private final Conducting conducting;
    private final List<BlockPos> seats;
    private final BlockPos origin;
    private final Vec3 chest;
    private final Map<Kind, Integer> used = new HashMap<>();
    private Kind last;
    private String lastHorns = "";

    public MovementCamera(MovementScore score, Conducting conducting, List<BlockPos> seats, BlockPos origin) {
        this.score = score;
        this.conducting = conducting;
        this.seats = seats;
        this.origin = origin;
        chest = ConcertHall.conductor(origin, MovementHall.PODIUM).add(0, 1.4, 0);
    }

    /** @param lead ticks before the first note, @param length of the whole take */
    void film(Take take, int lead, int length) {
        List<Shot> shots = shots(-lead, length - lead);
        take.fov(shots.get(0).fov);
        for (Shot shot : shots) {
            int from = lead + shot.from, to = lead + shot.to;
            take.cue(from, mc -> mc.options.fov().set(shot.fov));
            take.shot(from, to, tick -> shot.path.apply((tick - from) / (double) (to - from)));
        }
    }

    /** In ticks of the score. */
    public List<Shot> shots(int start, int end) {
        List<Integer> cuts = cuts();
        List<Shot> shots = new ArrayList<>();
        for (int i = 0; i < cuts.size(); i++) {
            int from = i == 0 ? start : cuts.get(i) - EARLY, to = i == cuts.size() - 1 ? end : cuts.get(i + 1) - EARLY - 1;
            Kind kind = i == 0 ? Kind.TOWER : i == cuts.size() - 1 ? Kind.WIDE : choose(i, from, to);
            used.put(kind, i);
            last = kind;
            shots.add(shot(kind, i, from, to));
        }
        return shots;
    }

    // --- the cuts ---

    /** Beats that start a shot. */
    List<Integer> cuts() {
        TreeSet<Integer> fixed = new TreeSet<>();
        for (Gesture gesture : conducting.gestures()) {
            if (gesture.move() == Move.PREPARE && gesture.tick() > 0 || gesture.move() == Move.HOLD) fixed.add(gesture.tick());
            // Long enough for two pictures
            if (gesture.move() == Move.HOLD && next(gesture) - gesture.tick() > 80) fixed.add(gesture.tick() + (next(gesture) - gesture.tick()) * 2 / 5);
        }
        int ending = score.ticks() - 60;
        fixed.add(conducting.bar(ending).tick());
        TreeMap<Integer, Integer> attacks = new TreeMap<>();
        for (Note note : score.notes()) attacks.merge(note.start(), 1, Integer::sum);

        List<Integer> cuts = new ArrayList<>(List.of(0));
        int now = 0;
        while (now < fixed.last()) {
            int must = fixed.higher(now);
            double length = Mth.lerp(loudness(now, now + 40), SOFT, LOUD);
            int best = must;
            if (must - now > length * 1.35) {
                double most = Double.NEGATIVE_INFINITY;
                for (Bar bar : conducting.bars()) {
                    int at = bar.tick();
                    if (at < now + length * 0.6 || at > now + length * 1.4 || must - at < SHORTEST * 1.5) continue;
                    double jump = Math.abs(bar.strength() - conducting.bar(at - 1).strength()) * 30;
                    double entries = conducting.entries().stream().filter(e -> Math.abs(e.tick() - at) < 4).count() * 2.0;
                    Integer before = attacks.lowerKey(at);
                    double silence = before == null ? 0 : Math.min(12, at - before);
                    double worth = jump + entries + silence + attacks.getOrDefault(at, 0) * 0.4 - Math.abs(at - now - length) / length * 8;
                    if (worth > most) {
                        most = worth;
                        best = at;
                    }
                }
            }
            if (best - now >= SHORTEST || now == 0) cuts.add(best);
            now = best;
        }
        return cuts;
    }

    private int next(Gesture gesture) {
        return conducting.gestures().stream().mapToInt(Gesture::tick).filter(tick -> tick > gesture.tick()).findFirst().orElse(score.ticks());
    }

    private double loudness(int from, int to) {
        double sum = 0;
        for (int i = 0; i <= 8; i++) sum += conducting.bar(from + (to - from) * i / 8.0).strength();
        return Mth.clamp((sum / 9 - 0.35) / 0.55, 0, 1);
    }

    // --- the shots ---

    private Kind choose(int number, int from, int to) {
        double loud = loudness(from, to), growth = conducting.bar(to).strength() - conducting.bar(from + 2).strength();
        boolean held = conducting.gestures().stream().anyMatch(g -> g.move() == Move.HOLD && Math.abs(g.tick() - from - EARLY) < 2);
        boolean call = conducting.gestures().stream().anyMatch(g -> g.move() == Move.PREPARE && Math.abs(g.tick() - from - EARLY) < 2);
        List<Kind> kinds;
        boolean still = conducting.gestures().stream().anyMatch(g -> g.move() == Move.HOLD && g.tick() + 30 < from && next(g) > from + 30);
        // The solo in the middle of the movement: the horn that plays it, and the conductor who listens
        if (still) return Kind.FACE;
        if (held && to - from > 30) return Kind.HORNS;
        if (held) kinds = List.of(Kind.WIDE, Kind.CHOIR, Kind.HOUSE, Kind.TOWER, Kind.ORBIT);
        else if (call) kinds = List.of(Kind.FACE, Kind.PROFILE, Kind.TOWER);
        else if (growth > 0.25) kinds = List.of(Kind.CRANE, Kind.ORBIT, Kind.SHOULDER);
        else if (loud > 0.7) kinds = List.of(Kind.TOWER, Kind.HORNS, Kind.FACE, Kind.ORBIT, Kind.HOUSE, Kind.WIDE, Kind.HORNS, Kind.CHOIR);
        else kinds = List.of(Kind.SHOULDER, Kind.HORNS, Kind.FACE, Kind.PROFILE, Kind.CRANE, Kind.ORBIT);
        // The one that has not been on the screen for the longest time, and never two shots in a row without the conductor
        boolean face = last != null && WITHOUT_FACE.contains(last);
        Kind best = null;
        int most = -1;
        for (Kind kind : kinds) {
            if (kind == last || face && WITHOUT_FACE.contains(kind)) continue;
            int rest = number - used.getOrDefault(kind, -20);
            // The horns are what the clip is about too
            if (kind == Kind.HORNS) rest *= 2;
            if (rest > most) {
                most = rest;
                best = kind;
            }
        }
        return best;
    }

    private Shot shot(Kind kind, int number, int from, int to) {
        double loud = loudness(from, to);
        int side = number % 2 == 0 ? 1 : -1;
        return switch (kind) {
            case FACE -> around(kind, from, to, loud > 0.6 ? 46 : 38, chest.add(0, 0.12, 0), side * 24, side * (loud > 0.6 ? 12 : 4), 3.7, loud > 0.6 ? 2.5 : 3.0,
                    -4, loud > 0.6 ? -10 : -2, 180);
            case PROFILE -> around(kind, from, to, 40, chest.add(0, 0.2, -0.3), side * 98, side * 76, loud > 0.6 ? 3.9 : 4.8, loud > 0.6 ? 2.9 : 3.9, -5, -1, 0);
            case SHOULDER -> shoulder(side, from, to);
            case TOWER -> around(kind, from, to, 62, chest.add(0, 1.5, -1), side * 16, side * -6, number == 0 ? 7.2 : 6.6, number == 0 ? 4.6 : 5.0, -17, -20, 0);
            case ORBIT -> orbit(side, loud, from, to);
            case CRANE -> around(kind, from, to, 58, chest.add(0, 0, -1.6), side * 44, side * 16, 4.2, 6.8, 0, 36, 0);
            case CHOIR -> around(kind, from, to, 56, chest.add(0, 0.5, 1.5), side * 34, side * 14, 8.2, 6.4, 27, 15, 180);
            case HORNS -> horns(number, from, to);
            case HOUSE -> house(side, from, to);
            case WIDE -> wide(number, side, from, to, to > score.ticks());
        };
    }

    /**
     * @param azimuth from where the camera looks, 0 from the seats and 90 from the east
     * @param base    what the azimuths count from
     */
    private Shot around(Kind kind, int from, int to, int fov, Vec3 target, double azimuth, double azimuthTo, double distance, double distanceTo,
            double rise, double riseTo, double base) {
        return new Shot(kind, from, to, fov, part -> {
            double t = drift(part), hit = hit(Mth.lerp(part, from, to));
            return look(target, base + Mth.lerp(t, azimuth, azimuthTo), Mth.lerp(t, distance, distanceTo) * (1 - 0.045 * hit), Mth.lerp(t, rise, riseTo));
        });
    }

    private Shot orbit(int side, double loud, int from, int to) {
        double turn = Math.min(200, (to - from) * Mth.lerp(loud, 1.0, 1.9)), start = side * -(turn / 2) + (to % 2 == 0 ? 0 : 180);
        return new Shot(Kind.ORBIT, from, to, 55, part -> {
            double azimuth = start + side * turn * drift(part);
            // The horns leave less room in front than there is behind
            double distance = Mth.lerp((1 - Math.cos(Math.toRadians(azimuth))) / 2, 5.4, 3.4);
            return look(chest.add(0, 0.2, 0), azimuth, distance * (1 - 0.04 * hit(Mth.lerp(part, from, to))), Mth.lerp(part, 2, 14));
        });
    }

    /** The conductor in front, and behind the horns that have the melody. */
    private Shot shoulder(int side, int from, int to) {
        Vec3 melody = middle(playing(from, to, conducting.bar((from + to) / 2.0).focus()));
        Vec3 target = chest.lerp(melody, 0.55);
        // From the other side, so that they do not cover each other
        double away = melody.x - chest.x > 1 ? -1 : melody.x - chest.x < -1 ? 1 : side;
        return new Shot(Kind.SHOULDER, from, to, 52, part -> {
            double t = drift(part);
            Vec3 eyes = chest.add(away * Mth.lerp(t, 2.3, 1.7), Mth.lerp(t, 0.5, 0.9), Mth.lerp(t, 4.4, 3.2));
            return Take.Pose.at(eyes, target);
        });
    }

    private Shot horns(int number, int from, int to) {
        Map<String, Integer> blasts = new HashMap<>();
        for (Note note : score.notes()) {
            if (note.start() >= from && note.start() < to) blasts.merge(kind(note.horn()), 1 + Math.min(4, note.ticks() / 4), Integer::sum);
        }
        conducting.entries().stream().filter(e -> Math.abs(e.tick() - from) < 12).forEach(e -> blasts.merge(e.horn(), 14, Integer::sum));
        blasts.remove(blasts.size() > 1 ? lastHorns : "");
        lastHorns = blasts.keySet().stream().max((a, b) -> blasts.get(a) - blasts.get(b)).orElse("brass_bugle");
        Set<Integer> shown = playing(from, to, lastHorns);
        double side = new double[] {-24, 16, -12, 26}[number % 4], rise = new double[] {8, -4, 14, 3}[number / 2 % 4];
        View near = frame(shown, side, rise, 40), far = near.with(side * 0.5, near.distance * 1.22);
        boolean closer = number % 3 != 0;
        return views(Kind.HORNS, from, to, 40, closer ? far : near, closer ? near : far);
    }

    private Shot house(int side, int from, int to) {
        Vec3 target = Vec3.atLowerCornerOf(origin).add(0.5, 6.5, 8);
        return new Shot(Kind.HOUSE, from, to, 50, part -> {
            double t = drift(part);
            return Take.Pose.at(Vec3.atLowerCornerOf(origin).add(0.5 + side * Mth.lerp(t, 7.4, 5), Mth.lerp(t, 8.3, 8.9), Mth.lerp(t, 36.5, 33.5)), target);
        });
    }

    private Shot wide(int number, int side, int from, int to, boolean ending) {
        Set<Integer> all = new HashSet<>();
        for (int i = 0; i < seats.size(); i++) all.add(i);
        View whole = frame(all, side * 7, 3, 48);
        View start = whole.with(ending ? 0 : side * 9, 19), stop = whole.with(ending ? 0 : side * 3, ending ? 27 : number % 3 == 0 ? 21.5 : 16.5);
        return views(Kind.WIDE, from, to, 48, start, stop);
    }

    private record View(Vec3 target, double distance, double side, double rise) {
        View with(double side, double distance) {
            return new View(target, distance, side, rise);
        }

        View to(View other, double part) {
            return new View(target.lerp(other.target, part), Mth.lerp(part, distance, other.distance), Mth.lerp(part, side, other.side),
                    Mth.lerp(part, rise, other.rise));
        }

        Take.Pose pose() {
            return look(target, side, distance, rise);
        }
    }

    private Shot views(Kind kind, int from, int to, int fov, View start, View end) {
        View clear = start, stop = end;
        // Beside the conductor, not through them
        for (int i = 0; i < 12 && kind == Kind.HORNS && (covered(clear.pose()) || covered(stop.pose())); i++) {
            double more = clear.side < 0 ? -5 : 5;
            clear = clear.with(clear.side + more, clear.distance);
            stop = stop.with(stop.side + more, stop.distance);
        }
        // Sodium may miss a frame when the camera enters another chunk section, so a move stays in one
        for (int i = 0; i < 8 && section(clear.pose()) != section(stop.pose()); i++) stop = i == 7 ? clear : clear.to(stop, 0.7);
        View a = clear, b = stop;
        return new Shot(kind, from, to, fov, part -> a.to(b, drift(part)).pose());
    }

    public static long section(Take.Pose pose) {
        return SectionPos.asLong(BlockPos.containing(pose.eyes()));
    }

    /** Whether the conductor is right in front of the camera. */
    private boolean covered(Take.Pose pose) {
        Vec3 way = chest.subtract(pose.eyes()), ahead = Vec3.directionFromRotation(pose.pitch(), pose.yaw());
        double depth = way.dot(ahead);
        return way.length() < 1.6 || depth > 0 && depth < 7 && way.subtract(ahead.scale(depth)).length() < 0.7 + depth * 0.16;
    }

    /** Horns of a kind that sound in a shot, or all of that kind. */
    private Set<Integer> playing(int from, int to, String kind) {
        Set<Integer> horns = new HashSet<>();
        for (Note note : score.notes()) if (note.start() >= from && note.start() < to && kind(note.horn()).equals(kind)) horns.add(note.horn());
        if (horns.isEmpty()) for (int i = 0; i < seats.size(); i++) if (kind(i).equals(kind)) horns.add(i);
        return horns;
    }

    private String kind(int horn) {
        return score.horns().get(horn).definition().id().getPath();
    }

    private Vec3 middle(Set<Integer> horns) {
        return horns.stream().map(horn -> seats.get(horn).getCenter()).reduce(Vec3.ZERO, Vec3::add).scale(1.0 / horns.size());
    }

    /** Far enough to see all of these horns and their lamps. */
    private View frame(Set<Integer> horns, double side, double rise, int fov) {
        double left = 99, right = -99, low = 99, high = -99, back = 99, front = -99;
        for (int horn : horns) {
            BlockPos seat = seats.get(horn).subtract(origin);
            left = Math.min(left, seat.getX());
            right = Math.max(right, seat.getX() + 1);
            low = Math.min(low, seat.getY() - 1.2);
            high = Math.max(high, seat.getY() + 1.3);
            back = Math.min(back, seat.getZ());
            front = Math.max(front, seat.getZ() + 1);
        }
        double tall = Math.tan(Math.toRadians(fov / 2.0)), wide = tall * 16 / 9;
        Vec3 target = Vec3.atLowerCornerOf(origin).add((left + right) / 2, (low + high) / 2, (back + front) / 2);
        double distance = Math.max((high - low) / 2 / tall, (right - left) / 2 / wide) * 1.05 + (front - back) / 2 + 0.6;
        return new View(target, Math.max(4.6, distance), side, rise);
    }

    private static Take.Pose look(Vec3 target, double azimuth, double distance, double rise) {
        double az = Math.toRadians(azimuth), el = Math.toRadians(rise);
        return Take.Pose.at(target.add(Math.sin(az) * Math.cos(el) * distance, Math.sin(el) * distance, Math.cos(az) * Math.cos(el) * distance), target);
    }

    /** Moves from the first moment, and slows down a little before the cut. */
    private static double drift(double part) {
        return part * (1.35 - 0.35 * part);
    }

    /** The camera feels the loud beats: 1 on one of them, and soon 0. */
    private double hit(double time) {
        double most = 0;
        for (Gesture gesture : conducting.gestures()) {
            double age = time - gesture.tick();
            if (age < -1) break;
            if (age < 8 && gesture.move() != Move.PREPARE && gesture.move() != Move.CUT && gesture.strength() > 0.7) {
                most = Math.max(most, gesture.strength() * (age < 0 ? 1 + age : 1 - Baton.smooth(age / 8)));
            }
        }
        return most;
    }
}
