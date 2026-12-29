package com.radaeli.create_horns.studio;

import java.util.List;
import java.util.stream.IntStream;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.radaeli.create_horns.showcase.clip.Take;
import com.radaeli.create_horns.showcase.symphony.Act;
import com.radaeli.create_horns.showcase.symphony.Act.Prop;
import com.radaeli.create_horns.showcase.symphony.Baton;
import com.radaeli.create_horns.showcase.symphony.Conducting;
import com.radaeli.create_horns.showcase.symphony.MovementCamera;
import com.radaeli.create_horns.showcase.symphony.MovementCamera.Kind;
import com.radaeli.create_horns.showcase.symphony.MovementCamera.Shot;
import com.radaeli.create_horns.showcase.symphony.MovementClip;
import com.radaeli.create_horns.showcase.symphony.MovementHall;
import com.radaeli.create_horns.showcase.symphony.MovementScore;
import com.radaeli.create_horns.showcase.symphony.Prelude;
import com.radaeli.create_horns.showcase.symphony.PreludeScreenClip;

import static org.junit.jupiter.api.Assertions.*;

class PreludeTest {
    private static final MovementScore SCORE = MovementClip.score();
    private static final Conducting CONDUCTING = Conducting.load("fifth_symphony_conducting");
    private static final BlockPos ORIGIN = MovementHall.PLACE.origin();
    private static final List<BlockPos> SEATS = MovementHall.seats(ORIGIN, SCORE.horns());
    private static final int HORN = MovementHall.outOfTune(SCORE, SEATS);
    private static final Vec3 PODIUM = MovementHall.podium(), TUNER = MovementHall.tuner(SEATS.get(HORN));
    private static final Prelude PRELUDE = new Prelude(
            new Baton(CONDUCTING, PODIUM.add(0, 1.35, 0), MovementHall.kinds(SEATS, SCORE.horns())::get), PODIUM, TUNER);

    @Test
    @DisplayName("The horn out of tune is a Scooter Beep of the lowest row that plays the first note, and has room two steps below")
    void horn() {
        assertEquals("scooter_beep", SCORE.horns().get(HORN).definition().id().getPath());
        assertEquals(67, SCORE.horns().get(HORN).midi());
        assertTrue(SCORE.horns().get(HORN).note() >= 2);
    }

    @Test
    @DisplayName("The clip of the tuning screen picks the notes of the horn out of tune on the ticks it plays them, and ends at the button")
    void screen() {
        assertEquals(List.of("F4", "F#4", "G4"), IntStream.range(0, Prelude.CHOICES.size())
                .mapToObj(i -> PreludeScreenClip.choice(i).scientificName(SCORE.horns().get(HORN).definition().rootKey())).toList());
        assertEquals(SCORE.horns().get(HORN).tuning(), PreludeScreenClip.choice(Prelude.CHOICES.size() - 1));
        Take take = PreludeScreenClip.CLIP.take(BlockPos.ZERO);
        List<Integer> clicks = take.cues().stream().map(Take.Cue::tick).toList();
        assertTrue(clicks.containsAll(Prelude.CHOICES), clicks.toString());
        assertTrue(clicks.contains(PreludeScreenClip.DONE) && PreludeScreenClip.DONE < Prelude.LEAVE, clicks.toString());
    }

    @Test
    @DisplayName("The conductor moves without jumps, except on the cut, and is at the horn to tune it and on the podium to conduct")
    void moves() {
        double step = 0.25;
        Act before = PRELUDE.at(0);
        for (double time = step; time < Prelude.LEAD + 20; time += step) {
            Act now = PRELUDE.at(time);
            if (time != Prelude.CUT - 1) {
                assertTrue(now.feet().distanceTo(before.feet()) < 0.15, "Feet at " + time);
                assertTrue(Math.abs(Mth.wrapDegrees(now.yaw() - before.yaw())) < 8, "Body at " + time);
            }
            assertTrue(Math.abs(now.stance().right().raise() - before.stance().right().raise()) < 24, "Right arm at " + time);
            // While the music plays, the left arm shows who comes in as fast as the Baton wants
            if (time > Prelude.SOUR && time < Prelude.LEAD - 5)
                assertTrue(Math.abs(now.stance().left().raise() - before.stance().left().raise()) < 24, "Left arm at " + time);
            assertTrue(Math.abs(now.stance().look() - before.stance().look()) < 8, "Head at " + time);
            before = now;
        }
        for (int choice : Prelude.CHOICES) {
            assertEquals(0, PRELUDE.at(choice).feet().distanceTo(TUNER), 1e-6);
            assertEquals(Prop.WRENCH, PRELUDE.at(choice).prop());
            assertEquals(PRELUDE.at(choice).stance().right(), PRELUDE.at(choice + 9).stance().right(), "Holds the Wrench still");
        }
        assertEquals(1, PRELUDE.at(Prelude.CUT).feet().distanceTo(TUNER), 0.3, "One step away on the cut");
        Act ready = PRELUDE.at(Prelude.LEAD);
        assertEquals(PODIUM, ready.feet());
        assertEquals(Prop.STICKS, ready.prop());
        assertEquals(Prop.STICKS, PRELUDE.at(0).prop());
    }

    @Test
    @DisplayName("The horns stay off the screen until the orbit, and all of them are on it when the theme comes back")
    void reveal() {
        Take take = MovementClip.CLIP.take(ORIGIN);
        List<Shot> shots = new MovementCamera(SCORE, CONDUCTING, SEATS, ORIGIN).shots(-Prelude.LEAD, take.length() - Prelude.LEAD);
        assertEquals(List.of(Kind.FALSE_START, Kind.OPENING), shots.subList(0, 2).stream().map(Shot::kind).toList());
        assertEquals(MovementCamera.HANDOVER, shots.get(1).to() + 2, "The next cut comes one tick early");
        assertNotEquals(Kind.TOWER, shots.get(2).kind(), "Another picture after the opening");
        for (int tick = 0; tick < Prelude.LEAD + 60; tick++) {
            if (tick >= Prelude.CUT && tick < Prelude.LEAVE + 40) continue; // the one that gets tuned
            for (BlockPos seat : SEATS) assertFalse(sees(take.pose(tick), seat, 72), "Sees " + seat + " at " + tick);
        }
        for (int tick = 279; tick < MovementCamera.HANDOVER - 1; tick++) {
            for (BlockPos seat : SEATS) assertTrue(sees(take.pose(Prelude.LEAD + tick), seat, 62), "Misses " + seat + " at " + tick);
        }
    }

    static boolean sees(Take.Pose pose, BlockPos seat, double fov) {
        Vec3 way = seat.getCenter().subtract(pose.eyes()), ahead = Vec3.directionFromRotation(pose.pitch(), pose.yaw());
        Vec3 right = Vec3.directionFromRotation(0, pose.yaw() + 90), up = right.cross(ahead);
        double depth = way.dot(ahead), tall = Math.tan(Math.toRadians(fov / 2)) * depth;
        return depth > 0 && Math.abs(way.dot(up)) < tall && Math.abs(way.dot(right)) < tall * 16 / 9;
    }
}
