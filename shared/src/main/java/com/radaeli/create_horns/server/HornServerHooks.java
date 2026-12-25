package com.radaeli.create_horns.server;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

import com.radaeli.create_horns.compat.VehicleHornSessions;
import com.radaeli.create_horns.compat.create.TrainHornEvents;

/** Moments of the server's life, called by the events of each loader. */
public final class HornServerHooks {
    private HornServerHooks() {}

    /** After each tick of a level. */
    public static void tick(ServerLevel level) {
        HornService.tick(level);
        TrainHornEvents.tick(level);
    }

    /** After each tick of the server. */
    public static void tick(MinecraftServer server) {
        VehicleHornSessions.tick(server);
    }

    public static void stopped() {
        HornService.clear();
        VehicleHornSessions.clear();
        TrainHornEvents.clear();
    }
}
