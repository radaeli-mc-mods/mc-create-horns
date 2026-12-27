package com.radaeli.create_horns.showcase.clip;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Supplier;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import com.mojang.blaze3d.platform.InputConstants;

import com.radaeli.create_horns.api.HornDefinition;
import com.radaeli.create_horns.api.HornTrigger;
import com.radaeli.create_horns.api.HornsApi;
import com.radaeli.create_horns.content.HornBlockEntity;
import com.radaeli.create_horns.registry.HornDefinitions;
import com.radaeli.create_horns.registry.ModBlocks;
import com.radaeli.create_horns.tuning.BlastStyle;
import com.radaeli.create_horns.tuning.HornTuning;
import com.radaeli.create_horns.tuning.HornTuning.Mood;

import static com.radaeli.create_horns.showcase.clip.TuningScreenMouse.note;

/** The shots of videos/ROTEIRO-0.3.0.md without vehicles, except those of scene 6, which the first showcase already had. */
public final class Clips {
    /** Quiet time before anything happens, to cut on. */
    private static final int LEAD = 20;

    public static final Clip TUNING_SCREEN = new Clip("tuning_screen", "Scale and Train chord on the tuning screen", 4,
            (level, origin) -> ClipStage.horn(level, HornDefinitions.DIESEL_TRAIN_HORN, origin.above(3), Direction.SOUTH),
            Clips::tuningScreen);
    public static final Clip TUNING_CLIPBOARD = new Clip("tuning_clipboard", "Tuning copied with the Clipboard", 4,
            (level, origin) -> {
                ClipStage.horn(level, HornDefinitions.DIESEL_TRAIN_HORN, origin.offset(-2, 3, 0), Direction.SOUTH)
                        .setTuning(new HornTuning(Mood.TRAIN, HornTuning.OCTAVE, BlastStyle.NORMAL));
                ClipStage.horn(level, HornDefinitions.TRUCK_AIRHORN, origin.offset(2, 3, 0), Direction.SOUTH);
            }, Clips::tuningClipboard);
    public static final Clip BLAST_SHORT = blast(BlastStyle.SHORT, 90, take -> {
        pull(take, LEAD, 15);
        pull(take, LEAD + 25, 0);
    });
    public static final Clip BLAST_NORMAL = blast(BlastStyle.NORMAL, 140, take -> {
        pull(take, LEAD, 15);
        pull(take, LEAD + 60, 0);
    });
    public static final Clip BLAST_EXPRESSIVE = blast(BlastStyle.EXPRESSIVE, 190, take -> {
        int tick = sweep(take, LEAD, 0, 15);
        tick = sweep(take, tick + 10, 15, 5);
        tick = sweep(take, tick + 4, 5, 15);
        sweep(take, tick + 10, 15, 0);
    });
    public static final Clip BIKE_BELL_OUTRO = new Clip("bike_bell_outro", "Bike Bell rung in hand", 9,
            (level, origin) -> {}, Clips::bikeBell);
    /** One for each loader of 1.20.1. */
    public static final Clip PORT_FORGE = port("port_forge", "Minecraft 1.20.1 on Forge", HornDefinitions.SUBMARINE_KLAXON,
            new Vec3(0.50, 0.54, 0.46), 2.65, -37, -23, 16);
    public static final Clip PORT_FABRIC = port("port_fabric", "Minecraft 1.20.1 on Fabric", HornDefinitions.BRASS_BUGLE,
            new Vec3(0.50, 0.48, 0.52), 2.45, -53, -39, 14);

    /** Each has a stage of its own, by its place here. */
    public static final List<Clip> ALL = List.of(TUNING_SCREEN, TUNING_CLIPBOARD, BLAST_SHORT, BLAST_NORMAL, BLAST_EXPRESSIVE,
            BIKE_BELL_OUTRO, PORT_FORGE, PORT_FABRIC);

    private static final BlockPos POST = new BlockPos(0, 2, 2);

    private Clips() {}

    public static Optional<Clip> byId(List<Clip> clips, String id) {
        return clips.stream().filter(clip -> clip.id().equals(id)).findFirst();
    }

    // --- scene 4 ---

    private static void tuningScreen(Take take) {
        Vec3 horn = take.point(0.5, 3.48, 0.5);
        take.hud(Take.Hud.HAND).fov(66).guiScale(3).hotbar(AllItems.WRENCH.asStack());
        take.orbit(0, horn, 2.95, -38, 18);
        Take.Pose aim = take.pose(0);
        take.camera(LEAD + 6, aim.eyes(), aim.yaw(), aim.pitch());
        // The screen opens over the middle of the picture, so the camera looks down and leaves the horn above it
        take.camera(LEAD + 20, aim.eyes(), aim.yaw(), aim.pitch() + 22);
        take.cue(LEAD + 4, mc -> press(mc.options.keyUse));

        int tick = LEAD + 24;
        for (int step : new int[] {0, 2, 4, 5, 7, 9}) {
            click(take, tick, tick == LEAD + 24 ? 12 : 5, () -> note(Mood.SINGLE, HornTuning.OCTAVE + step));
            tick += 7;
        }
        int chord = tick + 10;
        click(take, chord, 14, () -> note(Mood.TRAIN, HornTuning.OCTAVE));
        int close = chord + 50;
        click(take, close, 12, TuningScreenMouse::done);
        take.camera(close + 2, aim.eyes(), aim.yaw(), aim.pitch() + 22);
        take.camera(close + 14, aim.eyes(), aim.yaw(), aim.pitch());
        take.lasts(close + 34);
    }

    /** The mouse gets there right before it clicks. */
    private static void click(Take take, int tick, int travel, Supplier<Take.Point> target) {
        take.mouse(tick - travel, tick - 1, target);
        take.cue(tick, mc -> TuningScreenMouse.click(target.get()));
    }

    private static void tuningClipboard(Take take) {
        Vec3 eyes = take.point(0.5, 4.1, 4.0);
        Vec3 from = take.point(-1.5, 3.5, 0.5), to = take.point(2.5, 3.5, 0.5);
        take.hud(Take.Hud.HAND).fov(45).guiScale(2).hotbar(AllBlocks.CLIPBOARD.asStack(), ItemStack.EMPTY);
        take.camera(0, eyes, from).camera(LEAD + 20, eyes, from).camera(LEAD + 36, eyes, to);
        take.cue(LEAD + 4, mc -> press(mc.options.keyUse)); // copies
        take.cue(LEAD + 46, mc -> press(mc.options.keyAttack)); // pastes
        take.cue(LEAD + 66, mc -> mc.player.getInventory().selected = 1);
        take.cue(LEAD + 76, mc -> press(mc.options.keyUse)); // with an empty hand, plays the second horn
        take.lasts(LEAD + 146);
    }

    // --- scene 5 ---

    private static Clip blast(BlastStyle style, int length, Consumer<Take> lever) {
        String name = style.name().toLowerCase(Locale.ROOT);
        return new Clip("blast_" + name, "Steam whistle, " + name + " blast", 5, (level, origin) -> {
            BlockPos post = origin.offset(0, 2, 2);
            level.setBlock(post.below(), Blocks.QUARTZ_PILLAR.defaultBlockState(), Block.UPDATE_ALL);
            level.setBlock(post, Blocks.SMOOTH_QUARTZ.defaultBlockState(), Block.UPDATE_ALL);
            ClipStage.horn(level, HornDefinitions.STEAM_CHIME_WHISTLE, post.above(), Direction.UP)
                    .setTuning(new HornTuning(Mood.SINGLE, HornTuning.OCTAVE, style));
            ClipStage.lever(level, post, Direction.SOUTH);
        }, take -> {
            // The same picture in the three styles, so that only the lever and the sound change
            take.orbit(0, take.point(0.5, 3.1, 2.7), 3.4, 28, 8).fov(60).lasts(length);
            lever.accept(take);
        });
    }

    private static void pull(Take take, int tick, int strength) {
        BlockPos post = take.at(POST.getX(), POST.getY(), POST.getZ());
        take.server(tick, (level, player) -> ClipStage.pull(level, post, Direction.SOUTH, strength));
    }

    /** One strength every two ticks. Returns the tick of the last one. */
    private static int sweep(Take take, int tick, int from, int to) {
        int step = Integer.signum(to - from);
        for (int strength = from + step; strength != to + step; strength += step) {
            tick += 2;
            pull(take, tick, strength);
        }
        return tick;
    }

    // --- scene 7 ---

    private static Clip port(String id, String title, HornDefinition horn, Vec3 middle, double distance, double from, double to,
                             double elevation) {
        return new Clip(id, title, 7, (level, origin) -> ClipStage.horn(level, horn, origin.above(3), Direction.SOUTH), take -> {
            BlockPos pos = take.at(0, 3, 0);
            int length = LEAD + 30 + horn.endTicks() + 25;
            Vec3 target = Vec3.atLowerCornerOf(pos).add(middle);
            take.orbit(0, target, distance, from, elevation).orbit(length, target, distance, to, elevation);
            take.server(LEAD, (level, player) -> hold(level, pos));
            take.server(LEAD + 30, (level, player) -> {
                if (level.getBlockEntity(pos) instanceof HornBlockEntity be) HornsApi.release(level, be.source(), false);
            });
            take.lasts(length);
        });
    }

    private static void hold(ServerLevel level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof HornBlockEntity be && be.definition() != null) {
            HornsApi.start(level, be.source(), Vec3.atCenterOf(pos), be.definition().id(), be.noteIndex(), HornTrigger.HELD);
        }
    }

    // --- scene 9 ---

    private static void bikeBell(Take take) {
        take.facingPlayer().fov(30).hotbar(new ItemStack(ModBlocks.get(HornDefinitions.BIKE_BELL)));
        take.camera(0, take.point(0.5, 1 + 1.62, 3.5), 0, 0);
        take.cue(LEAD, mc -> {
            hold(mc.options.keyUse, true);
            press(mc.options.keyUse);
        });
        take.cue(LEAD + 3, mc -> hold(mc.options.keyUse, false)); // one ring
        take.lasts(LEAD + 60);
    }

    // --- keys ---

    private static InputConstants.Key key(KeyMapping mapping) {
        return InputConstants.getKey(mapping.saveString());
    }

    static void press(KeyMapping mapping) {
        KeyMapping.click(key(mapping));
    }

    static void hold(KeyMapping mapping, boolean down) {
        KeyMapping.set(key(mapping), down);
    }
}
