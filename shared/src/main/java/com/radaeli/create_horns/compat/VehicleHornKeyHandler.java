package com.radaeli.create_horns.compat;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.ModList;

import com.simibubi.create.content.contraptions.AbstractContraptionEntity;

import com.radaeli.create_horns.compat.VehicleHornSessions.Channel;
import com.radaeli.create_horns.compat.VehicleHornSessions.Target;
import com.radaeli.create_horns.compat.create.ContraptionHorns;
import com.radaeli.create_horns.compat.create.TrainHornEvents;
import com.radaeli.create_horns.compat.network.VehicleHornPayload;
import com.radaeli.create_horns.compat.sable.SableCompat;

/**
 * Server side of the vehicle horn key (PRD §4.1): holds every horn of the vehicle the player is seated on —
 * the whole train / contraption whose controls they use, or the Sable sublevel whose seat they sit on.
 */
public final class VehicleHornKeyHandler {
    private VehicleHornKeyHandler() {}

    public static void handle(ServerPlayer player, VehicleHornPayload payload) {
        if (!payload.down()) {
            VehicleHornSessions.release(player, Channel.VEHICLE_KEY);
            return;
        }
        if (VehicleHornSessions.keepAlive(player, Channel.VEHICLE_KEY)) return;
        ServerLevel level = player.serverLevel();

        if (payload.contraptionId() >= 0 && level.getEntity(payload.contraptionId()) instanceof AbstractContraptionEntity entity
                && TrainHornEvents.isControlling(player, entity)) {
            List<Target> targets = new ArrayList<>();
            for (ContraptionHorns.MountedHorn horn : ContraptionHorns.vehicleHorns(level, entity)) {
                targets.add(new Target(horn.source(), horn.worldPos(), horn.definition().id(), horn.note()));
            }
            int id = entity.getId();
            VehicleHornSessions.press(player, Channel.VEHICLE_KEY, targets,
                    p -> p.level().getEntity(id) instanceof AbstractContraptionEntity e && TrainHornEvents.isControlling(p, e));
            return;
        }

        if (ModList.get().isLoaded("sable")) {
            List<Target> targets = SableCompat.vehicleHorns(player);
            UUID vehicle = SableCompat.vehicleId(player);
            if (targets != null && vehicle != null) {
                VehicleHornSessions.press(player, Channel.VEHICLE_KEY, targets, p -> vehicle.equals(SableCompat.vehicleId(p)));
            }
        }
    }
}
