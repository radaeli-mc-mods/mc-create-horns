package com.radaeli.create_horns.showcase;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import com.radaeli.create_horns.api.AudioMode;
import com.radaeli.create_horns.api.HornDefinition;
import com.radaeli.create_horns.api.HornRegistry;
import com.radaeli.create_horns.api.HornSource;
import com.radaeli.create_horns.api.HornTrigger;
import com.radaeli.create_horns.api.HornsApi;
import com.radaeli.create_horns.content.HornBlockEntity;
import com.radaeli.create_horns.showcase.clip.Clip;
import com.radaeli.create_horns.showcase.clip.ClipCommand;
import com.radaeli.create_horns.showcase.clip.Clips;
import com.radaeli.create_horns.showcase.symphony.HornMix;
import com.radaeli.create_horns.showcase.symphony.MovementClip;
import com.radaeli.create_horns.showcase.symphony.PreludeScreenClip;
import com.radaeli.create_horns.showcase.symphony.SymphonyClip;
import com.radaeli.create_horns.tuning.BlastStyle;
import com.radaeli.create_horns.tuning.HornTuning;

/**
 * Authoritative server-side showcase director: registers {@code /showcase}, builds the studio,
 * orchestrates all 16 scenes with exact audio/animation synchronization, and drives client camera states.
 */
public final class ShowcaseServerController {
    private static final int BLACK_CUT_TICKS = 20; // 1.0s clean black cut between scenes
    private static final int DEFAULT_COUNTDOWN_SECONDS = 3;

    /** The clips of the 0.3.0 video on this version of the game, in the order of its script. */
    public static final List<Clip> RELEASE_CLIPS = List.of(Clips.TUNING_SCREEN, Clips.TUNING_CLIPBOARD,
            Clips.BLAST_SHORT, Clips.BLAST_NORMAL, Clips.BLAST_EXPRESSIVE, Clips.BIKE_BELL_OUTRO, SymphonyClip.CLIP, MovementClip.CLIP,
            PreludeScreenClip.CLIP);
    /** Scene 6 of the same script: the new takes of three scenes of the first video. */
    private static final int REMADE_SCENE = 6;
    public static final List<String> REMADE_SCENE_IDS = List.of("t2_klaxon_horn", "t3_diesel_train_horn", "t4_ship_foghorn");

    private static SuggestionProvider<CommandSourceStack> sceneSuggestions(List<ShowcaseScenes.Scene> scenes) {
        return (ctx, builder) -> SharedSuggestionProvider.suggest(
                scenes.stream().map(ShowcaseScenes.Scene::id), builder);
    }

    static boolean running() {
        return activeRun != null;
    }

    private static int release(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        int number = IntegerArgumentType.getInteger(ctx, "scene");
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        if (number == REMADE_SCENE) {
            ClipCommand.stop();
            startSequence(player, REMADE_SCENE_IDS.stream().map(id -> ShowcaseScenes.byId(id).orElseThrow()).toList(), 2);
            return REMADE_SCENE_IDS.size();
        }
        return playClips(ctx, player, RELEASE_CLIPS.stream().filter(clip -> clip.scene() == number).toList());
    }

    private static int playClips(CommandContext<CommandSourceStack> ctx, ServerPlayer player, List<Clip> clips) {
        if (activeRun != null) stopActive(player, false);
        return ClipCommand.play(ctx, clips);
    }

    private static ActiveRun activeRun;

    private ShowcaseServerController() {}

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        registerCommands(event.getDispatcher());
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (activeRun != null) {
            activeRun.tick();
        }
    }

    /** The world may close in the middle of the clip. */
    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        HornMix.giveBack();
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        activeRun = null;
    }

    public static void handleClientCommand(ServerPlayer player, int action) {
        if (action == ShowcaseNetwork.CMD_TOGGLE_START_STOP) {
            if (activeRun != null) {
                stopActive(player, true);
            } else {
                startSequence(player, ShowcaseScenes.SCENES, DEFAULT_COUNTDOWN_SECONDS);
            }
        }
    }

    /** What a Wrench scene plays, one after the other: a low and a high note, then the chords. */
    private static final List<HornTuning> WRENCH_TUNINGS = List.of(
            new HornTuning(HornTuning.Mood.SINGLE, 7, BlastStyle.NORMAL), new HornTuning(HornTuning.Mood.SINGLE, 17, BlastStyle.NORMAL),
            new HornTuning(HornTuning.Mood.HAPPY, 12, BlastStyle.NORMAL), new HornTuning(HornTuning.Mood.TRAIN, 12, BlastStyle.NORMAL));

    private static void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
        registerShowcaseCommand(dispatcher, "showcase", ShowcaseScenes.SCENES, "[Showcase]");
        registerShowcaseCommand(dispatcher, "showcase_short", ShowcaseScenes.SHORT_SCENES, "[Showcase Short]");
    }

    private static void registerShowcaseCommand(CommandDispatcher<CommandSourceStack> dispatcher,
                                                String literal,
                                                List<ShowcaseScenes.Scene> scenes,
                                                String tag) {
        SuggestionProvider<CommandSourceStack> suggestions = sceneSuggestions(scenes);
        dispatcher.register(Commands.literal(literal)
                .requires(src -> src.hasPermission(2))
                .then(Commands.literal("compare")
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            if (activeRun != null) stopActive(player, false);
                            ComparisonSite.build(player.serverLevel());
                            ComparisonSite.visit(player);
                            ctx.getSource().sendSuccess(() -> Component.literal(tag
                                    + " All " + HornRegistry.all().size() + " horns in catalog order. Wall above, UP below."
                                    + " Ship and Airship use horizontal shelves."), false);
                            return 1;
                        }))
                .then(Commands.literal("tuning")
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            if (activeRun != null) stopActive(player, false);
                            TuningSite.build(player.serverLevel());
                            TuningSite.visit(player);
                            ctx.getSource().sendSuccess(() -> Component.literal(tag
                                    + " All " + HornRegistry.all().size() + " horns, each with an analog lever."
                                    + " Point a Wrench at a horn and hold right-click to tune it."), false);
                            return 1;
                        }))
                .then(Commands.literal("build")
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            StudioBuilder.buildStudio(player.serverLevel());
                            teleportOverview(player);
                            ctx.getSource().sendSuccess(() -> Component.literal(
                                    tag + " White quartz studio built (12 bays + 150m range runway at Y=" + ShowcaseScenes.ORIGIN_Y
                                            + "). Press F8 or run /" + literal + " start to record!"), false);
                            return 1;
                        }))
                .then(Commands.literal("start")
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            startSequence(player, scenes, DEFAULT_COUNTDOWN_SECONDS);
                            return 1;
                        })
                        .then(Commands.argument("countdownSeconds", IntegerArgumentType.integer(0, 15))
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    int countdown = IntegerArgumentType.getInteger(ctx, "countdownSeconds");
                                    startSequence(player, scenes, countdown);
                                    return 1;
                                })))
                .then(Commands.literal("play")
                        .then(Commands.argument("sceneId", StringArgumentType.word())
                                .suggests((ctx, builder) -> {
                                    RELEASE_CLIPS.forEach(clip -> {
                                        if (clip.id().startsWith(builder.getRemainingLowerCase())) builder.suggest(clip.id());
                                    });
                                    return suggestions.getSuggestions(ctx, builder);
                                })
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    String id = StringArgumentType.getString(ctx, "sceneId");
                                    Optional<Clip> clip = Clips.byId(RELEASE_CLIPS, id);
                                    if (clip.isPresent()) return playClips(ctx, player, List.of(clip.get()));
                                    ClipCommand.stop();
                                    Optional<ShowcaseScenes.Scene> scene = ShowcaseScenes.byId(scenes, id);
                                    if (scene.isEmpty()) {
                                        ctx.getSource().sendFailure(Component.literal(tag + " Unknown scene: " + id));
                                        return 0;
                                    }
                                    startSequence(player, List.of(scene.get()), 2);
                                    return 1;
                                })))
                .then(Commands.literal("release")
                        .then(Commands.argument("scene", IntegerArgumentType.integer(4, 11))
                                .executes(ShowcaseServerController::release)))
                .then(Commands.literal("preview")
                        .then(Commands.argument("sceneId", StringArgumentType.word())
                                .suggests(suggestions)
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    String id = StringArgumentType.getString(ctx, "sceneId");
                                    Optional<ShowcaseScenes.Scene> scene = ShowcaseScenes.byId(scenes, id);
                                    if (scene.isEmpty()) {
                                        ctx.getSource().sendFailure(Component.literal(tag + " Unknown scene: " + id));
                                        return 0;
                                    }
                                    startPreview(player, scene.get());
                                    return 1;
                                })))
                .then(Commands.literal("stop")
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            ClipCommand.stop();
                            stopActive(player, true);
                            return 1;
                        }))
                .then(Commands.literal("list")
                        .executes(ctx -> {
                            StringBuilder sb = new StringBuilder(tag + " " + scenes.size() + " scenes:\n");
                            for (int i = 0; i < scenes.size(); i++) {
                                ShowcaseScenes.Scene s = scenes.get(i);
                                sb.append(String.format("  %02d. %s (%s)%n", i + 1, s.id(), s.displayName()));
                            }
                            ctx.getSource().sendSuccess(() -> Component.literal(sb.toString().trim()), false);
                            for (Clip clip : RELEASE_CLIPS) ctx.getSource().sendSuccess(() -> ClipCommand.describe(clip), false);
                            return 1;
                        })));
    }

    private static void ensureStudioReady(ServerLevel level) {
        // Check if main studio, logo pedestal, and grounded range plaza/horns exist; if not, build automatically
        BlockPos first = ShowcaseScenes.BIKE_BELL.hornPos();
        BlockPos last = ShowcaseScenes.SUBMARINE_KLAXON.hornPos();
        BlockPos logo = ShowcaseScenes.LOGO_SHIP_FOGHORN.hornPos();
        int ry = ShowcaseScenes.rangeY(level);
        boolean firstOk = level.getBlockState(first).is(BuiltInRegistries.BLOCK.get(ShowcaseScenes.BIKE_BELL.hornId()));
        boolean lastOk = level.getBlockState(last).is(BuiltInRegistries.BLOCK.get(ShowcaseScenes.SUBMARINE_KLAXON.hornId()));
        boolean logoOk = level.getBlockState(logo).is(BuiltInRegistries.BLOCK.get(ShowcaseScenes.LOGO_SHIP_FOGHORN.hornId()))
                && level.getBlockState(new BlockPos(ShowcaseScenes.LOGO_SHIP_FOGHORN.centerX(),
                        ShowcaseScenes.LOGO_SHIP_FOGHORN.centerY() + 5,
                        ShowcaseScenes.LOGO_SHIP_FOGHORN.centerZ() - 6)).isAir();
        boolean rangeT2Ok = level.getBlockState(ShowcaseScenes.rangeT2Pos(ry)).is(BuiltInRegistries.BLOCK.get(ShowcaseScenes.RANGE_T2_ID));
        boolean rangeT4Ok = level.getBlockState(ShowcaseScenes.rangeT4Pos(ry)).is(BuiltInRegistries.BLOCK.get(ShowcaseScenes.RANGE_T4_ID));
        boolean rangeWingOk = level.getBlockState(new BlockPos(ShowcaseScenes.RANGE_X - 130, ry, ShowcaseScenes.RANGE_Z + 40))
                .is(net.minecraft.world.level.block.Blocks.SMOOTH_QUARTZ);
        boolean rangeTallWallOk = level.getBlockState(new BlockPos(ShowcaseScenes.RANGE_X, ry + 35, ShowcaseScenes.RANGE_Z - 6))
                .is(net.minecraft.world.level.block.Blocks.SMOOTH_QUARTZ);
        if (!firstOk || !lastOk || !logoOk) {
            StudioBuilder.buildStudio(level);
        } else if (!rangeT2Ok || !rangeT4Ok || !rangeWingOk || !rangeTallWallOk) {
            StudioBuilder.configureEnvironment(level);
            StudioBuilder.buildRangeBay(level);
        } else {
            StudioBuilder.configureEnvironment(level);
        }
    }

    private static void teleportOverview(ServerPlayer player) {
        double x = ShowcaseScenes.ORIGIN_X + ShowcaseScenes.BAY_SPACING;
        double y = ShowcaseScenes.ORIGIN_Y + 14;
        double z = ShowcaseScenes.ORIGIN_Z + ShowcaseScenes.BAY_SPACING * 4.2;
        player.setGameMode(GameType.CREATIVE);
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
        player.teleportTo(player.serverLevel(), x, y, z, 180.0f, 18.0f);
    }

    private static void startSequence(ServerPlayer player, List<ShowcaseScenes.Scene> scenes, int countdownSeconds) {
        if (activeRun != null) {
            stopActive(player, false);
        }
        ensureStudioReady(player.serverLevel());
        activeRun = new ActiveRun(player, new ArrayList<>(scenes), countdownSeconds, false);
        activeRun.begin();
    }

    private static void startPreview(ServerPlayer player, ShowcaseScenes.Scene scene) {
        if (activeRun != null) {
            stopActive(player, false);
        }
        ensureStudioReady(player.serverLevel());
        activeRun = new ActiveRun(player, List.of(scene), 0, true);
        activeRun.begin();
    }

    private static void stopActive(ServerPlayer player, boolean notify) {
        if (activeRun != null) {
            activeRun.abort(notify);
            activeRun = null;
        } else {
            PacketDistributor.sendToPlayer(player, ShowcaseNetwork.ShowcaseStatePayload.idle());
            if (notify) {
                player.sendSystemMessage(Component.literal("[Showcase] Stopped."));
            }
        }
    }

    // --- State Machine ---

    private enum Phase {
        COUNTDOWN,
        BLACK_CUT_BEFORE_SCENE,
        LEAD_IN,
        ACTION_TRIGGER,
        ACTION_HOLDING,
        ACTION_WAIT_IDLE,
        ACTION_GAP,
        SETTLE,
        SKY_OUTRO,
        FINAL_BLACK_CUT,
        PREVIEW
    }

    private static final class ActiveRun {
        private final ServerPlayer player;
        private final ServerLevel level;
        private final List<ShowcaseScenes.Scene> scenes;
        private final int initialCountdownSeconds;
        private final boolean previewOnly;

        private final GameType savedGameMode;
        private final ItemStack savedMainHand;
        private final int savedSelectedSlot;

        private int sceneIndex = 0;
        private Phase phase;
        private int phaseTicks;
        private int actionStep;
        private int totalActionSteps;
        private final List<HornSource> activeHornSources = new ArrayList<>();

        ActiveRun(ServerPlayer player, List<ShowcaseScenes.Scene> scenes, int countdownSeconds, boolean previewOnly) {
            this.player = player;
            this.level = player.serverLevel();
            this.scenes = scenes;
            this.initialCountdownSeconds = Math.max(0, countdownSeconds);
            this.previewOnly = previewOnly;
            this.savedGameMode = player.gameMode.getGameModeForPlayer();
            this.savedSelectedSlot = player.getInventory().selected;
            this.savedMainHand = player.getMainHandItem().copy();
        }

        void begin() {
            if (previewOnly) {
                ShowcaseScenes.Scene scene = scenes.get(0);
                preparePlayerForScene(scene, true);
                phase = Phase.PREVIEW;
                phaseTicks = 0;
                PacketDistributor.sendToPlayer(player, ShowcaseNetwork.ShowcaseStatePayload.forScene(
                        ShowcaseNetwork.MODE_PREVIEW, scene, scene.resolveTargetWorld(level), 100));
                player.sendSystemMessage(Component.literal("[Showcase] Previewing " + scene.id()
                        + " (9:16 guides active). Run /showcase stop or press F8 to exit."));
                return;
            }

            if (initialCountdownSeconds > 0) {
                phase = Phase.COUNTDOWN;
                phaseTicks = initialCountdownSeconds * 20;
                sendCountdown(initialCountdownSeconds);
            } else {
                enterBlackCutForScene(0);
            }
        }

        void tick() {
            if (!player.isAlive() || player.hasDisconnected()) {
                activeRun = null;
                return;
            }
            if (phase == Phase.PREVIEW) {
                return;
            }

            switch (phase) {
                case COUNTDOWN -> {
                    phaseTicks--;
                    if (phaseTicks <= 0) {
                        enterBlackCutForScene(0);
                    } else if (phaseTicks % 20 == 0) {
                        sendCountdown(phaseTicks / 20);
                    }
                }
                case BLACK_CUT_BEFORE_SCENE -> {
                    phaseTicks--;
                    if (phaseTicks <= 0) {
                        startCurrentScene();
                    }
                }
                case LEAD_IN -> {
                    phaseTicks--;
                    ShowcaseScenes.SkyBookend sky = ShowcaseScenes.skyFor(currentScene());
                    if (sky != null && sky.hasIntro() && phaseTicks == currentScene().leadInTicks()) {
                        // The camera has landed from the sky intro: freeze the studio clock again.
                        setDaylightCycle(false);
                    }
                    if (phaseTicks <= 0) {
                        enterAction();
                    }
                }
                case ACTION_TRIGGER -> tickActionTrigger();
                case ACTION_HOLDING -> {
                    phaseTicks--;
                    if (phaseTicks <= 0) {
                        for (HornSource src : activeHornSources) {
                            HornsApi.release(level, src, false);
                        }
                        phase = Phase.ACTION_WAIT_IDLE;
                        phaseTicks = 0;
                    }
                }
                case ACTION_WAIT_IDLE -> {
                    phaseTicks++;
                    boolean stillActive = false;
                    for (HornSource src : activeHornSources) {
                        if (HornsApi.isActive(level, src)) {
                            stillActive = true;
                            break;
                        }
                    }
                    // Wait at least 3 ticks so start registers, and cap at 200 ticks as safety guard
                    if (phaseTicks >= 3 && (!stillActive || phaseTicks >= 200)) {
                        actionStep++;
                        ShowcaseScenes.Scene scene = currentScene();
                        ShowcaseScenes.SkyBookend sky = ShowcaseScenes.skyFor(scene);
                        if (sky != null && sky.hasOutro() && actionStep >= sky.outroAfterStep()) {
                            // Short beat after the last tone, then crane up to the sky and hold it (scene ends there).
                            phase = Phase.SKY_OUTRO;
                            int outroDelay = scene.isWrench() ? scene.holdOrGapTicks() : scene.settleTicks();
                            phaseTicks = outroDelay + sky.outroMoveTicks() + sky.outroHoldTicks();
                        } else if (actionStep < totalActionSteps) {
                            phase = Phase.ACTION_GAP;
                            phaseTicks = scene.holdOrGapTicks();
                        } else {
                            phase = Phase.SETTLE;
                            phaseTicks = scene.settleTicks();
                        }
                    }
                }
                case ACTION_GAP -> {
                    phaseTicks--;
                    if (phaseTicks <= 0) {
                        phase = Phase.ACTION_TRIGGER;
                        phaseTicks = 0;
                    }
                }
                case SETTLE -> {
                    phaseTicks--;
                    if (phaseTicks <= 0) {
                        advanceToNextScene();
                    }
                }
                case SKY_OUTRO -> {
                    ShowcaseScenes.SkyBookend sky = ShowcaseScenes.skyFor(currentScene());
                    if (sky != null && phaseTicks == sky.outroMoveTicks() + sky.outroHoldTicks()) {
                        setDaylightCycle(true);
                        PacketDistributor.sendToPlayer(player,
                                new ShowcaseNetwork.ShowcaseSkyOutroPayload(sky.outroMoveTicks()));
                    }
                    phaseTicks--;
                    if (phaseTicks <= 0) {
                        advanceToNextScene();
                    }
                }
                case FINAL_BLACK_CUT -> {
                    phaseTicks--;
                    if (phaseTicks <= 0) {
                        finishCleanly();
                    }
                }
                case PREVIEW -> {}
            }
        }

        private void advanceToNextScene() {
            if (sceneIndex + 1 < scenes.size()) {
                enterBlackCutForScene(sceneIndex + 1);
            } else {
                enterFinalBlackCut();
            }
        }

        /** doDaylightCycle runs only while the sky bookends are on screen (moving clouds); black cuts reset it. */
        private void setDaylightCycle(boolean enabled) {
            level.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(enabled, level.getServer());
        }

        private ShowcaseScenes.Scene currentScene() {
            return scenes.get(sceneIndex);
        }

        private void sendCountdown(int secondsLeft) {
            player.displayClientMessage(Component.literal("Showcase recording starts in " + secondsLeft + "..."), true);
            PacketDistributor.sendToPlayer(player, ShowcaseNetwork.ShowcaseStatePayload.countdown(secondsLeft));
        }

        private void enterBlackCutForScene(int nextIndex) {
            stopActiveHornIfAny();
            sceneIndex = nextIndex;
            ShowcaseScenes.Scene scene = currentScene();
            StudioBuilder.configureEnvironment(level);
            resetHornNoteForScene(scene);
            preparePlayerForScene(scene, false);

            phase = Phase.BLACK_CUT_BEFORE_SCENE;
            // Give the isolated range runway (320 blocks west) an extra second behind black so chunks mesh cleanly
            phaseTicks = scene.action() == ShowcaseScenes.ActionType.DUAL_RANGE_PULLBACK
                    ? BLACK_CUT_TICKS * 2
                    : BLACK_CUT_TICKS;
            PacketDistributor.sendToPlayer(player, ShowcaseNetwork.ShowcaseStatePayload.forScene(
                    ShowcaseNetwork.MODE_BLACK_CUT, scene, scene.resolveTargetWorld(level), estimateSceneTicks(scene)));
        }

        private void startCurrentScene() {
            ShowcaseScenes.Scene scene = currentScene();
            int mode = scene.isWrench() ? ShowcaseNetwork.MODE_WRENCH : ShowcaseNetwork.MODE_CINEMA;
            int estimated = estimateSceneTicks(scene);
            PacketDistributor.sendToPlayer(player, ShowcaseNetwork.ShowcaseStatePayload.forScene(
                    mode, scene, scene.resolveTargetWorld(level), estimated));
            phase = Phase.LEAD_IN;
            phaseTicks = scene.leadInTicks();
            ShowcaseScenes.SkyBookend sky = ShowcaseScenes.skyFor(scene);
            if (sky != null && sky.hasIntro()) {
                // Opens locked on the sky (clouds moving), then cranes down before the usual lead-in.
                phaseTicks += sky.introTotalTicks();
                setDaylightCycle(true);
            }
            actionStep = 0;
        }

        private void enterAction() {
            ShowcaseScenes.Scene scene = currentScene();
            HornDefinition def = HornRegistry.get(scene.bay().hornId());
            totalActionSteps = switch (scene.action()) {
                case REPEAT_THREE -> 3;
                case REPEAT_TWO -> 2;
                case CONTINUOUS_5S, CONTINUOUS_MIN, DUAL_RANGE_PULLBACK, BUTTON_PULSE_ONCE -> 1;
                case WRENCH_CYCLE -> WRENCH_TUNINGS.size();
            };
            actionStep = 0;
            phase = Phase.ACTION_TRIGGER;
            phaseTicks = 0;
        }

        private void tickActionTrigger() {
            ShowcaseScenes.Scene scene = currentScene();
            BlockPos pos = scene.resolveHornPos(level);
            if (!(level.getBlockEntity(pos) instanceof HornBlockEntity be)) {
                phase = Phase.SETTLE;
                phaseTicks = scene.settleTicks();
                return;
            }
            HornDefinition def = be.definition();
            if (def == null) {
                phase = Phase.SETTLE;
                phaseTicks = scene.settleTicks();
                return;
            }
            activeHornSources.clear();
            HornSource primarySource = be.source();
            activeHornSources.add(primarySource);
            Vec3 center = Vec3.atCenterOf(be.controllerPos());

            switch (scene.action()) {
                case REPEAT_THREE, REPEAT_TWO -> {
                    HornsApi.start(level, primarySource, center, def.id(), be.noteIndex(), HornTrigger.CLICK);
                    phase = Phase.ACTION_WAIT_IDLE;
                    phaseTicks = 0;
                }
                case CONTINUOUS_5S, BUTTON_PULSE_ONCE -> {
                    HornsApi.start(level, primarySource, center, def.id(), be.noteIndex(), HornTrigger.HELD);
                    phase = Phase.ACTION_HOLDING;
                    phaseTicks = scene.holdOrGapTicks(); // 100 ticks = 5.0s, or 20 ticks = stone button pulse
                }
                case CONTINUOUS_MIN -> {
                    HornsApi.start(level, primarySource, center, def.id(), be.noteIndex(), HornTrigger.HELD);
                    phase = Phase.ACTION_HOLDING;
                    phaseTicks = def.audioMode() == AudioMode.ONESHOT
                            ? def.oneshotTicks()
                            : def.startTicks() + def.minSustainTicks();
                }
                case DUAL_RANGE_PULLBACK -> {
                    HornsApi.start(level, primarySource, center, def.id(), be.noteIndex(), HornTrigger.HELD);
                    BlockPos secPos = scene.resolveSecondaryHornPos(level);
                    if (secPos != null && level.getBlockEntity(secPos) instanceof HornBlockEntity secBe) {
                        HornDefinition secDef = secBe.definition();
                        if (secDef != null) {
                            HornSource secSource = secBe.source();
                            activeHornSources.add(secSource);
                            HornsApi.start(level, secSource, Vec3.atCenterOf(secBe.controllerPos()),
                                    secDef.id(), secBe.noteIndex(), HornTrigger.HELD);
                        }
                    }
                    phase = Phase.ACTION_HOLDING;
                    phaseTicks = scene.holdOrGapTicks();
                }
                case WRENCH_CYCLE -> {
                    be.setTuning(WRENCH_TUNINGS.get(actionStep));
                    be.click(player);
                    PacketDistributor.sendToPlayer(player,
                            new ShowcaseNetwork.ShowcaseWrenchSwingPayload(center.x, center.y, center.z));
                    phase = Phase.ACTION_WAIT_IDLE;
                    phaseTicks = 0;
                }
            }
        }

        private void enterFinalBlackCut() {
            stopActiveHornIfAny();
            phase = Phase.FINAL_BLACK_CUT;
            phaseTicks = BLACK_CUT_TICKS;
            ShowcaseScenes.Scene last = currentScene();
            PacketDistributor.sendToPlayer(player, ShowcaseNetwork.ShowcaseStatePayload.forScene(
                    ShowcaseNetwork.MODE_BLACK_CUT, last, last.resolveTargetWorld(level), 1));
        }

        private void finishCleanly() {
            restorePlayer();
            PacketDistributor.sendToPlayer(player, ShowcaseNetwork.ShowcaseStatePayload.idle());
            player.sendSystemMessage(Component.literal(
                    "[Showcase] Recording sequence complete (" + scenes.size() + " scenes). Timestamps saved to runs/client/showcase/timestamps.txt"));
            activeRun = null;
        }

        void abort(boolean notify) {
            stopActiveHornIfAny();
            setDaylightCycle(false);
            restorePlayer();
            PacketDistributor.sendToPlayer(player, ShowcaseNetwork.ShowcaseStatePayload.idle());
            if (notify) {
                player.sendSystemMessage(Component.literal("[Showcase] Aborted and restored player state."));
            }
        }

        private void preparePlayerForScene(ShowcaseScenes.Scene scene, boolean preview) {
            boolean needWrenchHand = scene.isWrench();
            GameType targetMode = needWrenchHand ? GameType.CREATIVE : GameType.SPECTATOR;
            if (player.gameMode.getGameModeForPlayer() != targetMode) {
                player.setGameMode(targetMode);
            }
            player.getAbilities().mayfly = true;
            player.getAbilities().flying = true;
            player.onUpdateAbilities();

            if (needWrenchHand) {
                Item wrenchItem = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("create", "wrench"));
                if (wrenchItem != Items.AIR) {
                    player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(wrenchItem));
                }
            }

            Vec3 target = scene.resolveTargetWorld(level);
            Vec3 camPos = scene.resolveStartCameraPos(level);
            float[] angles = lookAngles(camPos, target);
            double footY = camPos.y - player.getEyeHeight();
            player.setDeltaMovement(Vec3.ZERO);
            player.teleportTo(level, camPos.x, footY, camPos.z, angles[0], angles[1]);
        }

        private void restorePlayer() {
            player.getInventory().selected = savedSelectedSlot;
            player.setItemInHand(InteractionHand.MAIN_HAND, savedMainHand);
            if (player.gameMode.getGameModeForPlayer() != savedGameMode) {
                player.setGameMode(savedGameMode);
            }
            if (savedGameMode == GameType.CREATIVE || savedGameMode == GameType.SPECTATOR) {
                player.getAbilities().flying = true;
                player.onUpdateAbilities();
            }
        }

        private void stopActiveHornIfAny() {
            for (HornSource src : activeHornSources) {
                HornsApi.stop(level, src);
            }
            activeHornSources.clear();
        }

        private void resetHornNoteForScene(ShowcaseScenes.Scene scene) {
            resetSingleHornNote(scene.resolveHornPos(level), scene.bay().hornId(), scene.bay().facing());
            BlockPos secPos = scene.resolveSecondaryHornPos(level);
            if (secPos != null && scene.secondaryHornId() != null) {
                resetSingleHornNote(secPos, scene.secondaryHornId(), net.minecraft.core.Direction.SOUTH);
            }
        }

        private void resetSingleHornNote(BlockPos pos, ResourceLocation hornId, net.minecraft.core.Direction facing) {
            HornBlockEntity be = level.getBlockEntity(pos) instanceof HornBlockEntity existing ? existing : null;
            if (be == null) {
                StudioBuilder.placeHornBlock(level, hornId, pos, facing);
                if (!(level.getBlockEntity(pos) instanceof HornBlockEntity placed)) return;
                be = placed;
            }
            HornDefinition def = be.definition();
            if (def == null) return;
            CompoundTag tag = new CompoundTag();
            def.saveNote(tag, def.defaultNote());
            tag.putBoolean("Powered", false);
            be.loadWithComponents(tag, level.registryAccess());
            be.setChanged();
            level.sendBlockUpdated(pos, be.getBlockState(), be.getBlockState(), Block.UPDATE_CLIENTS);
        }

        private static int estimateSceneTicks(ShowcaseScenes.Scene scene) {
            HornDefinition def = HornRegistry.get(scene.bay().hornId());
            if (def == null) return 140;
            int actionTicks = switch (scene.action()) {
                case REPEAT_THREE -> {
                    int single = def.audioMode() == AudioMode.ONESHOT
                            ? def.oneshotTicks()
                            : def.startTicks() + def.minSustainTicks() + def.endTicks();
                    yield single * 3 + scene.holdOrGapTicks() * 2;
                }
                case REPEAT_TWO -> {
                    int single = def.audioMode() == AudioMode.ONESHOT
                            ? def.oneshotTicks()
                            : def.startTicks() + def.minSustainTicks() + def.endTicks();
                    yield single * 2 + scene.holdOrGapTicks();
                }
                case CONTINUOUS_5S, DUAL_RANGE_PULLBACK, BUTTON_PULSE_ONCE -> scene.holdOrGapTicks() + def.endTicks();
                case CONTINUOUS_MIN -> def.audioMode() == AudioMode.ONESHOT
                        ? def.oneshotTicks()
                        : def.startTicks() + def.minSustainTicks() + def.endTicks();
                case WRENCH_CYCLE -> {
                    int clip = def.audioMode() == AudioMode.ONESHOT
                            ? def.oneshotTicks()
                            : def.startTicks() + def.minSustainTicks() + def.endTicks();
                    yield clip * WRENCH_TUNINGS.size() + scene.holdOrGapTicks() * (WRENCH_TUNINGS.size() - 1);
                }
            };
            return scene.leadInTicks() + actionTicks + scene.settleTicks();
        }

        private static float[] lookAngles(Vec3 from, Vec3 to) {
            double dx = to.x - from.x;
            double dy = to.y - from.y;
            double dz = to.z - from.z;
            double horiz = Math.sqrt(dx * dx + dz * dz);
            float yaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
            float pitch = (float) (-Math.toDegrees(Math.atan2(dy, horiz)));
            return new float[]{yaw, pitch};
        }
    }
}
