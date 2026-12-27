package com.radaeli.create_horns.showcase.symphony;

import net.minecraft.world.phys.Vec3;

import com.radaeli.create_horns.showcase.clip.Clip;
import com.radaeli.create_horns.showcase.clip.Take;
import com.radaeli.create_horns.showcase.symphony.SymphonyScore.Part;

/** The horns play the opening of Beethoven's Fifth, each from its own block and its own tuning. */
public final class SymphonyClip {
    /** Ticks of the clip before the first note. */
    public static final int LEAD = 20;
    /** For the last note to fade. */
    private static final int TAIL = 60;
    private static final int FOV = 35;

    public static final Clip CLIP = new Clip("fifth_symphony", "The opening of Beethoven's Fifth on a steam organ of horns", 10,
            SymphonyHall.PLACE, SymphonyHall::placeHorns, SymphonyClip::direct);

    private SymphonyClip() {}

    private static void direct(Take take) {
        take.fov(FOV).chunks(4).lasts(LEAD + SymphonyScore.LAST_RELEASE + TAIL);
        take.server(0, (level, player) -> SymphonyHall.sweep(level));
        for (Part part : SymphonyScore.PARTS) {
            for (int start : part.starts()) {
                // A Short blast lasts the same whatever the signal does, which has to end before the next one
                take.server(LEAD + start, (level, player) -> SymphonyHall.signal(level, SymphonyHall.PLACE.origin(), part, true));
                take.server(LEAD + start + part.ticks(), (level, player) -> SymphonyHall.signal(level, SymphonyHall.PLACE.origin(), part, false));
            }
        }
        // Three short notes: one step closer on each
        knocks(take, 0, take.point(-1.5, 3.25, 5), 16);
        // The long one: cut to every horn of the left side
        Vec3 left = take.point(-2.5, 4.7, 2);
        take.cut().orbit(LEAD + 18, left, 14.4, 10, 6).orbit(LEAD + 51, left, 13.4, 4, 5);
        // The answer
        knocks(take, 54, take.point(2.5, 3.25, 5), -16);
        // The horns of the right side, and still on their note the whole hall
        Vec3 right = take.point(3.5, 4.7, 2), all = take.point(0.5, 8.2, 0.5);
        take.cut().orbit(LEAD + 72, right, 14.4, -10, 6).orbit(LEAD + 93, right, 13.6, -6, 5);
        take.cut().orbit(LEAD + 94, all, 26.5, 0, 0).orbit(LEAD + SymphonyScore.LAST_RELEASE + TAIL, all, 28.3, 0, 0);
    }

    /** Close on the two horns of a note, from a moment before the first knock. */
    private static void knocks(Take take, int start, Vec3 target, double azimuth) {
        int from = LEAD + start - (start == 0 ? LEAD : 3);
        take.cut().orbit(from, target, 7.0, azimuth, 6).orbit(LEAD + start, target, 6.6, azimuth, 6)
                .orbit(LEAD + start + 4, target, 6.1, azimuth, 6).orbit(LEAD + start + 6, target, 6.1, azimuth, 6)
                .orbit(LEAD + start + 10, target, 5.7, azimuth, 6).orbit(LEAD + start + 12, target, 5.7, azimuth, 6)
                .orbit(LEAD + start + 16, target, 5.4, azimuth, 6);
    }
}
