package com.radaeli.create_horns.compat;

import java.util.List;
import java.util.function.Predicate;

import org.jetbrains.annotations.Nullable;

import net.minecraft.server.level.ServerPlayer;

import com.radaeli.create_horns.compat.VehicleHornSessions.Target;
import com.radaeli.create_horns.compat.network.VehicleHornPayload;

/** A mod whose vehicles the horn key works on. */
@FunctionalInterface
public interface VehicleProvider {
    /**
     * @param horns      every horn of the vehicle
     * @param stillValid whether a player is still on it, checked while the key is held
     */
    record Vehicle(List<Target> horns, Predicate<ServerPlayer> stillValid) {}

    /** The vehicle the player may sound, or {@code null} when it is none of this mod's. */
    @Nullable Vehicle find(ServerPlayer player, VehicleHornPayload payload);
}
