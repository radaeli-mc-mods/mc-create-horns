package com.radaeli.create_horns.studio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import com.radaeli.create_horns.showcase.clip.Take;
import com.radaeli.create_horns.showcase.symphony.Act;
import com.radaeli.create_horns.showcase.symphony.Act.Prop;
import com.radaeli.create_horns.showcase.symphony.Baton;
import com.radaeli.create_horns.showcase.symphony.Conducting;
import com.radaeli.create_horns.showcase.symphony.Finale;
import com.radaeli.create_horns.showcase.symphony.MovementCamera;
import com.radaeli.create_horns.showcase.symphony.MovementCamera.Kind;
import com.radaeli.create_horns.showcase.symphony.MovementCamera.Shot;
import com.radaeli.create_horns.showcase.symphony.MovementClip;
import com.radaeli.create_horns.showcase.symphony.MovementHall;
import com.radaeli.create_horns.showcase.symphony.MovementScore;

class FinaleTest {
    private static final MovementScore SCORE = MovementClip.score();
    private static final Conducting CONDUCTING = Conducting.load("fifth_symphony_conducting");
    private static final BlockPos ORIGIN = MovementHall.PLACE.origin();
    private static final List<BlockPos> SEATS = MovementHall.seats(ORIGIN, SCORE.horns());
    private static final Vec3 PODIUM = MovementHall.podium();
    private static final Finale FINALE = new Finale(
            new Baton(CONDUCTING, PODIUM.add(0, 1.35, 0), MovementHall.kinds(SEATS, SCORE.horns())::get), PODIUM, SCORE.ticks());

    @Test
    @DisplayName("The conductor turns to the camera, puts the sticks away, bows once and stands again before the title")
    void bows() {
        Act before = FINALE.at(0);
        assertEquals(180, before.yaw());
        double deepest = 0;
        for (double time = 0.25; time < Finale.LENGTH; time += 0.25) {
            Act now = FINALE.at(time);
            assertTrue(Math.abs(Mth.wrapDegrees(now.yaw() - before.yaw())) < 8, "Body at " + time);
            assertTrue(Math.abs(now.bow() - before.bow()) < 3, "Bow at " + time);
            assertTrue(Math.abs(now.stance().right().raise() - before.stance().right().raise()) < 24, "Right arm at " + time);
            if (now.prop() != before.prop()) assertTrue(now.stance().right().raise() < -25, "The sticks go away behind the back");
            if (now.bow() > 0) {
                assertEquals(0, now.yaw(), 1e-6, "Bows to the camera");
                assertEquals(Prop.NOTHING, now.prop());
            }
            deepest = Math.max(deepest, now.bow());
            before = now;
        }
        assertTrue(deepest > 40);
        for (double time = Finale.TITLE; time < Finale.LENGTH; time++) assertEquals(0, FINALE.at(time).bow());
        assertTrue(Finale.LENGTH - Finale.TITLE > 100, "Five seconds of title");
    }

    @Test
    @DisplayName("The last shot has all the horns for the last chords and ends in front of the eyes of the conductor")
    void camera() {
        Take take = MovementClip.CLIP.take(ORIGIN);
        List<Shot> shots = new MovementCamera(SCORE, CONDUCTING, SEATS, ORIGIN).shots(-MovementClip.LEAD, take.length() - MovementClip.LEAD);
        Shot last = shots.get(shots.size() - 1);
        assertEquals(Kind.FINALE, last.kind());
        int end = MovementClip.LEAD + SCORE.ticks();
        for (int tick = MovementClip.LEAD + last.from(); tick < end; tick++) {
            for (BlockPos seat : SEATS) assertTrue(PreludeTest.sees(take.pose(tick), seat, 66), "Misses " + seat + " at " + tick);
        }
        Vec3 eyes = take.pose(end + Finale.TITLE).eyes().subtract(PODIUM);
        assertEquals(1.62, eyes.y, 0.1);
        assertEquals(0, eyes.x, 0.01);
        assertTrue(eyes.z > 3 && eyes.z < 4);
    }
}
