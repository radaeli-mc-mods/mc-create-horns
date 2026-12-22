package com.radaeli.create_horns.showcase;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.jetbrains.annotations.Nullable;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.logging.LogUtils;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import org.slf4j.Logger;

import com.simibubi.create.Create;
import com.simibubi.create.content.contraptions.AssemblyException;
import com.simibubi.create.content.trains.entity.CarriageContraptionEntity;
import com.simibubi.create.content.trains.entity.Train;
import com.simibubi.create.content.trains.station.StationBlockEntity;

import com.radaeli.create_horns.api.HornSource;
import com.radaeli.create_horns.api.HornTrigger;
import com.radaeli.create_horns.api.HornsApi;
import com.radaeli.create_horns.api.PositionResolvers;
import com.radaeli.create_horns.compat.create.ContraptionHorns;
import com.radaeli.create_horns.config.HornsClientConfig;
import com.radaeli.create_horns.registry.HornDefinitions;

/**
 * Dev-only {@code /horns_bench <idle|1|100> <horn|player>}: a reproducible scene for profiler captures.
 *
 * <ul>
 *   <li>{@code horn}: the horns ride a train that shuttles past the player standing beside the track.</li>
 *   <li>{@code player}: the horns stand beside the track and the player rides the train past them.</li>
 *   <li>{@code idle}: 100 horns mounted on the train, all silent; with {@code player} the player rides among them.</li>
 * </ul>
 * The player is teleported once, before any horn sounds; all later movement is the train's.
 */
public final class BenchController {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String TRAIN_NAME = "horns_bench";

    private static final double CRUISE_SPEED = 0.6; // blocks per tick
    private static final double ACCELERATION = 0.02;
    /** The carriage turns around once its entity is this far from the middle of the track. */
    private static final double TURNAROUND = 70;

    private static final int CLEAR_TICKS = 20;
    private static final int STATION_TIMEOUT_TICKS = 200;
    private static final int ENTITY_TIMEOUT_TICKS = 200;
    private static final int SETTLE_TICKS = 40;

    private enum Stage { CLEARING, AWAIT_STATION, AWAIT_ENTITY, SETTLING, RUNNING, STOPPING }

    private static final class Run {
        final CommandSourceStack source;
        final ServerLevel level;
        final @Nullable UUID playerId;
        final boolean idle;
        final int horns;
        /** {@code true}: horns ride the train. {@code false}: the player rides past fixed horns. */
        final boolean hornsMove;

        /** Idle always measures horns mounted on the vehicle, whoever is moving. */
        boolean hornsOnTrain() {
            return idle || hornsMove;
        }

        final List<HornSource> started = new ArrayList<>();
        final List<BlockPos> trackside = new ArrayList<>();
        Stage stage = Stage.CLEARING;
        int ticks;
        @Nullable UUID trainId;
        double velocity;
        double heading = 1; // +Z
        double speedSign = 1;
        double lastZ = Double.NaN;

        Run(CommandSourceStack source, ServerLevel level, boolean idle, int horns, boolean hornsMove) {
            this.source = source;
            this.level = level;
            this.playerId = source.getPlayer() == null ? null : source.getPlayer().getUUID();
            this.idle = idle;
            this.horns = horns;
            this.hornsMove = hornsMove;
        }

        @Nullable ServerPlayer player() {
            return playerId == null ? null : level.getServer().getPlayerList().getPlayer(playerId);
        }

        void next(Stage next) {
            stage = next;
            ticks = 0;
        }
    }

    private static @Nullable Run run;

    private BenchController() {}

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("horns_bench")
                .requires(src -> src.hasPermission(2))
                .then(Commands.literal("stop").executes(ctx -> stop(ctx.getSource())));
        for (String load : List.of("idle", "1", "100")) {
            boolean idle = load.equals("idle");
            int horns = load.equals("1") ? 1 : 100;
            root.then(Commands.literal(load)
                    .then(Commands.literal("horn").executes(ctx -> start(ctx.getSource(), idle, horns, true)))
                    .then(Commands.literal("player").executes(ctx -> start(ctx.getSource(), idle, horns, false))));
        }
        event.getDispatcher().register(root);
    }

    private static int start(CommandSourceStack source, boolean idle, int horns, boolean hornsMove) {
        ServerLevel level = source.getServer().overworld();
        if (run != null) silence(run);
        dismount(source.getPlayer());
        BenchSite.forceChunks(level, true);
        run = new Run(source, level, idle, horns, hornsMove);

        removeTrains(level);
        report(source, "Building (" + (idle ? "idle, " : "") + "horns: " + horns + ", "
                + (hornsMove ? "horns moving" : "player moving") + "). Wait for \"Running\" before capturing.");
        return 1;
    }

    /** The one teleport of a run: beside the track, before anything moves or sounds. */
    private static void placePlayer(Run current) {
        ServerPlayer player = current.player();
        if (player == null) return;
        StudioBuilder.configureEnvironment(current.level);
        player.setGameMode(GameType.CREATIVE);
        player.getAbilities().flying = false;
        player.onUpdateAbilities();
        Vec3 spot = BenchSite.standingSpot();
        player.teleportTo(current.level, spot.x, spot.y, spot.z, -90.0f, 0.0f); // facing east, across the track
    }

    private static int stop(CommandSourceStack source) {
        ServerLevel level = source.getServer().overworld();
        if (run != null) silence(run);
        dismount(source.getPlayer());
        // Works without an active run too (for example after a restart): the site and train name are fixed.
        BenchSite.forceChunks(level, true);
        removeTrains(level);
        Run stopping = new Run(source, level, true, 0, false);
        stopping.next(Stage.STOPPING);
        run = stopping;
        report(source, "Stopping: horns silenced, removing the train and the site.");
        return 1;
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Pre event) {
        Run current = run;
        if (current == null) return;
        current.ticks++;
        try {
            tick(current);
        } catch (RuntimeException e) {
            LOGGER.error("horns_bench failed in stage {}", current.stage, e);
            fail(current, "Error in stage " + current.stage + ": " + e);
        }
    }

    private static void tick(Run current) {
        ServerLevel level = current.level;
        switch (current.stage) {
            case CLEARING -> {
                if (current.ticks < CLEAR_TICKS) return;
                BenchSite.clear(level);
                BenchSite.buildTrack(level);
                placePlayer(current); // only once there is a floor to stand on
                current.next(Stage.AWAIT_STATION);
            }
            case AWAIT_STATION -> {
                if (current.ticks < SETTLE_TICKS) return;
                if (!(level.getBlockEntity(BenchSite.stationPos()) instanceof StationBlockEntity station)
                        || station.getStation() == null) {
                    if (current.ticks > STATION_TIMEOUT_TICKS) fail(current, "The station never linked to the track.");
                    return;
                }
                assemble(current, station);
            }
            case AWAIT_ENTITY -> {
                if (carriage(current) == null) {
                    if (current.ticks > ENTITY_TIMEOUT_TICKS) fail(current, "The carriage entity never spawned.");
                    return;
                }
                if (!current.hornsOnTrain()) {
                    current.trackside.addAll(BenchSite.buildTracksideHorns(level, current.horns));
                }
                if (!current.hornsMove) mount(current);
                current.next(Stage.SETTLING);
            }
            case SETTLING -> {
                if (current.ticks < SETTLE_TICKS) return;
                int sounding = current.idle ? 0 : sound(current);
                current.next(Stage.RUNNING);
                announce(current, sounding);
            }
            case RUNNING -> {
                drive(current);
                // Restart anything that dropped out (carriage entity reload, /stopsound does not count).
                if (!current.idle && current.ticks % 20 == 0) sound(current);
            }
            case STOPPING -> {
                if (current.ticks < CLEAR_TICKS) return;
                BenchSite.clear(level);
                BenchSite.forceChunks(level, false);
                run = null;
                report(current.source, "Stopped: train, horns, track and station removed (the stone floor stays).");
            }
        }
    }

    private static void assemble(Run current, StationBlockEntity station) {
        BenchSite.buildCarriage(current.level, current.hornsOnTrain() ? current.horns : 0);
        Set<UUID> before = Set.copyOf(trains(current.level).keySet());
        station.assemble(current.playerId != null ? current.playerId : UUID.randomUUID());
        for (Train train : trains(current.level).values()) {
            if (before.contains(train.id)) continue;
            train.name = Component.literal(TRAIN_NAME);
            current.trainId = train.id;
            train.leaveStation();
            current.next(Stage.AWAIT_ENTITY);
            return;
        }
        fail(current, "Create refused to assemble the carriage: " + refusal(station));
    }

    /** Create keeps the reason in a protected field; reflection is fine for a dev-only tool. */
    private static String refusal(StationBlockEntity station) {
        try {
            Field field = StationBlockEntity.class.getDeclaredField("lastException");
            field.setAccessible(true);
            return field.get(station) instanceof AssemblyException e ? e.component.getString() : "no reason given (see the log)";
        } catch (ReflectiveOperationException e) {
            return "unknown (" + e + ")";
        }
    }

    private static Map<UUID, Train> trains(ServerLevel level) {
        return Create.RAILWAYS.sided(level).trains;
    }

    private static @Nullable CarriageContraptionEntity carriage(Run current) {
        Train train = current.trainId == null ? null : trains(current.level).get(current.trainId);
        if (train == null) return null;
        List<CarriageContraptionEntity> entities = ContraptionHorns.carriageEntities(current.level, train);
        return entities.isEmpty() || entities.get(0).getContraption() == null ? null : entities.get(0);
    }

    private static void mount(Run current) {
        ServerPlayer player = current.player();
        CarriageContraptionEntity carriage = carriage(current);
        if (player == null || carriage == null) return;
        if (carriage.getContraption().getSeats().isEmpty()) {
            throw new IllegalStateException("The assembled carriage has no seat");
        }
        carriage.addSittingPassenger(player, 0);
    }

    /** Holds every horn of the scene that is not sounding yet; returns how many are sounding. */
    private static int sound(Run current) {
        ServerLevel level = current.level;
        current.started.clear();
        int sounding = 0;
        if (current.hornsMove) {
            CarriageContraptionEntity carriage = carriage(current);
            if (carriage == null) return 0;
            for (ContraptionHorns.MountedHorn horn : ContraptionHorns.horns(carriage)) {
                if (hold(current, horn.source(), horn.worldPos())) sounding++;
            }
        } else {
            for (BlockPos pos : current.trackside) {
                if (hold(current, PositionResolvers.blockSource(level, pos), Vec3.atCenterOf(pos))) sounding++;
            }
        }
        return sounding;
    }

    private static boolean hold(Run current, HornSource source, Vec3 anchor) {
        current.started.add(source);
        if (HornsApi.isHeld(current.level, source)) return true;
        return HornsApi.start(current.level, source, anchor, HornDefinitions.DIESEL_TRAIN_HORN.id(),
                HornDefinitions.DIESEL_TRAIN_HORN.defaultNote(), HornTrigger.HELD, true);
    }

    /** Shuttles the train by setting its speed, so every position change is ordinary train movement. */
    private static void drive(Run current) {
        Train train = current.trainId == null ? null : trains(current.level).get(current.trainId);
        if (train == null) {
            fail(current, "The bench train disappeared.");
            return;
        }
        CarriageContraptionEntity carriage = carriage(current);
        if (carriage != null) {
            double z = carriage.getZ();
            // Learn which sign of Train.speed means +Z instead of assuming the train's orientation.
            if (!Double.isNaN(current.lastZ) && Math.abs(z - current.lastZ) > 0.01 && Math.abs(current.velocity) > 0.05) {
                current.speedSign = Math.signum(z - current.lastZ) * Math.signum(current.velocity);
            }
            current.lastZ = z;
            if (z > BenchSite.Z + TURNAROUND) current.heading = -1;
            else if (z < BenchSite.Z - TURNAROUND) current.heading = 1;
        }
        double wanted = current.heading * current.speedSign * CRUISE_SPEED;
        current.velocity += Math.max(-ACCELERATION, Math.min(ACCELERATION, wanted - current.velocity));
        train.manualTick = true; // skips Create's no-driver slowdown
        train.speed = current.velocity;
        train.targetSpeed = current.velocity;
    }

    private static void announce(Run current, int sounding) {
        StringBuilder message = new StringBuilder("Running: ");
        message.append(current.horns).append(current.horns == 1 ? " horn" : " horns")
                .append(current.hornsOnTrain() ? " on the train" : " beside the track")
                .append(current.hornsMove ? ", player standing" : ", player riding");
        message.append(current.idle ? ", all silent." : ", " + sounding + " sounding.");
        if (!current.idle && sounding < current.horns) message.append(" Some horns were refused (disabled in the config?).");
        if (!current.idle && HornsClientConfig.SPEC.isLoaded() && sounding > HornsClientConfig.MAX_INSTANCES.get()) {
            message.append(" Only the nearest ").append(HornsClientConfig.MAX_INSTANCES.get())
                    .append(" are audible (maxInstances in the client config); the rest play muted.");
        }
        report(current.source, message.toString());
    }

    private static void silence(Run current) {
        for (HornSource source : current.started) {
            HornsApi.stop(current.level, source);
        }
        current.started.clear();
    }

    private static void dismount(@Nullable ServerPlayer player) {
        if (player != null) player.stopRiding();
    }

    private static void removeTrains(ServerLevel level) {
        for (Train train : trains(level).values()) {
            if (TRAIN_NAME.equals(train.name.getString())) train.invalid = true; // Create removes it and tells clients
        }
    }

    private static void fail(Run current, String reason) {
        silence(current);
        dismount(current.player());
        removeTrains(current.level);
        run = null;
        current.source.sendFailure(Component.literal("[horns_bench] " + reason + " Run /horns_bench stop to clean up."));
        LOGGER.error("horns_bench: {}", reason);
    }

    private static void report(CommandSourceStack source, String message) {
        source.sendSuccess(() -> Component.literal("[horns_bench] " + message), false);
        LOGGER.info("horns_bench: {}", message);
    }

    /** Forced chunks and the train are saved with the world, so drop them when the world closes. */
    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        if (run == null) return;
        MinecraftServer server = event.getServer();
        silence(run);
        // The railway manager will not tick again, so flagging the train invalid would still save it.
        for (Train train : List.copyOf(trains(server.overworld()).values())) {
            if (TRAIN_NAME.equals(train.name.getString())) Create.RAILWAYS.removeTrain(train.id);
        }
        Create.RAILWAYS.markTracksDirty();
        BenchSite.forceChunks(server.overworld(), false);
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        run = null;
    }
}
