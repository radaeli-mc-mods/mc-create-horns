package com.radaeli.create_horns.showcase.symphony;

import net.minecraft.world.phys.Vec3;

import com.radaeli.create_horns.showcase.symphony.Act.Prop;
import com.radaeli.create_horns.showcase.symphony.Baton.Arm;
import com.radaeli.create_horns.showcase.symphony.Baton.Stance;

/**
 * What the conductor does after the movement: turns to the camera, puts the sticks away behind the back and bows. All times
 * are ticks from the end of the last note, and any frame may ask for its own.
 */
public final class Finale {
    /** The camera comes down from the horns to the eyes of the conductor. */
    static final int DOWN = 8, LEVEL = 74;
    static final int TURN = 46, FACES = 64;
    /** The sticks are gone while the hands are behind the back. */
    static final int STOW = 76;
    /** Bends, stays down and comes up again. */
    static final int BOW = 92, LOW = 109, RISE = 121, UP = 141;
    /** The conductor stands still again. From here the video shows the title over a blurred picture, for five seconds. */
    public static final int TITLE = 146;
    /** Some more than the title needs. */
    public static final int LENGTH = TITLE + 112;

    private static final double BEHIND = -30, DEEP = 52;
    /** Ticks of a step on the spot. */
    private static final double STEP = 9;

    private final Baton baton;
    private final Vec3 podium;
    private final int end;

    /** @param end of the last note, in ticks of the score */
    public Finale(Baton baton, Vec3 podium, int end) {
        this.baton = baton;
        this.podium = podium;
        this.end = end;
    }

    public Act at(double time) {
        double own = Baton.smooth((time - TURN + 12) / 14);
        Stance stance = Prelude.blend(baton.at(end + time), acted(time), own);
        double pace = 0.4 * Prelude.track(time, TURN, 0, TURN + 3, 1, FACES - 3, 1, FACES, 0);
        double yaw = Prelude.track(time, TURN, 180, FACES, 0), bow = Prelude.track(time, BOW, 0, LOW, DEEP, RISE, DEEP, UP, 0);
        return new Act(podium, yaw, pace, Math.sin((time - TURN) / STEP * Math.PI), time < STOW ? Prop.STICKS : Prop.NOTHING, stance, bow);
    }

    /** One hand on the chest and the other one behind the back. The arms count from the bent body, and the head from the floor. */
    private static Stance acted(double time) {
        double right = Prelude.track(time, STOW - 7, 6, STOW, BEHIND, STOW + 7, 6, BOW - 4, 6, LOW - 5, 58, RISE + 5, 58, UP, 6);
        double across = Prelude.track(time, BOW - 4, 6, LOW - 5, -44, RISE + 5, -44, UP, 6);
        double left = Prelude.track(time, STOW - 7, 6, STOW, BEHIND, STOW + 7, 6, BOW - 4, 6, LOW - 5, -34, RISE + 5, -34, UP, 6);
        double nod = Prelude.track(time, FACES, 3, BOW, 3, LOW, DEEP + 12, RISE, DEEP + 12, UP, 0);
        return new Stance(new Arm(right, across, 0), new Arm(left, 6, 0), 0, 0, 0, 0, nod);
    }
}
