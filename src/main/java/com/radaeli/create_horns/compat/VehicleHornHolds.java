package com.radaeli.create_horns.compat;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import com.radaeli.create_horns.api.HornDefinition;
import com.radaeli.create_horns.api.HornRegistry;
import com.radaeli.create_horns.api.HornSource;
import com.radaeli.create_horns.api.HornTrigger;
import com.radaeli.create_horns.api.HornsApi;

/**
 * Reference-counted {@link HornTrigger#HELD} inputs for horns on vehicles. One horn can be held at once by
 * redstone inside a contraption, the train whistle and the vehicle key; it only starts on the first holder and
 * only releases when the last one lets go, so the inputs never cut each other off. Server thread only.
 */
public final class VehicleHornHolds {
    private static final Map<ResourceKey<Level>, Map<HornSource, Set<Object>>> HOLDS = new HashMap<>();

    private VehicleHornHolds() {}

    /**
     * Adds {@code holder} to the horn's holders; starts the horn (HELD) when it is the first. A holder may repeat the call
     * while it holds, which also brings back a horn that something else stopped.
     */
    public static void hold(ServerLevel level, HornSource source, Vec3 anchor, ResourceLocation hornId, int note, Object holder) {
        Set<Object> holders = HOLDS.computeIfAbsent(level.dimension(), k -> new HashMap<>()).computeIfAbsent(source, k -> new HashSet<>());
        boolean first = holders.isEmpty();
        holders.add(holder);
        HornDefinition def = HornRegistry.get(hornId);
        if (first || def != null && !def.tootsOnce(note) && !HornsApi.isActive(level, source)) {
            HornsApi.start(level, source, anchor, hornId, note, HornTrigger.HELD);
        }
    }

    /**
     * Removes {@code holder}; releases the horn when no holder is left. {@code pulse}: the input lasted less
     * than the pulse threshold, so the short cycle plays to its natural end.
     */
    public static void release(ServerLevel level, HornSource source, Object holder, boolean pulse) {
        Map<HornSource, Set<Object>> byLevel = HOLDS.get(level.dimension());
        Set<Object> holders = byLevel == null ? null : byLevel.get(source);
        if (holders == null || !holders.remove(holder)) return;
        if (holders.isEmpty()) {
            byLevel.remove(source);
            HornsApi.release(level, source, pulse);
        }
    }

    /**
     * Removes {@code holder} without releasing the horn, for when another input outside this registry
     * (e.g. redstone on a placed horn block) still holds it.
     */
    public static void drop(ServerLevel level, HornSource source, Object holder) {
        Map<HornSource, Set<Object>> byLevel = HOLDS.get(level.dimension());
        Set<Object> holders = byLevel == null ? null : byLevel.get(source);
        if (holders != null && holders.remove(holder) && holders.isEmpty()) byLevel.remove(source);
    }

    public static boolean isHeld(ServerLevel level, HornSource source) {
        Map<HornSource, Set<Object>> byLevel = HOLDS.get(level.dimension());
        return byLevel != null && byLevel.containsKey(source);
    }

    /** Forgets every holder of a source (the source is gone); does not touch the horn itself. */
    public static void forget(ServerLevel level, HornSource source) {
        Map<HornSource, Set<Object>> byLevel = HOLDS.get(level.dimension());
        if (byLevel != null) byLevel.remove(source);
    }

    public static void clear() {
        HOLDS.clear();
    }
}
