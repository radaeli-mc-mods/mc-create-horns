package com.radaeli.create_horns.compat.create;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import com.simibubi.create.content.trains.entity.CarriageContraptionEntity;
import com.simibubi.create.content.trains.entity.Navigation;
import com.simibubi.create.content.trains.entity.Train;

import com.radaeli.create_horns.api.HornTrigger;
import com.radaeli.create_horns.api.HornsApi;
import com.radaeli.create_horns.compat.VehicleHornSessions;
import com.radaeli.create_horns.compat.VehicleHornSessions.Target;

/**
 * Train whistle parity with Create's Steam Whistle (PRD decision 6; details in {@code docs/integracao-trens.md}).
 *
 * <ul>
 *   <li><b>Manual:</b> the driver's sprint key on train controls ({@code TrainHUD} sends Create's
 *       {@code HonkPacket}); our client mirrors the same input and cadence with {@code TrainWhistlePayload},
 *       handled by {@link #onWhistle}: whistle-capable horns are held while the driver holds.</li>
 *   <li><b>Automatic (schedule):</b> Create plays the arrival "sound queue" once when a navigation that started
 *       more than 100 blocks away gets within 60 blocks of its station ({@code Navigation.announceArrival}). We
 *       watch the same flag and toot every whistle-capable horn once, rippling along the train 2 ticks per block
 *       like Create's queue.</li>
 * </ul>
 */
public final class TrainHornEvents {
    /** Create: {@code Navigation#startNavigation} arms the announcement above this distance. */
    static final double ANNOUNCE_ARM_DISTANCE = 100;
    /** Create: {@code CarriageContraptionEntity#tickContraption} fires it within this distance. */
    static final double ANNOUNCE_FIRE_DISTANCE = 60;
    /** Create's arrival queue advances one block position every 2 ticks. */
    private static final int TICKS_PER_BLOCK = 2;

    private static final class Watch {
        long lastTick = Long.MIN_VALUE;
        boolean announce;
        boolean known;
    }

    private record PendingToot(Target target, long fireTick) {}

    private static final Map<UUID, Watch> WATCHES = new HashMap<>();
    private static final Map<ResourceKey<Level>, List<PendingToot>> PENDING = new HashMap<>();

    private TrainHornEvents() {}

    // --- automatic: arrival announcement ---

    /** Called by every horn actor on a carriage each server tick; evaluates each train once per tick. */
    public static void observe(ServerLevel level, CarriageContraptionEntity entity) {
        Train train = entity.getCarriage() == null ? null : entity.getCarriage().train;
        if (train == null) return;
        long now = level.getGameTime();
        Watch watch = WATCHES.computeIfAbsent(train.id, id -> new Watch());
        if (watch.lastTick == now) return;
        watch.lastTick = now;

        Navigation navigation = train.navigation;
        boolean announce = navigation.announceArrival;
        // Create clears the flag on the tick it starts the arrival sound queue, and only then.
        if (watch.known && watch.announce && !announce && Math.abs(navigation.distanceToDestination) < ANNOUNCE_FIRE_DISTANCE + 8) {
            announceArrival(level, train);
        }
        watch.announce = announce;
        watch.known = true;
    }

    private static void announceArrival(ServerLevel level, Train train) {
        List<CarriageContraptionEntity> carriages = ContraptionHorns.carriageEntities(level, train);
        if (carriages.isEmpty()) return;
        // Like Create: start from the leading end (the last carriage when driving backwards).
        CarriageContraptionEntity lead = train.speed < 0 ? carriages.get(carriages.size() - 1) : carriages.get(0);
        Vec3 leadPos = lead.position();
        List<ContraptionHorns.MountedHorn> horns = new ArrayList<>();
        for (CarriageContraptionEntity carriage : carriages) {
            for (ContraptionHorns.MountedHorn horn : ContraptionHorns.horns(carriage)) {
                if (horn.definition().supportsTrainWhistle()) horns.add(horn);
            }
        }
        if (horns.isEmpty()) return;
        horns.sort(Comparator.comparingDouble(h -> h.worldPos().distanceToSqr(leadPos)));
        double first = Math.sqrt(horns.get(0).worldPos().distanceToSqr(leadPos));
        long now = level.getGameTime();
        List<PendingToot> pending = PENDING.computeIfAbsent(level.dimension(), k -> new ArrayList<>());
        for (ContraptionHorns.MountedHorn horn : horns) {
            double along = Math.sqrt(horn.worldPos().distanceToSqr(leadPos)) - first;
            long delay = Math.round(along) * TICKS_PER_BLOCK;
            pending.add(new PendingToot(new Target(horn.source(), horn.worldPos(), horn.definition().id(), horn.note()), now + delay));
        }
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        long now = level.getGameTime();
        List<PendingToot> pending = PENDING.get(level.dimension());
        if (pending != null && !pending.isEmpty()) {
            Iterator<PendingToot> it = pending.iterator();
            while (it.hasNext()) {
                PendingToot toot = it.next();
                if (toot.fireTick() > now) continue;
                it.remove();
                Target t = toot.target();
                HornsApi.start(level, t.source(), t.anchor(), t.hornId(), t.note(), HornTrigger.CLICK);
            }
        }
        if (now % 200 == 0) WATCHES.values().removeIf(w -> now - w.lastTick > 200 && w.lastTick != Long.MIN_VALUE);
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        WATCHES.clear();
        PENDING.clear();
    }

    // --- manual: the driver's whistle ---

    /** {@code TrainWhistlePayload} handler (server thread). */
    public static void onWhistle(ServerPlayer player, UUID trainId, boolean honk) {
        if (!honk) {
            VehicleHornSessions.release(player, VehicleHornSessions.Channel.TRAIN_WHISTLE);
            return;
        }
        if (VehicleHornSessions.keepAlive(player, VehicleHornSessions.Channel.TRAIN_WHISTLE)) return;
        ServerLevel level = player.serverLevel();
        Train train = ContraptionHorns.train(level, trainId);
        if (train == null || !isDriving(player, train)) return;
        List<Target> targets = new ArrayList<>();
        for (CarriageContraptionEntity carriage : ContraptionHorns.carriageEntities(level, train)) {
            for (ContraptionHorns.MountedHorn horn : ContraptionHorns.horns(carriage)) {
                if (horn.definition().supportsTrainWhistle()) {
                    targets.add(new Target(horn.source(), horn.worldPos(), horn.definition().id(), horn.note()));
                }
            }
        }
        VehicleHornSessions.press(player, VehicleHornSessions.Channel.TRAIN_WHISTLE, targets, p -> {
            Train t = ContraptionHorns.train(p.level(), trainId);
            return t != null && isDriving(p, t);
        });
    }

    /** Whether the player is the one controlling (seated at the controls of) a carriage of this train. */
    public static boolean isDriving(ServerPlayer player, Train train) {
        for (CarriageContraptionEntity carriage : ContraptionHorns.carriageEntities(player.level(), train)) {
            if (isControlling(player, carriage)) return true;
        }
        return false;
    }

    /** Create sets the controlling player while someone uses the controls of a contraption they ride. */
    public static boolean isControlling(ServerPlayer player, AbstractContraptionEntity entity) {
        return entity.getControllingPlayer().map(player.getUUID()::equals).orElse(false)
                && player.distanceToSqr(entity) < 128 * 128;
    }
}
