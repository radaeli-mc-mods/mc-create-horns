package com.radaeli.create_horns.showcase.symphony;

import net.minecraft.world.phys.Vec3;

import com.radaeli.create_horns.showcase.clip.Clip;
import com.radaeli.create_horns.showcase.clip.Take;
import com.radaeli.create_horns.showcase.symphony.SymphonyScore.Part;

/** The horns play the opening of Beethoven's Fifth, each from its own block and its own tuning. */
public final class SymphonyClip {
    /** Ticks of the clip before the first note. */
    public static final int LEAD = 45;
    /** For the last note to fade. */
    private static final int TAIL = 60;
    private static final int FOV = 38;

    public static final Clip CLIP = new Clip("fifth_symphony", "The opening of Beethoven's Fifth on a steam organ of horns", 10,
            SymphonyHall.PLACE, SymphonyHall::placeHorns, SymphonyClip::direct);

    private SymphonyClip() {}

    private static void direct(Take take) {
        take.ghost().fov(FOV).chunks(4).lasts(LEAD + SymphonyScore.LAST_RELEASE + TAIL);
        take.server(0, (level, player) -> SymphonyHall.sweep(level, SymphonyHall.PLACE));
        Audience.watch(take);
        for (Part part : SymphonyScore.PARTS) {
            for (int start : part.starts()) {
                // A Short blast lasts the same whatever the signal does, which has to end before the next one
                take.server(LEAD + start, (level, player) -> SymphonyHall.signal(level, SymphonyHall.PLACE.origin(), part, true));
                take.server(LEAD + start + part.ticks(), (level, player) -> SymphonyHall.signal(level, SymphonyHall.PLACE.origin(), part, false));
            }
        }
        Vec3 podium = ConcertHall.conductor(SymphonyHall.PLACE.origin(), SymphonyHall.PODIUM), chest = podium.add(0, 1.45, 0);
        Conducting conducting = Conducting.load("fifth_symphony_opening_conducting");
        Baton baton = new Baton(conducting, podium.add(0, Conductor.SHOULDERS, 0), SymphonyHall::middle);
        take.cue(0, mc -> Conductor.enter(mc, time -> Act.conducting(podium, baton.at(time - LEAD))));

        // Three short notes over the shoulder of the conductor: one step closer on each
        knocks(take, 0, chest.add(-0.9, 0.5, -3), new Vec3(1, 0.13, 2.6), 7.4);
        // The long one: cut to every horn of the left side
        Vec3 left = take.point(-1.6, 4.9, 2);
        take.cut().orbit(LEAD + 18, left, 17.4, 12, 1).orbit(LEAD + 42, left, 16.2, 5, 1);
        // The answer, from between the horns
        knocks(take, 43, chest.add(0, 0.1, 0), new Vec3(-0.45, -0.12, -1), 3.6);
        // The horns of the right side, and still on their note the whole hall
        Vec3 right = take.point(2.6, 4.9, 2), all = take.point(0.5, 6.4, 0.5);
        take.cut().orbit(LEAD + 71, right, 17.4, -12, 1).orbit(LEAD + 92, right, 16.4, -7, 1);
        take.cue(LEAD + 93, mc -> mc.options.fov().set(50));
        take.cut().camera(LEAD + 93, take.point(0.5, 6.6, 26), all).camera(LEAD + SymphonyScore.LAST_RELEASE + TAIL, take.point(0.5, 7, 28.4), all);
    }

    /**
     * Closer on each of the three short notes.
     *
     * @param first tick of the shot, which for the opening is the start of the clip
     * @param way   from the target to the camera
     */
    private static void knocks(Take take, int first, Vec3 target, Vec3 way, double distance) {
        boolean opening = first == 0;
        int from = opening ? 0 : LEAD + first, note = LEAD + (opening ? 0 : 54);
        Vec3 ahead = way.normalize();
        take.cut().camera(from, target.add(ahead.scale(distance * 1.12)), target);
        for (int knock = 0; knock < 3; knock++) {
            double closer = distance * (1 - 0.07 * knock);
            take.camera(note + 6 * knock, target.add(ahead.scale(closer)), target);
            if (knock < 2) take.camera(note + 6 * knock + 4, target.add(ahead.scale(closer - distance * 0.07)), target);
        }
        take.camera(note + 16, target.add(ahead.scale(distance * 0.8)), target);
    }
}
