package com.radaeli.create_horns.gametest;

import java.util.List;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import com.radaeli.create_horns.api.HornDefinition;
import com.radaeli.create_horns.api.HornPhase;
import com.radaeli.create_horns.api.HornSource;
import com.radaeli.create_horns.api.HornTrigger;
import com.radaeli.create_horns.api.HornsApi;
import com.radaeli.create_horns.config.HornsServerConfig;
import com.radaeli.create_horns.config.HornsServerConfig.Effect;
import com.radaeli.create_horns.registry.HornDefinitions;
import com.radaeli.create_horns.tuning.HornTuning;

import static com.radaeli.create_horns.gametest.Check.equal;
import static com.radaeli.create_horns.gametest.Check.near;
import static com.radaeli.create_horns.gametest.Check.that;

/** The server configuration, and animals, villagers and players around a horn. Each test has the world for itself. */
final class WorldScenarios {
    private static final int NOTE = HornTuning.DEFAULT.encode();

    private WorldScenarios() {}

    static void register(HornGameTests suite) {
        suite.add("scaling", "cfg_01_scaling_and_overrides", 100, h -> scaling(new Scene(h)));
        suite.add("disabled", "cfg_02_disabled_horns", 100, h -> disabled(new Scene(h)));
        suite.add("animals", "fx_01_fx_02_animals", 100, h -> animals(new Scene(h)));
        suite.add("sleepers", "fx_01_fx_03_sleepers", 200, h -> sleepers(new Scene(h)));
    }

    private static void scaling(Scene s) {
        HornDefinition ship = HornDefinitions.SHIP_FOGHORN, klaxon = HornDefinitions.KLAXON_HORN;
        that(HornsServerConfig.SPEC.isLoaded(), "the loader did not load the server configuration");
        near(klaxon.maxDistance(), HornsServerConfig.maxDistance(klaxon), 0.01, "range by default");
        near(klaxon.volume(), HornsServerConfig.volume(klaxon), 0.001, "volume by default");
        s.config(Map.of("sound.rangeMultiplier", 1.5, "sound.volumeMultiplier", 0.5, "tier2.maxDistance", 2.0, "tier2.volume", 0.8,
                "overrides.horns", List.of("ship_foghorn maxDistance=300,volume=0.6,animalsLook=20", "create_horns:klaxon_horn wakeVillagers=10",
                        "bad_entry", "ship_foghorn volume=notanumber")));
        near(450, HornsServerConfig.maxDistance(ship), 0.01, "range of an override");
        near(0.3, HornsServerConfig.volume(ship), 0.001, "volume of an override");
        equal(20, HornsServerConfig.effectRadius(ship, Effect.ANIMALS_LOOK), "effect of an override");
        near(klaxon.maxDistance() * 3, HornsServerConfig.maxDistance(klaxon), 0.01, "range of a tier");
        near(klaxon.volume() * 0.4, HornsServerConfig.volume(klaxon), 0.001, "volume of a tier");
        equal(10, HornsServerConfig.effectRadius(klaxon, Effect.WAKE_VILLAGERS), "effect of an override with the whole id");

        TestPlayer player = s.player(8, 1, 5);
        HornSource source = Scene.anywhere();
        HornsApi.start(s.level, source, s.center(8, 1, 8), klaxon.id(), NOTE, HornTrigger.CLICK);
        near(klaxon.maxDistance() * 3, player.starts(source).get(0).maxDistance(), 0.01, "range sent to the player");
        HornsApi.stop(s.level, source);

        s.config(Map.of("sound.rangeMultiplier", 1.0, "overrides.horns", List.of("ship_foghorn maxDistance=100")));
        near(100, HornsServerConfig.maxDistance(ship), 0.01, "range after another change");
        s.end();
    }

    private static void disabled(Scene s) {
        TestPlayer player = s.player(5, 1, 5);
        BlockPos pos = s.at(8, 1, 8);
        HornSource source = HornSource.block(pos);
        s.horn(HornDefinitions.SCOOTER_BEEP, pos);
        s.config(Map.of("antispam.disabledTiers", List.of(1), "antispam.disabledHorns", List.of("klaxon_horn", "create_horns:brass_bugle")));
        s.after(2, () -> {
            player.use(pos, Direction.UP);
            s.power(pos.north(), true);
            s.phase(HornPhase.IDLE, source, "a tier that is disabled");
            for (HornDefinition horn : List.of(HornDefinitions.KLAXON_HORN, HornDefinitions.BRASS_BUGLE)) {
                that(!HornsApi.start(s.level, Scene.anywhere(), s.center(8, 1, 8), horn.id(), NOTE, HornTrigger.CLICK, true), horn.id() + " is disabled");
            }
            that(player.received().isEmpty(), "sent " + player.received());
            s.power(pos.north(), false);
            s.config(Map.of("antispam.disabledTiers", List.of(), "antispam.disabledHorns", List.of()));
            player.use(pos, Direction.UP);
            s.phase(HornPhase.ATTACK, source, "enabled again");
        }).end();
    }

    private static <T extends Mob> T spawn(Scene s, EntityType<T> type, Vec3 pos) {
        T mob = type.create(s.level);
        mob.setPos(pos);
        mob.setOnGround(true);
        s.level.addFreshEntity(mob);
        return mob;
    }

    private static boolean looksAt(Mob mob, Vec3 pos) {
        var look = mob.getLookControl();
        return look.isLookingAtTarget() && pos.distanceTo(new Vec3(look.getWantedX(), look.getWantedY(), look.getWantedZ())) < 0.01;
    }

    private static void animals(Scene s) {
        for (BlockPos floor : BlockPos.betweenClosed(s.at(0, 0, 0), s.at(15, 0, 15))) s.set(floor.immutable(), Blocks.STONE.defaultBlockState());
        HornDefinition horn = HornDefinitions.KLAXON_HORN; // looks up to 12 blocks away, flees up to 8
        Vec3 pos = Vec3.atBottomCenterOf(s.at(1, 1, 8));
        Animal close = spawn(s, EntityType.COW, pos.add(7.9, 0, 0)), looks = spawn(s, EntityType.COW, pos.add(8.1, 0, 0));
        Animal edge = spawn(s, EntityType.COW, pos.add(11.9, 0, 0)), out = spawn(s, EntityType.COW, pos.add(12.1, 0, 0));
        Wolf tame = spawn(s, EntityType.WOLF, pos.add(4, 0, 0));
        tame.setTame(true);
        TestPlayer player = s.player(8, 1, 5);
        Animal leashed = spawn(s, EntityType.COW, pos.add(4, 0, 1));
        leashed.setLeashedTo(player.entity, true);
        List<Animal> all = List.of(close, looks, edge, out, tame, leashed);

        HornSource preview = Scene.anywhere();
        HornsApi.start(s.level, preview, pos, horn.id(), NOTE, HornTrigger.PREVIEW);
        for (Animal animal : all) that(!looksAt(animal, pos) && animal.getNavigation().isDone(), "an animal hears a preview");
        // The way out is picked at random, and sometimes there is none.
        for (int i = 0; i < 50 && close.getNavigation().isDone(); i++) {
            HornSource source = Scene.anywhere();
            HornsApi.start(s.level, source, pos, horn.id(), NOTE, HornTrigger.CLICK);
            HornsApi.stop(s.level, source);
        }
        that(!close.getNavigation().isDone(), "an animal 7.9 blocks away does not flee");
        that(close.getNavigation().getTargetPos().distToCenterSqr(pos) > 7 * 7, "an animal flees towards the horn");
        for (Animal animal : List.of(looks, edge, leashed)) {
            that(looksAt(animal, pos), "an animal at " + animal.position().distanceTo(pos) + " does not look");
            that(animal.getNavigation().isDone(), "an animal at " + animal.position().distanceTo(pos) + " flees");
        }
        that(!looksAt(out, pos), "an animal 12.1 blocks away looks");
        that(!looksAt(tame, pos) && tame.getNavigation().isDone(), "a tame animal minds the horn");
        all.forEach(Animal::discard);
        s.end();
    }

    private static void sleepers(Scene s) {
        HornDefinition horn = HornDefinitions.TRUCK_AIRHORN; // wakes villagers up to 16 blocks away, players up to 12
        BlockPos bed = s.at(2, 1, 8);
        Vec3 pos = Vec3.atCenterOf(bed);
        Villager villager = spawn(s, EntityType.VILLAGER, pos.add(3, 0, 0));
        villager.setNoAi(true);
        TestPlayer in = s.player(8, 1, 5), out = s.player(8, 1, 5);
        HornSource source = Scene.anywhere();
        Runnable sleep = () -> {
            villager.startSleeping(villager.blockPosition());
            in.entity.startSleeping(bed);
            in.moveTo(pos.add(11.9, 0, 0));
            out.entity.startSleeping(bed);
            out.moveTo(pos.add(12.1, 0, 0));
        };
        s.after(1, () -> {
            sleep.run();
            HornsApi.start(s.level, source, pos, horn.id(), NOTE, HornTrigger.PREVIEW);
            that(villager.isSleeping() && in.entity.isSleeping(), "a preview wakes people up");
            HornsApi.stop(s.level, source);

            HornsApi.start(s.level, source, pos, horn.id(), NOTE, HornTrigger.CLICK);
            that(!villager.isSleeping() && !in.entity.isSleeping(), "nobody woke up");
            that(out.entity.isSleeping(), "woke someone up 12.1 blocks away");
            HornsApi.stop(s.level, source);

            s.config(Map.of("effects.wakePlayers", false));
            sleep.run();
            HornsApi.start(s.level, source, pos, horn.id(), NOTE, HornTrigger.HELD);
            that(!villager.isSleeping() && in.entity.isSleeping(), "wakePlayers = false");
            s.config(Map.of("effects.wakePlayers", true));
        }).after(59, () -> that(in.entity.isSleeping(), "the effects came back before 60 ticks")).after(1, () -> {
            that(!in.entity.isSleeping(), "the effects do not come back after 60 ticks");
            HornsApi.stop(s.level, source);
            s.config(Map.of("overrides.horns", List.of("truck_airhorn wakePlayers=0")));
            sleep.run();
            HornsApi.start(s.level, source, pos, horn.id(), NOTE, HornTrigger.CLICK);
            that(!villager.isSleeping() && in.entity.isSleeping(), "an override of wakePlayers");
            HornsApi.stop(s.level, source);
            villager.discard();
        }).end();
    }
}
