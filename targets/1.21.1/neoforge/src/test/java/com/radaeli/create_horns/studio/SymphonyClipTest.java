package com.radaeli.create_horns.studio;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.radaeli.create_horns.showcase.clip.Place;
import com.radaeli.create_horns.showcase.clip.Take;
import com.radaeli.create_horns.showcase.symphony.SymphonyClip;
import com.radaeli.create_horns.showcase.symphony.SymphonyHall;
import com.radaeli.create_horns.showcase.symphony.SymphonyScore;
import com.radaeli.create_horns.showcase.symphony.SymphonyScore.Part;
import com.radaeli.create_horns.tuning.BlastStyle;

import static org.junit.jupiter.api.Assertions.*;

class SymphonyClipTest {
    private static final int RECORDED_NOTE = 12;

    @Test
    @DisplayName("Every horn is tuned to the key of the score")
    void hornsPlayTheScore() {
        assertEquals(14, SymphonyScore.PARTS.size());
        for (Part part : SymphonyScore.PARTS) {
            assertEquals(part.midi(), part.horn().rootKey() + part.note() - RECORDED_NOTE, part.toString());
            assertEquals(part.note() + (part.style() == BlastStyle.NORMAL ? 125 : 0), part.tuning().encode(), part.toString());
        }
    }

    @Test
    @DisplayName("The melody is G G G E flat, F F F D, and the last note ends where the score says")
    void melody() {
        List<Integer> melody = SymphonyScore.PARTS.stream().filter(part -> part.horn().id().getPath().equals("klaxon_horn"))
                .flatMap(part -> java.util.Arrays.stream(part.starts()).mapToObj(start -> new int[] {start, part.midi()}))
                .sorted(java.util.Comparator.comparingInt(note -> note[0])).map(note -> note[1]).toList();
        assertEquals(List.of(55, 55, 55, 51, 53, 53, 53, 50), melody);
        int end = SymphonyScore.PARTS.stream().mapToInt(part -> part.starts()[part.starts().length - 1] + part.ticks()).max().orElseThrow();
        assertEquals(SymphonyScore.LAST_RELEASE, end);
    }

    @Test
    @DisplayName("Every horn has a place of its own in the hall, and the clip fits its time")
    void hornsHaveRoom() {
        Place place = SymphonyHall.PLACE;
        Set<BlockPos> taken = new HashSet<>();
        for (Part part : SymphonyScore.PARTS) {
            assertTrue(taken.add(SymphonyHall.post(place.origin(), part)), part.toString());
            assertTrue(taken.add(SymphonyHall.horn(place.origin(), part)), part.toString());
        }
        Take take = SymphonyClip.CLIP.take(place.origin());
        assertTrue(take.length() >= 100, "At least five seconds");
        for (Take.Cue cue : take.cues()) assertTrue(cue.tick() >= 0 && cue.tick() < take.length());
    }
}
