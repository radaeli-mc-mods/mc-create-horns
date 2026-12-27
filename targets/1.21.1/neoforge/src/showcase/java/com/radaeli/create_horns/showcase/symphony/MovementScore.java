package com.radaeli.create_horns.showcase.symphony;

import java.util.List;

import net.minecraft.resources.ResourceLocation;

import com.radaeli.create_horns.api.HornDefinition;
import com.radaeli.create_horns.api.HornRegistry;
import com.radaeli.create_horns.tuning.BlastStyle;
import com.radaeli.create_horns.tuning.HornTuning;
import com.radaeli.create_horns.tuning.HornTuning.Mood;

/**
 * The whole first movement of Beethoven's Fifth, read from a file.
 *
 * @param ticks from the first note until the last one is let go
 * @param notes in the order they start
 */
public record MovementScore(int ticks, List<Horn> horns, List<Note> notes) {
    /**
     * @param note index of the note of the horn
     * @param midi the key it sounds, to check the note against the horn
     */
    public record Horn(HornDefinition definition, int note, int midi) {
        public HornTuning tuning() {
            return new HornTuning(Mood.SINGLE, note, BlastStyle.NORMAL);
        }
    }

    /** @param horn index in {@link #horns()} */
    public record Note(int start, int horn, int ticks) {}

    public static MovementScore load() {
        ScoreFile file = new ScoreFile("fifth_symphony");
        return new MovementScore(file.number("ticks"),
                file.list("horns", horn -> new Horn(HornRegistry.get(ResourceLocation.fromNamespaceAndPath("create_horns", horn.get(0).getAsString())),
                        horn.get(1).getAsInt(), horn.get(2).getAsInt())),
                file.list("notes", note -> new Note(note.get(0).getAsInt(), note.get(1).getAsInt(), note.get(2).getAsInt())));
    }
}
