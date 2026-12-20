package com.radaeli.create_horns.compat.loconautics;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import com.lycoris.loconautics.common.sable.SubLevelBlocks;
import com.lycoris.loconautics.common.sable.SubLevelData;
import com.lycoris.loconautics.content.boiler.BoilerStructure;
import com.lycoris.loconautics.trainphysics.TrainConsist;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.SubLevel;

import com.radaeli.create_horns.api.HornSource;
import com.radaeli.create_horns.api.HornTrigger;
import com.radaeli.create_horns.api.HornsApi;
import com.radaeli.create_horns.api.PositionResolvers;
import com.radaeli.create_horns.compat.VehicleHornHolds;
import com.radaeli.create_horns.compat.VehicleHornSessions;
import com.radaeli.create_horns.content.HornBlockEntity;
import com.radaeli.create_horns.content.HornDefinitionHolder;

/** Server-only bridge, loaded only with Loconautics. Uses its validated control input and consist graph. */
public final class LoconauticsCompat {
    private record Key(ResourceKey<Level> dimension, BlockPos origin, HornSource horn) {}
    private static final class Hold {
        final ServerLevel level;
        final HornBlockEntity horn;
        final long started;
        long seen;

        Hold(ServerLevel level, HornBlockEntity horn) {
            this.level = level;
            this.horn = horn;
            started = seen = level.getGameTime();
        }
    }
    private static final Map<Key, Hold> HOLDS = new HashMap<>();

    private LoconauticsCompat() {}

    public static void init() {
        NeoForge.EVENT_BUS.register(LoconauticsCompat.class);
    }

    public static boolean isPlayable(BlockState state) {
        return state.getBlock() instanceof HornDefinitionHolder holder && holder.hornDefinition().supportsTrainWhistle();
    }

    private static HornBlockEntity horn(ServerLevel level, BlockPos pos) {
        if (!level.isLoaded(pos) || !(level.getBlockEntity(pos) instanceof HornBlockEntity part)) return null;
        HornBlockEntity horn = part.controller();
        return horn != null && horn.definition() != null && horn.definition().supportsTrainWhistle() ? horn : null;
    }

    private static List<HornBlockEntity> consistHorns(ServerLevel level, BlockPos pos) {
        SubLevel containing = Sable.HELPER.getContaining(level, pos);
        List<HornBlockEntity> horns = new ArrayList<>();
        if (containing == null || containing.isRemoved()) return horns;
        for (var id : TrainConsist.connectedSubLevels(level, containing.getUniqueId())) {
            var subLevel = SubLevelData.resolve(level, id);
            if (subLevel == null || subLevel.isRemoved()) continue;
            for (HornBlockEntity horn : SubLevelBlocks.findAll(subLevel, HornBlockEntity.class)) {
                if (horn.getBlockPos().equals(horn.controllerPos()) && horn.definition() != null
                        && horn.definition().supportsTrainWhistle()) horns.add(horn);
            }
        }
        return horns;
    }

    /** Fallback only: keep Loconautics' own whistle choice when a Create whistle exists. */
    public static BlockPos nearestHorn(ServerLevel level, BlockPos origin) {
        Vec3 anchor = Sable.HELPER.projectOutOfSubLevel(level, origin.getCenter());
        double best = Double.MAX_VALUE;
        BlockPos result = null;
        for (HornBlockEntity horn : consistHorns(level, origin)) {
            double distance = Sable.HELPER.projectOutOfSubLevel(level, horn.getBlockPos().getCenter()).distanceToSqr(anchor);
            if (distance < best) {
                best = distance;
                result = horn.getBlockPos();
            }
        }
        return result;
    }

    /** Player-operated whistles also sound all eligible horns of the connected train, like Create controls. */
    public static void soundConsist(ServerLevel level, BlockPos origin, boolean down) {
        if (!down) {
            Iterator<Map.Entry<Key, Hold>> it = HOLDS.entrySet().iterator();
            while (it.hasNext()) {
                var entry = it.next();
                if (entry.getKey().dimension().equals(level.dimension()) && entry.getKey().origin().equals(origin)) {
                    release(entry.getValue());
                    it.remove();
                }
            }
            return;
        }
        for (HornBlockEntity horn : consistHorns(level, origin)) {
            // TrainHorn.sound delegates this position to blow; do not acquire it twice.
            if (!horn.getBlockPos().equals(origin)) hold(level, origin, horn);
        }
    }

    /** Common endpoint for direct/boiler whistles; arrival uses a one-shot instead. */
    public static void blow(ServerLevel level, BlockPos pos, boolean down) {
        HornBlockEntity horn = horn(level, pos);
        if (horn == null) return;
        Key key = new Key(level.dimension(), pos.immutable(), horn.source());
        if (down) hold(level, pos, horn);
        else {
            Hold hold = HOLDS.remove(key);
            if (hold != null) release(hold);
        }
    }

    private static void hold(ServerLevel level, BlockPos origin, HornBlockEntity horn) {
        Key key = new Key(level.dimension(), origin.immutable(), horn.source());
        Hold hold = HOLDS.computeIfAbsent(key, k -> new Hold(level, horn));
        hold.seen = level.getGameTime();
        Vec3 anchor = anchor(level, horn);
        VehicleHornHolds.hold(level, horn.source(), anchor, horn.definition().id(), horn.noteIndex(), hold);
    }

    private static void release(Hold hold) {
        if (hold.horn.isPowered()) VehicleHornHolds.drop(hold.level, hold.horn.source(), hold);
        else VehicleHornHolds.release(hold.level, hold.horn.source(), hold,
                hold.level.getGameTime() - hold.started < HornBlockEntity.PULSE_THRESHOLD_TICKS);
    }

    private static Vec3 anchor(ServerLevel level, HornBlockEntity horn) {
        Vec3 resolved = PositionResolvers.resolve(level, horn.source());
        return resolved == null ? horn.getBlockPos().getCenter() : resolved;
    }

    public static void arrival(ServerLevel level, BlockPos pos) {
        HornBlockEntity horn = horn(level, pos);
        // A two-block horn is queued at its controller only.
        if (horn == null || !horn.getBlockPos().equals(pos) || HornsApi.isHeld(level, horn.source())) return;
        HornsApi.start(level, horn.source(), anchor(level, horn),
                horn.definition().id(), horn.noteIndex(), HornTrigger.CLICK);
    }

    public static void addPoweredHorns(ServerLevel level, BoilerStructure boiler, java.util.Set<BlockPos> result) {
        if (boiler == null) return;
        List<BlockPos> hosts = new ArrayList<>(boiler.boilerPositions());
        hosts.addAll(boiler.fireboxPositions());
        for (BlockPos host : hosts) {
            for (Direction direction : Direction.values()) {
                HornBlockEntity horn = horn(level, host.relative(direction));
                if (horn != null && horn.isPowered()) result.add(horn.getBlockPos());
            }
        }
    }

    @SubscribeEvent
    public static void onTick(ServerTickEvent.Post event) {
        Iterator<Hold> it = HOLDS.values().iterator();
        while (it.hasNext()) {
            Hold hold = it.next();
            if (hold.horn.isRemoved() || hold.level.getGameTime() - hold.seen > VehicleHornSessions.TIMEOUT_TICKS) {
                release(hold);
                it.remove();
            }
        }
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent event) {
        HOLDS.clear();
    }
}
