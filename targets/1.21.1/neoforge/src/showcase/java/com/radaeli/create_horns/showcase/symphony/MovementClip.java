package com.radaeli.create_horns.showcase.symphony;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Consumer;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

import com.radaeli.create_horns.showcase.clip.Clip;
import com.radaeli.create_horns.showcase.clip.Take;
import com.radaeli.create_horns.showcase.symphony.MovementScore.Horn;
import com.radaeli.create_horns.showcase.symphony.MovementScore.Note;

/** 126 horns of 13 kinds play the whole first movement of Beethoven's Fifth, and the player conducts them, between a {@link Prelude} and a {@link Finale}. */
public final class MovementClip {
    /** Ticks of the clip before the first note. */
    public static final int LEAD = Prelude.LEAD;
    /** Shorter, and the picture would miss the lamp. The next blast of a horn comes at least one tick later. */
    private static final int SHORTEST_LIGHT = 2;

    public static final Clip CLIP = new Clip("fifth_symphony_movement", "The whole first movement of Beethoven's Fifth", 11,
            MovementHall.PLACE, (level, origin) -> MovementHall.placeHorns(level, origin, score().horns()), MovementClip::direct);

    /** The podium stays empty, for a picture of the hall that gets a title over it. */
    private static final boolean EMPTY = Boolean.getBoolean("create_horns_showcase.empty");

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
        int length = LEAD + music.ticks() + Finale.LENGTH;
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
        BlockPos sour = seats.get(MovementHall.outOfTune(music, seats));
        Baton baton = new Baton(conducting, podium.add(0, Conductor.SHOULDERS, 0), kinds::get);
        Prelude prelude = new Prelude(baton, podium, MovementHall.tuner(sour));
        int end = LEAD + music.ticks();
        Finale finale = new Finale(baton, podium, music.ticks());
        if (!EMPTY) take.cue(0, mc -> Conductor.enter(mc, time -> time < end ? prelude.at(time) : finale.at(time - end)));
        prelude(take, prelude, music, seats);
        for (int step : new int[] {Finale.TURN + 5, Finale.TURN + 14}) step(take, end + step, podium);
        take.server(end + Finale.FACES, (level, player) -> Audience.look(level, podium.add(0, 1.5, 0)));
        new MovementCamera(music, conducting, seats, origin).film(take, LEAD, length);
    }

    /** The start that fails because of one horn, and its tuning. */
    private static void prelude(Take take, Prelude prelude, MovementScore music, List<BlockPos> seats) {
        int out = MovementHall.outOfTune(music, seats);
        Horn horn = music.horns().get(out);
        BlockPos seat = seats.get(out);
        take.server(0, (level, player) -> MovementHall.retune(level, horn, seat, -2));
        for (Note note : music.notes()) {
            if (note.start() > Prelude.SOUR - Prelude.FALSE_NOTE) break;
            if (note.horn() != out) blast(take, Prelude.FALSE_NOTE + note.start(), note.ticks(), music.horns().get(note.horn()), seats.get(note.horn()));
        }
        blast(take, Prelude.SOUR, Prelude.SOUR_END - Prelude.SOUR, horn, seat);
        take.server(Prelude.STARE, (level, player) -> Audience.look(level, seat.getCenter()));
        for (int i = 0; i < Prelude.CHOICES.size(); i++) {
            int choice = Prelude.CHOICES.get(i), steps = steps(i);
            take.server(choice, (level, player) -> MovementHall.retune(level, horn, seat, steps));
            blast(take, choice, Prelude.BLASTS.get(i), horn, seat);
        }
        for (int step : prelude.footsteps()) {
            step(take, step, prelude.at(step).feet());
        }
        take.server(LEAD - 40, (level, player) -> Audience.look(level, MovementHall.podium().add(0, 1.5, 0)));
    }

    /** From the note of the score to the one of a choice of the {@link Prelude}: the last one is right. */
    static int steps(int choice) {
        return choice + 1 - Prelude.CHOICES.size();
    }

    private static void step(Take take, int tick, Vec3 feet) {
        take.cue(tick, mc -> mc.level.playLocalSound(feet.x, feet.y, feet.z, SoundEvents.WOOD_STEP, SoundSource.PLAYERS, 0.25F, 1, false));
    }

    private static void blast(Take take, int tick, int ticks, Horn horn, BlockPos seat) {
        take.server(tick, (level, player) -> {
            MovementHall.blow(level, horn, seat);
            MovementHall.light(level, horn, seat, true);
        });
        take.server(tick + ticks, (level, player) -> MovementHall.letGo(level, seat));
        take.server(tick + Math.max(SHORTEST_LIGHT, ticks), (level, player) -> MovementHall.light(level, horn, seat, false));
    }
}
