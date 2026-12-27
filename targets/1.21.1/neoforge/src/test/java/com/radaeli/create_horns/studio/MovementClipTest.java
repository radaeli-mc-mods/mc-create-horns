package com.radaeli.create_horns.studio;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.radaeli.create_horns.api.AudioMode;
import com.radaeli.create_horns.showcase.clip.Place;
import com.radaeli.create_horns.showcase.clip.Take;
import com.radaeli.create_horns.showcase.symphony.Baton;
import com.radaeli.create_horns.showcase.symphony.Conducting;
import com.radaeli.create_horns.showcase.symphony.Conducting.Gesture;
import com.radaeli.create_horns.showcase.symphony.Conducting.Move;
import com.radaeli.create_horns.showcase.symphony.MovementCamera;
import com.radaeli.create_horns.showcase.symphony.MovementCamera.Kind;
import com.radaeli.create_horns.showcase.symphony.MovementCamera.Shot;
import com.radaeli.create_horns.showcase.symphony.MovementClip;
import com.radaeli.create_horns.showcase.symphony.MovementHall;
import com.radaeli.create_horns.showcase.symphony.MovementScore;
import com.radaeli.create_horns.showcase.symphony.MovementScore.Horn;
import com.radaeli.create_horns.showcase.symphony.MovementScore.Note;

import static org.junit.jupiter.api.Assertions.*;

class MovementClipTest {
    private static final int RECORDED_NOTE = 12;
    private static final MovementScore SCORE = MovementClip.score();
    private static final Conducting CONDUCTING = Conducting.load("fifth_symphony_conducting");
    private static final Place PLACE = MovementHall.PLACE;
    private static final List<BlockPos> SEATS = MovementHall.seats(PLACE.origin(), SCORE.horns());

    @Test
    @DisplayName("Every horn is tuned to the key of the score")
    void hornsPlayTheScore() {
        assertEquals(126, SCORE.horns().size());
        assertEquals(13, SCORE.horns().stream().map(horn -> horn.definition().id()).distinct().count());
        for (Horn horn : SCORE.horns()) {
            if (horn.definition().audioMode() == AudioMode.ONESHOT) continue; // a bell has the notes of its recordings
            assertEquals(horn.midi(), horn.definition().rootKey() + horn.note() - RECORDED_NOTE, horn.toString());
        }
    }

    @Test
    @DisplayName("No horn starts a note before it lets go of the one before")
    void notesDoNotOverlap() {
        int[] free = new int[SCORE.horns().size()];
        int before = 0;
        for (Note note : SCORE.notes()) {
            assertTrue(note.start() >= before, "In order");
            assertTrue(note.start() == 0 || note.start() > free[note.horn()], note.toString());
            assertTrue(note.ticks() > 0 && note.start() + note.ticks() <= SCORE.ticks(), note.toString());
            free[note.horn()] = note.start() + note.ticks();
            before = note.start();
        }
    }

    @Test
    @DisplayName("Every horn has a place of its own in the hall")
    void hornsHaveRoom() {
        Set<BlockPos> taken = new HashSet<>();
        for (int i = 0; i < SEATS.size(); i++) {
            assertTrue(taken.add(SEATS.get(i)), SCORE.horns().get(i).toString());
            assertTrue(taken.add(SEATS.get(i).south()), SCORE.horns().get(i).toString());
        }
    }

    @Test
    @DisplayName("The camera stays in the hall, in one chunk section for each shot, and keeps the conductor in most of them")
    void camera() {
        Take take = MovementClip.CLIP.take(PLACE.origin());
        List<Shot> shots = new MovementCamera(SCORE, CONDUCTING, SEATS, PLACE.origin()).shots(-MovementClip.LEAD, take.length() - MovementClip.LEAD);
        int conductor = 0;
        for (int i = 0; i < shots.size(); i++) {
            Shot shot = shots.get(i);
            assertTrue(shot.to() - shot.from() >= 15, shot.toString());
            if (i > 0) assertEquals(shots.get(i - 1).to() + 1, shot.from());
            if (shot.kind() != Kind.HORNS && shot.kind() != Kind.WIDE) conductor += shot.to() - shot.from();
            long section = MovementCamera.section(shot.path().apply(0));
            for (int step = 0; step <= 20; step++) {
                Take.Pose pose = shot.path().apply(step / 20.0);
                Vec3 at = pose.eyes().subtract(Vec3.atLowerCornerOf(PLACE.origin()));
                assertEquals(section, MovementCamera.section(pose), shot + " at " + at);
                assertTrue(Math.abs(at.x - 0.5) < 16 && at.y > 1.2 && at.z < 44 && at.z > 4, shot + " at " + at);
            }
        }
        assertTrue(conductor > take.length() / 2, "The conductor is on the screen for " + conductor + " ticks");
    }

    @Test
    @DisplayName("The hand is at its lowest on every beat, and moves without jumps")
    void baton() {
        Map<String, Vec3> kinds = MovementHall.kinds(SEATS, SCORE.horns());
        Baton baton = new Baton(CONDUCTING, MovementHall.podium().add(0, 1.35, 0), kinds::get);
        double before = baton.at(-60).right().raise();
        assertTrue(before < 10, "The arms hang before the music");
        for (double time = -60; time < SCORE.ticks() + 80; time += 0.25) {
            double raise = baton.at(time).right().raise();
            assertTrue(Math.abs(raise - before) < 24, "Jumps from " + before + " to " + raise + " at " + time);
            before = raise;
        }
        for (int i = 1; i < CONDUCTING.gestures().size() - 1; i++) {
            Gesture beat = CONDUCTING.gestures().get(i);
            if (beat.move() != Move.BEAT || CONDUCTING.gestures().get(i - 1).move() != Move.BEAT) continue;
            double low = baton.at(beat.tick()).right().raise();
            assertTrue(low < baton.at(beat.tick() - 3).right().raise(), "Comes down to " + beat);
        }
        assertTrue(baton.at(SCORE.ticks() + 70).right().raise() < 10, "The arms hang after the music");
    }
}
