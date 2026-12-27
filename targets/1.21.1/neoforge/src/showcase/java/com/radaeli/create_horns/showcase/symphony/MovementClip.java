package com.radaeli.create_horns.showcase.symphony;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Consumer;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

import com.radaeli.create_horns.showcase.clip.Clip;
import com.radaeli.create_horns.showcase.clip.Take;
import com.radaeli.create_horns.showcase.symphony.MovementScore.Horn;
import com.radaeli.create_horns.showcase.symphony.MovementScore.Note;

/** 126 horns of 13 kinds play the whole first movement of Beethoven's Fifth, and the player conducts them. */
public final class MovementClip {
    /** Ticks of the clip before the first note. */
    public static final int LEAD = 50;
    /** For the last chord to fade. */
    private static final int TAIL = 90;
    /** Shorter, and the picture would miss the lamp. The next blast of a horn comes at least one tick later. */
    private static final int SHORTEST_LIGHT = 2;

    public static final Clip CLIP = new Clip("fifth_symphony_movement", "The whole first movement of Beethoven's Fifth", 11,
            MovementHall.PLACE, (level, origin) -> MovementHall.placeHorns(level, origin, score().horns()), MovementClip::direct);

    private static MovementScore score;

    private MovementClip() {}

    /** Read when it is first needed. */
    public static synchronized MovementScore score() {
        if (score == null) score = MovementScore.load();
        return score;
    }

    private static void direct(Take take) {
        MovementScore music = score();
        BlockPos origin = MovementHall.PLACE.origin();
        List<BlockPos> seats = MovementHall.seats(origin, music.horns());
        int length = LEAD + music.ticks() + TAIL;
        take.ghost().chunks(5).lasts(length);
        take.server(0, (level, player) -> SymphonyHall.sweep(level, MovementHall.PLACE));
        Audience.watch(take);

        // All that happens on a tick in one go, and what ends before what starts
        TreeMap<Integer, Consumer<ServerLevel>> ends = new TreeMap<>(), starts = new TreeMap<>();
        for (Note note : music.notes()) {
            Horn horn = music.horns().get(note.horn());
            BlockPos seat = seats.get(note.horn());
            starts.merge(note.start(), level -> {
                MovementHall.blow(level, horn, seat);
                MovementHall.light(level, horn, seat, true);
            }, Consumer::andThen);
            ends.merge(note.start() + note.ticks(), level -> MovementHall.letGo(level, seat), Consumer::andThen);
            ends.merge(note.start() + Math.max(SHORTEST_LIGHT, note.ticks()), level -> MovementHall.light(level, horn, seat, false), Consumer::andThen);
        }
        ends.forEach((tick, action) -> take.server(LEAD + tick, (level, player) -> action.accept(level)));
        starts.forEach((tick, action) -> take.server(LEAD + tick, (level, player) -> action.accept(level)));
        Conducting conducting = Conducting.load("fifth_symphony_conducting");
        Vec3 podium = MovementHall.podium();
        Map<String, Vec3> kinds = MovementHall.kinds(seats, music.horns());
        take.cue(0, mc -> Conductor.enter(mc, podium, conducting, LEAD, kinds::get));
        new MovementCamera(music, conducting, seats, origin).film(take, LEAD, length);
    }
}
