package com.radaeli.create_horns.showcase.tuning;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.IntUnaryOperator;

import org.jetbrains.annotations.Nullable;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import com.radaeli.create_horns.api.AudioMode;
import com.radaeli.create_horns.api.HornDefinition;
import com.radaeli.create_horns.api.HornRegistry;
import com.radaeli.create_horns.showcase.tuning.BellTuning.Mood;

/**
 * {@code /showcase bells}: the recorded and the synthesized bell side by side, playing the same notes, chords and
 * lengths one after the other. The lamp under a bell is lit while it is its turn.
 */
public final class BellComparison {
    private static final BlockPos ORIGIN = new BlockPos(0, 180, -96);
    private static final BlockPos[] BELLS = {ORIGIN.offset(2, 2, 2), ORIGIN.offset(6, 2, 2)};
    private static final String[] SIDES = {"recorded", "synthesized"};
    private static final int FULL = 15;
    private static final int PAUSE_TICKS = 14;
    private static final int TITLE_TICKS = 40;
    /** Before the first step: the stage is new, and its chunks may still be loading. */
    private static final int START_TICKS = 100;
    private static final String KEY = "create_horns_showcase.bells.";
    private static final SimpleCommandExceptionType NO_LOOP =
            new SimpleCommandExceptionType(Component.translatable(KEY + "unknown_horn"));

    private static @Nullable Run run;

    private BellComparison() {}

    /** What both bells play in turn. {@code signal} gives the redstone strength at each tick of {@code ticks}. */
    record Step(String part, String title, BellTuning tuning, BlastLength length, int ticks, IntUnaryOperator signal) {
        private static Step held(String part, String title, Mood mood, int steps, int ticks) {
            return new Step(part, title, new BellTuning(mood, BellTuning.OCTAVE + steps), BlastLength.NORMAL, ticks, t -> FULL);
        }
    }

    static List<Step> script() {
        List<Step> steps = new ArrayList<>();
        for (int note : new int[]{0, -5, -12, 5, 12}) steps.add(Step.held("notes", "note", Mood.SINGLE, note, 40));
        for (Mood mood : List.of(Mood.HAPPY, Mood.DARK, Mood.TENSE, Mood.TRAIN)) steps.add(Step.held("chords", "chord", mood, 0, 50));
        steps.add(Step.held("chords", "chord", Mood.TRAIN, -7, 50));
        steps.add(Step.held("chords", "chord", Mood.HAPPY, 7, 50));
        BellTuning plain = BellTuning.DEFAULT;
        steps.add(new Step("timing", "tap", plain, BlastLength.SHORT, 4, t -> FULL));
        // three toots: a new one starts each time the signal rises
        steps.add(new Step("timing", "taps", plain, BlastLength.SHORT, 32, t -> t % 12 < 6 ? FULL : 0));
        steps.add(new Step("timing", "low_tap", new BellTuning(Mood.SINGLE, 0), BlastLength.SHORT, 4, t -> FULL));
        steps.add(Step.held("timing", "long", Mood.SINGLE, 0, 160));
        steps.add(new Step("timing", "swell", plain, BlastLength.EXPRESSIVE, 100, t -> 8 - (int) Math.round(7 * Math.cos(4 * Math.PI * t / 100))));
        return steps;
    }

    private static final class Run {
        private final UUID player;
        private final ServerLevel level;
        private final HornDefinition horn;
        private final List<Step> script = script();
        private int step;
        private int side;
        /** Ticks into the current turn; negative while a title is being read. */
        private int tick = -START_TICKS;

        Run(ServerPlayer player, HornDefinition horn) {
            this.player = player.getUUID();
            this.level = player.serverLevel();
            this.horn = horn;
        }
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("showcase").requires(source -> source.hasPermission(2))
                .then(Commands.literal("bells")
                        .executes(ctx -> start(ctx.getSource(), "brass_bugle"))
                        .then(Commands.literal("stop").executes(ctx -> {
                            stop();
                            return 1;
                        }))
                        .then(Commands.argument("horn", StringArgumentType.word())
                                .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(HornRegistry.catalog().stream()
                                        .filter(BellComparison::playable).map(h -> h.id().getPath()), builder))
                                .executes(ctx -> start(ctx.getSource(), StringArgumentType.getString(ctx, "horn"))))));
    }

    private static boolean playable(HornDefinition horn) {
        return horn.audioMode() == AudioMode.THREE_PART;
    }

    private static int start(CommandSourceStack source, String name) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        HornDefinition horn = HornRegistry.catalog().stream().filter(h -> playable(h) && h.id().getPath().equals(name))
                .findFirst().orElseThrow(NO_LOOP::create);
        stop();
        build(player.serverLevel());
        player.teleportTo(player.serverLevel(), ORIGIN.getX() + 4.5, ORIGIN.getY() + 1, ORIGIN.getZ() + 6.5, 180, 5);
        run = new Run(player, horn);
        source.sendSuccess(() -> Component.translatable(KEY + "start", Component.translatable("block.create_horns." + name)), false);
        return 1;
    }

    private static void stop() {
        if (run == null) return;
        for (int i = 0; i < BELLS.length; i++) {
            if (run.level.getBlockEntity(BELLS[i]) instanceof TuningBellBlockEntity bell) bell.setPower(0);
            light(run.level, i, false);
        }
        run = null;
    }

    private static void build(ServerLevel level) {
        for (int x = 0; x <= 8; x++) {
            for (int z = 0; z <= 8; z++) set(level, ORIGIN.offset(x, 0, z), Blocks.SMOOTH_QUARTZ.defaultBlockState());
            for (int y = 1; y <= 4; y++) set(level, ORIGIN.offset(x, y, 0), Blocks.SMOOTH_QUARTZ.defaultBlockState());
        }
        Block[] blocks = {TuningBell.BLOCK.get(), TuningBell.SYNTH_BLOCK.get()};
        for (int i = 0; i < BELLS.length; i++) {
            light(level, i, false);
            set(level, BELLS[i], blocks[i].defaultBlockState());
            BlockPos sign = BELLS[i].below().south();
            set(level, sign, Blocks.BIRCH_WALL_SIGN.defaultBlockState().setValue(WallSignBlock.FACING, Direction.SOUTH));
            if (level.getBlockEntity(sign) instanceof SignBlockEntity be) {
                Component text = Component.translatable(KEY + SIDES[i]);
                be.updateText(t -> t.setMessage(1, text), true);
            }
        }
    }

    private static void light(ServerLevel level, int side, boolean lit) {
        set(level, BELLS[side].below(), Blocks.REDSTONE_LAMP.defaultBlockState().setValue(RedstoneLampBlock.LIT, lit));
    }

    private static void set(ServerLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state, Block.UPDATE_CLIENTS);
    }

    @SubscribeEvent
    public static void onTick(ServerTickEvent.Post event) {
        if (run == null) return;
        ServerPlayer player = event.getServer().getPlayerList().getPlayer(run.player);
        if (player == null || player.serverLevel() != run.level
                || !(run.level.getBlockEntity(BELLS[run.side]) instanceof TuningBellBlockEntity bell)) {
            stop();
            return;
        }
        Step step = run.script.get(run.step);
        if (run.tick == -TITLE_TICKS && run.side == 0) announce(player, step);
        if (run.tick % 10 == 0) player.displayClientMessage(status(step), true);
        if (run.tick == -10) {
            bell.setUp(run.horn, step.tuning(), step.length()); // ahead of the first tick, so clients know it by then
            light(run.level, run.side, true);
        }
        if (run.tick >= 0 && run.tick <= step.ticks()) bell.setPower(run.tick == step.ticks() ? 0 : step.signal().applyAsInt(run.tick));
        if (++run.tick <= step.ticks() + tail(step) + PAUSE_TICKS) return;
        light(run.level, run.side, false);
        run.tick = -10;
        if (run.side++ == 0) return;
        run.side = 0;
        run.tick = -TITLE_TICKS;
        if (++run.step < run.script.size()) return;
        player.sendSystemMessage(Component.translatable(KEY + "end"));
        stop();
    }

    /** Both bells wait for the slower ending, the recording's, which stretches with the note. */
    private static int tail(Step step) {
        float slowest = 2;
        for (float pitch : step.tuning().pitches()) slowest = Math.min(slowest, pitch);
        return Math.round(run.horn.endTicks() / slowest);
    }

    private static void announce(ServerPlayer player, Step step) {
        int index = run.step;
        if (index == 0 || !run.script.get(index - 1).part().equals(step.part())) {
            player.sendSystemMessage(Component.translatable(KEY + "part." + step.part()));
        }
        player.sendSystemMessage(Component.literal((index + 1) + "/" + run.script.size() + " ").append(title(step)));
    }

    private static Component title(Step step) {
        BellTuning tuning = step.tuning();
        return Component.translatable(KEY + "step." + step.title(), Component.translatable(tuning.mood().translationKey(false)), tuning.steps());
    }

    private static Component status(Step step) {
        return Component.translatable(KEY + "status", run.step + 1, run.script.size(), title(step), Component.translatable(KEY + SIDES[run.side]));
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        run = null;
    }
}
