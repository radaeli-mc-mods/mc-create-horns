package com.radaeli.create_horns.showcase.symphony;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.simibubi.create.AllBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.phys.Vec3;

import com.radaeli.create_horns.api.AudioMode;
import com.radaeli.create_horns.api.HornMultiblock;
import com.radaeli.create_horns.api.HornTrigger;
import com.radaeli.create_horns.api.HornsApi;
import com.radaeli.create_horns.content.HornBlockEntity;
import com.radaeli.create_horns.showcase.StudioBuilder;
import com.radaeli.create_horns.showcase.clip.ClipStage;
import com.radaeli.create_horns.showcase.clip.Place;
import com.radaeli.create_horns.showcase.symphony.MovementScore.Horn;
import com.radaeli.create_horns.tuning.HornTuning;

/**
 * The stage of {@link MovementClip}: the hall of the short clip, larger, with a horn for every note of the movement. Each
 * kind of horn sits together, from its lowest note on the left to the highest on the right, and lights a lamp while it sounds.
 */
public final class MovementHall {
    private static final int STEP_HALF = 10, STEP_FRONT = 10, STEPS = 6;
    private static final int LOW_DECK = 2 * STEPS + 1, LOW_DECK_FRONT = STEP_FRONT - STEPS, HIGH_DECK = LOW_DECK + 2, HIGH_DECK_FRONT = 1;
    private static final Map<String, Double> VOLUMES = Map.ofEntries(Map.entry("klaxon_horn", 0.72), Map.entry("scooter_beep", 0.52),
            Map.entry("brass_bugle", 0.5), Map.entry("car_dual_horn", 0.45), Map.entry("submarine_klaxon", 0.45),
            Map.entry("ocean_liner_whistle", 0.45), Map.entry("truck_airhorn", 0.42), Map.entry("british_whistle", 0.42),
            Map.entry("ship_foghorn", 0.4), Map.entry("diesel_train_horn", 0.4), Map.entry("bike_bell", 0.35),
            Map.entry("airship_tyfon", 0.34), Map.entry("steam_chime_whistle", 0.28));
    /** So that all of them together stay under the limit of the sound card. */
    private static final double TOGETHER = 0.85;

    private static final ConcertHall.Size SIZE = new ConcertHall.Size(18, 46, 10, 12, 13);

    /** Where the conductor stands: the middle of a chunk section, so that the camera may go all around without leaving it. */
    static final int PODIUM = 16;

    public static final Place PLACE = ConcertHall.place(new BlockPos(8, 144, -792), SIZE, MovementHall::steps);

    /** Some notes of a kind of horn, by their order from the lowest one. */
    private record Group(String horn, int from, int to) {
        Group(String horn) {
            this(horn, 0, Integer.MAX_VALUE);
        }
    }

    /** From the front to the back. The last two are the decks of the big horns. */
    private static final List<List<Group>> ROWS = List.of(
            List.of(new Group("scooter_beep", 0, 12), new Group("bike_bell")),
            List.of(new Group("scooter_beep", 12, 24), new Group("car_dual_horn")),
            List.of(new Group("brass_bugle", 0, 12), new Group("steam_chime_whistle")),
            List.of(new Group("brass_bugle", 12, 23), new Group("british_whistle")),
            List.of(new Group("klaxon_horn"), new Group("submarine_klaxon")),
            List.of(new Group("truck_airhorn"), new Group("diesel_train_horn"), new Group("ocean_liner_whistle")),
            List.of(new Group("ship_foghorn")),
            List.of(new Group("airship_tyfon")));

    private MovementHall() {}

    private static void steps(ConcertHall hall) {
        for (int step = STEPS; step >= 1; step--) hall.step(STEP_HALF, 2 * step, STEP_FRONT + 1 - step);
        deck(hall, LOW_DECK, LOW_DECK_FRONT);
        deck(hall, HIGH_DECK, HIGH_DECK_FRONT);
        hall.podium(PODIUM);
        for (int side : new int[] {-1, 1}) {
            for (int step = 1; step <= STEPS; step++) hall.put(side * STEP_HALF, 2 * step + 1, STEP_FRONT + 1 - step, ConcertHall.candles(1 + step % 4));
            hall.put(side * (STEP_HALF - 1), LOW_DECK + 1, LOW_DECK_FRONT, ConcertHall.candles(4));
            hall.put(side * (STEP_HALF - 1), HIGH_DECK + 1, HIGH_DECK_FRONT, ConcertHall.candles(3));
        }
    }

    private static void deck(ConcertHall hall, int y, int front) {
        hall.box(-STEP_HALF, y - 1, -5, STEP_HALF, y, front, ConcertHall.WOOD);
        hall.box(-STEP_HALF, y, front, STEP_HALF, y, front, AllBlocks.BRASS_CASING.getDefaultState());
    }

    /** Where each horn of the score is, in the same order. */
    public static List<BlockPos> seats(BlockPos origin, List<Horn> horns) {
        BlockPos[] seats = new BlockPos[horns.size()];
        for (int row = 0; row < ROWS.size(); row++) {
            List<Integer> line = new ArrayList<>();
            for (Group group : ROWS.get(row)) {
                if (!line.isEmpty()) line.add(-1);
                List<Integer> kind = new ArrayList<>();
                for (int i = 0; i < horns.size(); i++) if (horns.get(i).definition().id().getPath().equals(group.horn)) kind.add(i);
                kind.sort((a, b) -> horns.get(a).note() - horns.get(b).note());
                line.addAll(kind.subList(Math.min(group.from, kind.size()), Math.min(group.to, kind.size())));
            }
            for (int i = 0; i < line.size(); i++) {
                if (line.get(i) >= 0) seats[line.get(i)] = seat(origin, row, i - line.size() / 2);
            }
        }
        return List.of(seats);
    }

    public static List<BlockPos> chairs() {
        return ConcertHall.chairs(PLACE.origin(), SIZE);
    }

    /** The feet of the conductor. */
    public static Vec3 podium() {
        return ConcertHall.conductor(PLACE.origin(), PODIUM);
    }

    /** The horn that the prelude tunes: on the lowest row, and one of those that play the first note. */
    public static int outOfTune(MovementScore score, List<BlockPos> seats) {
        return score.notes().stream().filter(note -> note.start() == 0).mapToInt(MovementScore.Note::horn)
                .filter(horn -> seats.get(horn).getY() == PLACE.origin().getY() + 2).findFirst().orElseThrow();
    }

    /** On the floor in front of a horn of the lowest row, close enough for the Wrench. */
    public static Vec3 tuner(BlockPos seat) {
        return new Vec3(seat.getX() + 0.5, seat.getY() - 1, seat.getZ() + 1.7);
    }

    /** The middle of each kind of horn. */
    public static Map<String, Vec3> kinds(List<BlockPos> seats, List<Horn> horns) {
        Map<String, List<Vec3>> all = new HashMap<>();
        for (int i = 0; i < seats.size(); i++) {
            all.computeIfAbsent(horns.get(i).definition().id().getPath(), k -> new ArrayList<>()).add(seats.get(i).getCenter());
        }
        Map<String, Vec3> middles = new HashMap<>();
        all.forEach((kind, places) -> middles.put(kind, places.stream().reduce(Vec3.ZERO, Vec3::add).scale(1.0 / places.size())));
        return middles;
    }

    private static BlockPos seat(BlockPos origin, int row, int x) {
        if (row < STEPS) return origin.offset(x, 2 * (row + 1), STEP_FRONT + 1 - row);
        return row == STEPS ? origin.offset(x, LOW_DECK + 1, LOW_DECK_FRONT - 1) : origin.offset(x, HIGH_DECK + 1, HIGH_DECK_FRONT - 1);
    }

    private static boolean big(Horn horn) {
        return horn.definition().multiblock() == HornMultiblock.TWO_BLOCK;
    }

    static void placeHorns(ServerLevel level, BlockPos origin, List<Horn> horns) {
        List<BlockPos> seats = seats(origin, horns);
        for (int i = 0; i < seats.size(); i++) {
            Horn horn = horns.get(i);
            BlockPos seat = seats.get(i);
            light(level, horn, seat, false);
            // Nobody sees this light, only the horn in it
            level.setBlock(seat.relative(Direction.SOUTH, big(horn) ? 2 : 1), Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 11), ClipStage.QUIET);
            StudioBuilder.placeHornBlock(level, horn.definition().id(), seat, Direction.SOUTH);
            if (level.getBlockEntity(seat) instanceof HornBlockEntity be) be.setTuning(horn.tuning());
        }
        Audience.enter(level, ConcertHall.chairs(origin, SIZE), podium());
        Map<String, Double> volumes = new HashMap<>(VOLUMES);
        volumes.replaceAll((horn, volume) -> volume * TOGETHER);
        HornMix.borrow(volumes);
    }

    /** The lamps of a horn: under both blocks of a big one, and in the step under the velvet of the others. */
    static void light(ServerLevel level, Horn horn, BlockPos seat, boolean on) {
        var lamp = Blocks.REDSTONE_LAMP.defaultBlockState().setValue(RedstoneLampBlock.LIT, on);
        if (!big(horn)) {
            level.setBlock(seat.offset(0, -1, -1), lamp, ClipStage.QUIET);
            return;
        }
        level.setBlock(seat.below(), lamp, ClipStage.QUIET);
        level.setBlock(seat.offset(0, -1, 1), lamp, ClipStage.QUIET);
    }

    /**
     * Straight to the horn. Redstone cannot play the movement: a signal of less than five ticks counts as a push of a
     * button, and the horn answers it with a longer blast.
     */
    static void blow(ServerLevel level, Horn horn, BlockPos seat) {
        if (!(level.getBlockEntity(seat) instanceof HornBlockEntity be)) return;
        HornTrigger trigger = horn.definition().audioMode() == AudioMode.ONESHOT ? HornTrigger.CLICK : HornTrigger.HELD;
        HornsApi.start(level, be.source(), seat.getCenter(), horn.definition().id(), be.noteIndex(), trigger, true);
    }

    /** Steps below or above its note of the score. */
    static void retune(ServerLevel level, Horn horn, BlockPos seat, int steps) {
        HornTuning tuning = horn.tuning();
        if (level.getBlockEntity(seat) instanceof HornBlockEntity be) be.setTuning(new HornTuning(tuning.mood(), tuning.note() + steps, tuning.style()));
    }

    static void letGo(ServerLevel level, BlockPos seat) {
        if (level.getBlockEntity(seat) instanceof HornBlockEntity be) HornsApi.release(level, be.source(), false);
    }
}
