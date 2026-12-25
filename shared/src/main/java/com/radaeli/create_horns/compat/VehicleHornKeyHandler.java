package com.radaeli.create_horns.compat;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.server.level.ServerPlayer;

import com.radaeli.create_horns.compat.VehicleHornSessions.Channel;
import com.radaeli.create_horns.compat.create.ContraptionHorns;
import com.radaeli.create_horns.compat.network.VehicleHornPayload;

/**
 * Server side of the vehicle horn key (PRD §4.1): holds every horn of the vehicle the player is seated on, which is
 * whatever the first {@link VehicleProvider} that knows it says.
 */
public final class VehicleHornKeyHandler {
    private static final List<VehicleProvider> PROVIDERS = new ArrayList<>(List.of(ContraptionHorns::controlledVehicle));

    private VehicleHornKeyHandler() {}

    public static void register(VehicleProvider provider) {
        PROVIDERS.add(provider);
    }

    public static void handle(ServerPlayer player, VehicleHornPayload payload) {
        if (!payload.down()) {
            VehicleHornSessions.release(player, Channel.VEHICLE_KEY);
            return;
        }
        if (VehicleHornSessions.keepAlive(player, Channel.VEHICLE_KEY)) return;
        for (VehicleProvider provider : PROVIDERS) {
            VehicleProvider.Vehicle vehicle = provider.find(player, payload);
            if (vehicle == null) continue;
            VehicleHornSessions.press(player, Channel.VEHICLE_KEY, vehicle.horns(), vehicle.stillValid());
            return;
        }
    }
}
