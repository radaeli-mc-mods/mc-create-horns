package com.radaeli.create_horns.server;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import com.radaeli.create_horns.api.HornDefinition;
import com.radaeli.create_horns.config.HornsServerConfig;
import com.radaeli.create_horns.config.HornsServerConfig.Effect;

/** World reactions to a horn, progressive by tier (PRD §4.6). */
public final class HornWorldEffects {
    private static final double FLEE_SPEED = 1.6;

    private HornWorldEffects() {}

    public static void apply(ServerLevel level, HornDefinition def, Vec3 pos) {
        if (def.silent()) return;
        int look = HornsServerConfig.effectRadius(def, Effect.ANIMALS_LOOK);
        int flee = HornsServerConfig.effectRadius(def, Effect.ANIMALS_FLEE);
        int villagers = HornsServerConfig.effectRadius(def, Effect.WAKE_VILLAGERS);
        boolean wakePlayersEnabled = !HornsServerConfig.SPEC.isLoaded() || HornsServerConfig.WAKE_PLAYERS.get();
        int players = wakePlayersEnabled ? HornsServerConfig.effectRadius(def, Effect.WAKE_PLAYERS) : 0;

        int animalRadius = Math.max(look, flee);
        if (animalRadius > 0) {
            for (Animal animal : level.getEntitiesOfClass(Animal.class, new AABB(pos, pos).inflate(animalRadius),
                    a -> a.isAlive() && !(a instanceof TamableAnimal t && (t.isTame() || t.isOrderedToSit())))) {
                double dist = animal.position().distanceTo(pos);
                if (dist <= flee && !animal.isLeashed() && !animal.isVehicle()) {
                    Vec3 away = DefaultRandomPos.getPosAway(animal, 16, 7, pos);
                    if (away != null) animal.getNavigation().moveTo(away.x, away.y, away.z, FLEE_SPEED);
                } else if (dist <= look) {
                    animal.getLookControl().setLookAt(pos.x, pos.y, pos.z);
                }
            }
        }
        if (villagers > 0) {
            for (Villager villager : level.getEntitiesOfClass(Villager.class, new AABB(pos, pos).inflate(villagers),
                    v -> v.isSleeping() && v.position().distanceTo(pos) <= villagers)) {
                villager.stopSleeping();
            }
        }
        if (players > 0) {
            for (ServerPlayer player : level.players()) {
                if (player.isSleeping() && player.position().distanceTo(pos) <= players) player.stopSleepInBed(true, true);
            }
        }
    }
}
