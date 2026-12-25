package com.radaeli.create_horns.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import com.radaeli.create_horns.CreateHorns;
import com.radaeli.create_horns.api.AudioMode;
import com.radaeli.create_horns.api.HornDefinition;
import com.radaeli.create_horns.api.HornPhase;
import com.radaeli.create_horns.api.HornRegistry;
import com.radaeli.create_horns.api.HornSource;
import com.radaeli.create_horns.api.HornTrigger;
import com.radaeli.create_horns.api.HornsApi;
import com.radaeli.create_horns.api.PositionResolver;
import com.radaeli.create_horns.api.PositionResolvers;
import com.radaeli.create_horns.compat.create.ContraptionHorns;
import com.radaeli.create_horns.network.BikeBellGesturePayload;
import com.radaeli.create_horns.network.BikeBellGesturePayload.Stage;
import com.radaeli.create_horns.network.BulbHonkPayload;
import com.radaeli.create_horns.network.BulbReleasePayload;
import com.radaeli.create_horns.network.HornPositionsPayload;
import com.radaeli.create_horns.registry.HornDefinitions;
import com.radaeli.create_horns.tuning.BlastStyle;
import com.radaeli.create_horns.tuning.HornTuning;

import static com.radaeli.create_horns.gametest.Check.equal;
import static com.radaeli.create_horns.gametest.Check.that;

/** What sounds, for how long, and who hears of it. */
final class SoundScenarios {
    private static final int NOTE = HornTuning.DEFAULT.encode();

    private SoundScenarios() {}

    static void register(HornGameTests suite) {
        suite.add("phases", "som_01_phases_of_every_horn", 1200, h -> phases(new Scene(h)));
        suite.add("som_02_som_03_held_and_tapped", h -> holds(new Scene(h)));
        suite.add("som_04_held_oneshots_repeat", h -> repeats(new Scene(h)));
        suite.add("limit", "som_05_colossal_limit", 200, h -> limit(new Scene(h)));
        suite.add("som_06_sources_that_disappear", h -> gone(new Scene(h)));
        suite.add("net_03_net_04_net_06_listeners", h -> listeners(new Scene(h)));
        suite.add("mao_01_mao_02_bike_bell", h -> bell(new Scene(h)));
        suite.add("mao_03_mao_04_bulb_horns", h -> bulbs(new Scene(h)));
        suite.add("bulb", "mao_05_mao_07_bulb_cooldown_and_refusal", 200, h -> bulbSettings(new Scene(h)));
        suite.add("mao_06_bulb_horn_interrupted", h -> interrupted(new Scene(h)));
        suite.add("net_02_sources", h -> sources(new Scene(h)));
        suite.add("net_08_horn_that_stops_moving", h -> stops(new Scene(h)));
    }

    private record Expected(HornDefinition horn, int note, HornSource source) {
        HornPhase at(int tick) {
            float pitch = Math.max(0.5f, horn.note(note).pitch());
            if (horn.audioMode() == AudioMode.ONESHOT) {
                return tick < Math.round(horn.oneshotTicks() / pitch) ? HornPhase.ONESHOT : HornPhase.IDLE;
            }
            int sustain = Math.round(horn.startTicks() / pitch);
            int release = sustain + horn.minSustainTicks();
            int end = release + Math.round(horn.endTicks() / pitch);
            return tick < sustain ? HornPhase.ATTACK : tick < release ? HornPhase.SUSTAIN : tick < end ? HornPhase.RELEASE : HornPhase.IDLE;
        }
    }

    private static void phases(Scene s) {
        List<Expected> all = new ArrayList<>();
        for (HornDefinition horn : HornRegistry.all()) {
            for (int note : new int[] {0, HornTuning.OCTAVE, HornTuning.MAX_NOTE}) {
                all.add(new Expected(horn, new HornTuning(HornTuning.Mood.SINGLE, note, BlastStyle.NORMAL).encode(), Scene.anywhere()));
            }
        }
        int ends = 1;
        while (tickBefore(all, ends)) ends++;
        s.after(0, () -> {
            for (Expected e : all) that(HornsApi.start(s.level, e.source, s.center(8, 1, 8), e.horn.id(), e.note, HornTrigger.CLICK, true), e.horn.id() + " is silent");
        });
        for (int tick = 0; tick <= ends; tick++) {
            int now = tick;
            s.after(tick == 0 ? 0 : 1, () -> {
                for (Expected e : all) s.phase(e.at(now), e.source, e.horn.id() + " with tuning " + e.note + " at tick " + now);
            });
        }
        s.end();
    }

    private static boolean tickBefore(List<Expected> all, int tick) {
        return all.stream().anyMatch(e -> e.at(tick) != HornPhase.IDLE);
    }

    private static void holds(Scene s) {
        TestPlayer player = s.player(8, 1, 5);
        HornDefinition horn = HornDefinitions.SCOOTER_BEEP; // attack 6, at least 6 of sustain, release 8
        HornSource held = Scene.anywhere(), tapped = Scene.anywhere();
        Vec3 pos = s.center(8, 1, 8);
        s.after(0, () -> {
            HornsApi.start(s.level, held, pos, horn.id(), NOTE, HornTrigger.HELD);
            HornsApi.start(s.level, tapped, pos, horn.id(), NOTE, HornTrigger.CLICK);
        }).after(3, () -> HornsApi.start(s.level, tapped, pos, horn.id(), NOTE, HornTrigger.CLICK)).after(3, () -> {
            s.phase(HornPhase.SUSTAIN, tapped, "a click during the attack restarts it");
        }).after(4, () -> HornsApi.start(s.level, tapped, pos, horn.id(), NOTE, HornTrigger.CLICK)).after(5, () -> {
            s.phase(HornPhase.SUSTAIN, tapped, "a click during the sustain does not extend it");
            HornsApi.start(s.level, tapped, pos, horn.id(), NOTE, HornTrigger.HELD);
        }).after(5, () -> {
            s.phase(HornPhase.SUSTAIN, held, "held for 20 ticks");
            player.forget();
            HornsApi.release(s.level, held, false);
            s.phase(HornPhase.RELEASE, held, "let go");
            equal(1, player.phases(held).size(), "phases sent when let go");
            HornsApi.start(s.level, held, pos, horn.id(), NOTE, HornTrigger.HELD);
            s.phase(HornPhase.ATTACK, held, "held again while it ended");
            equal(1, player.starts(held).size(), "starts sent when held again");
        }).after(2, () -> HornsApi.release(s.level, held, false)).after(1, () -> s.phase(HornPhase.RELEASE, held, "let go during the attack")).after(20, () -> {
            that(HornsApi.isHeld(s.level, tapped), "a hold does not take over a click");
            HornsApi.release(s.level, tapped, false);
            s.phase(HornPhase.RELEASE, tapped, "the hold that took over ended");
        }).end();
    }

    private static void repeats(Scene s) {
        TestPlayer player = s.player(8, 1, 5);
        HornDefinition horn = HornDefinitions.BIKE_BELL;
        HornSource source = Scene.anywhere();
        int repeat = Math.round(horn.oneshotRepeatTicks() / Math.max(0.5f, horn.note(NOTE).pitch()));
        s.after(0, () -> HornsApi.start(s.level, source, s.center(8, 1, 8), horn.id(), NOTE, HornTrigger.HELD)).after(repeat * 3 - 1, () -> {
            equal(3, player.starts(source).size(), "rings before the third repeat");
        }).after(1, () -> {
            equal(4, player.starts(source).size(), "rings after the third repeat");
            HornsApi.release(s.level, source, false);
        }).after(repeat + 30, () -> {
            equal(4, player.starts(source).size(), "rings after it was let go");
            s.phase(HornPhase.IDLE, source, "after the last ring");
        }).end();
    }

    private static void limit(Scene s) {
        HornDefinition horn = HornDefinitions.SHIP_FOGHORN;
        Vec3 pos = s.center(8, 1, 8);
        HornSource[] sources = new HornSource[8];
        s.after(0, () -> {
            for (int i = 0; i < sources.length; i++) {
                sources[i] = Scene.anywhere();
                that(HornsApi.start(s.level, sources[i], pos, horn.id(), NOTE, HornTrigger.HELD), "horn " + i + " is silent");
            }
            that(!HornsApi.start(s.level, Scene.anywhere(), pos.add(128, 0, 0), horn.id(), NOTE, HornTrigger.CLICK), "nine of them 128 blocks away");
            that(HornsApi.start(s.level, Scene.anywhere(), pos.add(129, 0, 0), horn.id(), NOTE, HornTrigger.PREVIEW), "129 blocks away");
            that(HornsApi.start(s.level, sources[0], pos, horn.id(), NOTE, HornTrigger.HELD), "one that already sounds");
            that(HornsApi.start(s.level, Scene.anywhere(), pos, HornDefinitions.TRUCK_AIRHORN.id(), NOTE, HornTrigger.CLICK), "a smaller horn");
        }).after(60, () -> {
            HornsApi.release(s.level, sources[0], false);
            that(HornsApi.start(s.level, sources[0], pos, horn.id(), NOTE, HornTrigger.HELD), "one that ended makes room");
            s.config(Map.of("antispam.tier4MaxConcurrent", 0));
            that(HornsApi.start(s.level, Scene.anywhere(), pos, horn.id(), NOTE, HornTrigger.PREVIEW), "no limit");
            that(HornsApi.start(s.level, sources[1], pos, horn.id(), NOTE, HornTrigger.HELD), "no limit");
            for (HornSource source : sources) HornsApi.stop(s.level, source);
            s.config(Map.of("antispam.tier4MaxConcurrent", 1));
            that(HornsApi.start(s.level, sources[0], pos.add(0, 0, 60), horn.id(), NOTE, HornTrigger.HELD, true), "ignoring the limit");
            that(!HornsApi.start(s.level, sources[1], pos.add(0, 0, 60), horn.id(), NOTE, HornTrigger.HELD), "two with a limit of one");
            HornsApi.stop(s.level, sources[0]);
        }).end();
    }

    private static void gone(Scene s) {
        TestPlayer player = s.player(8, 1, 5), listener = s.player(8, 1, 6);
        ServerLevel nether = s.level.getServer().getLevel(Level.NETHER);
        BlockPos pos = s.at(8, 1, 8);
        HornSource block = HornSource.block(pos), hand = HornSource.entity(player.entity.getId()), fixed = Scene.anywhere();
        s.horn(HornDefinitions.KLAXON_HORN, pos);
        s.after(1, () -> {
            HornsApi.start(s.level, block, Vec3.atCenterOf(pos), HornDefinitions.KLAXON_HORN.id(), NOTE, HornTrigger.HELD);
            HornsApi.start(s.level, hand, player.entity.position(), HornDefinitions.KLAXON_HORN.id(), NOTE, HornTrigger.HELD);
            if (nether != null) {
                HornsApi.start(nether, fixed, Vec3.ZERO, HornDefinitions.KLAXON_HORN.id(), NOTE, HornTrigger.HELD);
                s.phase(HornPhase.IDLE, fixed, "a horn of the Nether in the Overworld");
                that(listener.starts(fixed).isEmpty(), "heard a horn of the Nether");
                HornsApi.stop(nether, fixed);
            }
        }).after(3, () -> {
            that(HornsApi.isHeld(s.level, block) && HornsApi.isHeld(s.level, hand), "the horns do not sound");
            s.set(pos, Blocks.AIR.defaultBlockState());
            player.leave();
        }).after(1, () -> {
            s.phase(HornPhase.IDLE, block, "without its block");
            s.phase(HornPhase.IDLE, hand, "without its player");
            equal(1, listener.stops(block).size(), "stops of the block");
            equal(1, listener.stops(hand).size(), "stops of the player");
        }).end();
    }

    private static void listeners(Scene s) {
        HornDefinition horn = HornDefinitions.KLAXON_HORN;
        HornSource source = Scene.anywhere();
        Vec3 pos = s.center(8, 1, 8);
        TestPlayer near = s.player(8, 1, 5), far = s.player(8, 1, 5);
        double range = horn.maxDistance() + 16;
        far.moveTo(pos.add(0, 0, range + 1));
        s.after(0, () -> {
            HornsApi.start(s.level, source, pos, horn.id(), NOTE, HornTrigger.HELD);
            equal(1, near.starts(source).size(), "starts for who is near");
            equal(0, far.starts(source).size(), "starts for who is far");
        }).after(30, () -> far.moveTo(pos.add(0, 0, range - 1))).after(21, () -> {
            equal(1, far.starts(source).size(), "starts for who came near");
            var late = far.starts(source).get(0);
            that(late.sync(), "joining late sounds like a new blast");
            equal(HornPhase.SUSTAIN, late.phase(), "phase when joining late");
            far.moveTo(pos.add(0, 0, range + 1));
        }).after(21, () -> {
            equal(1, far.stops(source).size(), "stops for who went away");
            HornsApi.release(s.level, source, false);
            equal(1L, near.phases(source).stream().filter(p -> p.phase() == HornPhase.RELEASE).count(), "ends for who is near");
            equal(0L, far.phases(source).stream().filter(p -> p.phase() == HornPhase.RELEASE).count(), "ends for who went away");
        }).end();
    }

    private static void sources(Scene s) {
        TestPlayer player = s.player(8, 1, 5);
        HornSource main = HornSource.handheld(player.entity.getId(), InteractionHand.MAIN_HAND);
        HornSource off = HornSource.handheld(player.entity.getId(), InteractionHand.OFF_HAND);
        s.after(0, () -> {
            that(!main.equals(off), "both hands are one source");
            equal(PositionResolvers.resolve(s.level, main), PositionResolvers.resolve(s.level, off), "position of the hands");
            BlockPos local = new BlockPos(1, 2, 3);
            that(!HornSource.of(ContraptionHorns.CARRIAGE, local, 10, null).equals(HornSource.of(ContraptionHorns.CARRIAGE, local, 11, null)),
                    "the same place on two vehicles is one source");
            BlockPos.MutableBlockPos moving = new BlockPos.MutableBlockPos(4, 70, 8);
            HornSource block = HornSource.block(moving);
            moving.set(99, 99, 99);
            equal(new BlockPos(4, 70, 8), block.pos(), "position of a block");
        }).end();
    }

    private static void stops(Scene s) {
        TestPlayer listener = s.player(8, 1, 5);
        Vec3 start = s.center(4, 1, 5);
        Vec3[] now = {start};
        ResourceLocation vehicle = CreateHorns.id("test_vehicle");
        PositionResolvers.register(vehicle, new PositionResolver() {
            @Override
            public Vec3 resolve(Level level, HornSource source) {
                return now[0];
            }

            @Override
            public boolean syncsPosition() {
                return true;
            }
        });
        HornSource source = HornSource.of(vehicle, BlockPos.ZERO, 1, null);
        s.after(0, () -> HornsApi.start(s.level, source, start, HornDefinitions.KLAXON_HORN.id(), NOTE, HornTrigger.HELD));
        for (int i = 1; i <= 8; i++) {
            Vec3 pos = start.add(i, 0, 0);
            s.after(1, () -> now[0] = pos);
        }
        s.after(1, () -> {
            var moving = positions(listener, source);
            that(!moving.isEmpty() && moving.get(moving.size() - 1).velocity().length() > 0.5, "the horn is not sent as moving");
        }).after(12, () -> {
            var sent = positions(listener, source);
            HornPositionsPayload.Update last = sent.get(sent.size() - 1);
            that(last.velocity().length() < 0.01, "the last word is that it still moves, " + last.velocity());
            that(last.pos().distanceTo(PositionResolvers.resolve(s.level, source)) < 0.05, "stopped at " + last.pos());
            HornsApi.stop(s.level, source);
        }).end();
    }

    private static List<HornPositionsPayload.Update> positions(TestPlayer listener, HornSource source) {
        return listener.received(HornPositionsPayload.class).stream().flatMap(p -> p.updates().stream()).filter(u -> u.source().equals(source)).toList();
    }

    // --- in the hand ---

    private static ItemStack item(HornDefinition horn) {
        return new ItemStack(BuiltInRegistries.ITEM.get(horn.id()));
    }

    private static void bell(Scene s) {
        TestPlayer player = s.player(8, 1, 5), other = s.player(8, 1, 7);
        HornSource source = HornSource.handheld(player.entity.getId(), InteractionHand.MAIN_HAND);
        player.hold(InteractionHand.MAIN_HAND, item(HornDefinitions.BIKE_BELL));
        s.after(5, () -> {
            player.use(InteractionHand.MAIN_HAND);
            player.entity.stopUsingItem(); // a tap
            s.phase(HornPhase.IDLE, source, "before the hand reaches the bell");
        }).after(5, () -> s.phase(HornPhase.IDLE, source, "before the lever is down")).after(1, () -> {
            s.phase(HornPhase.ONESHOT, source, "after the pull");
            equal(1, other.starts(source).size(), "rings someone else hears");
        }).after(40, () -> {
            equal(1, other.starts(source).size(), "rings of a tap");
            for (TestPlayer viewer : List.of(player, other)) {
                equal(List.of(Stage.RAISE, Stage.PULL, Stage.LOWER), viewer.received(BikeBellGesturePayload.class).stream()
                        .filter(p -> p.playerId() == player.entity.getId()).map(BikeBellGesturePayload::stage).toList(), "gestures seen");
            }
        }).end();
    }

    private static void bulbs(Scene s) {
        TestPlayer player = s.player(8, 1, 5), other = s.player(8, 1, 7);
        for (InteractionHand hand : InteractionHand.values()) player.hold(hand, item(HornDefinitions.BULB_HORN));
        s.after(5, () -> {
            other.forget();
            player.use(InteractionHand.MAIN_HAND);
            equal(1, honks(player, other).size(), "honks at once");
            player.send(new BulbReleasePayload());
        }).after(5, () -> equal(1, honks(player, other).size(), "honks before the second beat")).after(1, () -> {
            equal(List.of(InteractionHand.MAIN_HAND, InteractionHand.OFF_HAND), honks(player, other).stream().map(BulbHonkPayload::hand).toList(), "hands");
            that(honks(player, other).stream().allMatch(BulbHonkPayload::dual), "the pair is not one");
        }).after(30, () -> {
            equal(2, honks(player, other).size(), "honks after letting go");
            other.forget();
            player.use(InteractionHand.MAIN_HAND);
        });
        for (int i = 0; i < 6; i++) s.after(4, () -> player.use(InteractionHand.MAIN_HAND)); // what the game does while the button is down
        s.after(2, () -> {
            equal(5, honks(player, other).size(), "honks in 26 ticks of holding, one every 6");
            player.send(new BulbReleasePayload());
        }).end();
    }

    private static void bulbSettings(Scene s) {
        TestPlayer pair = s.player(8, 1, 5), single = s.player(8, 1, 6), other = s.player(8, 1, 7);
        for (InteractionHand hand : InteractionHand.values()) pair.hold(hand, item(HornDefinitions.BULB_HORN));
        single.hold(InteractionHand.MAIN_HAND, item(HornDefinitions.BULB_HORN));
        s.after(5, () -> {
            s.config(Map.of("antispam.disabledHorns", List.of("bulb_horn")));
            pair.use(InteractionHand.MAIN_HAND);
        }).after(10, () -> {
            equal(0, honks(pair, other).size(), "honks of a disabled horn");
            pair.send(new BulbReleasePayload());
            s.config(Map.of("antispam.disabledHorns", List.of(), "antispam.clickCooldownTicks", 10));
        });
        // Clicking on every tick does not hurry the clock. Each player has one of their own.
        for (int tick = 0; tick <= 20; tick++) {
            int now = tick;
            s.after(1, () -> {
                pair.use(InteractionHand.MAIN_HAND);
                if (now >= 3) single.use(InteractionHand.MAIN_HAND);
            });
        }
        s.after(0, () -> {
            equal(List.of(10, 10, 10), honks(pair, other).stream().map(BulbHonkPayload::interval).toList(), "honks of a pair in 20 ticks");
            equal(List.of(12, 12), honks(single, other).stream().map(BulbHonkPayload::interval).toList(), "honks of one in 17 ticks");
            for (TestPlayer player : List.of(pair, single)) player.send(new BulbReleasePayload());
        }).after(30, () -> {
            other.forget();
            s.config(Map.of("antispam.clickCooldownTicks", 16));
        });
        for (int tick = 0; tick <= 20; tick++) s.after(1, () -> single.use(InteractionHand.MAIN_HAND));
        s.after(0, () -> {
            equal(List.of(16, 16), honks(single, other).stream().map(BulbHonkPayload::interval).toList(), "honks of one with a longer cooldown");
            single.send(new BulbReleasePayload());
        }).end();
    }

    private static void interrupted(Scene s) {
        TestPlayer other = s.player(8, 1, 9);
        TestPlayer empties = s.player(6, 1, 5), swaps = s.player(7, 1, 5), dies = s.player(8, 1, 5), watches = s.player(9, 1, 5), lost = s.player(10, 1, 5);
        List<TestPlayer> all = List.of(empties, swaps, dies, watches, lost);
        for (TestPlayer player : all) for (InteractionHand hand : InteractionHand.values()) player.hold(hand, item(HornDefinitions.BULB_HORN));
        s.after(5, () -> all.forEach(player -> player.use(InteractionHand.MAIN_HAND))).after(2, () -> {
            for (TestPlayer player : all) equal(1, honks(player, other).size(), "honks at once");
            empties.hold(InteractionHand.OFF_HAND, ItemStack.EMPTY);
            swaps.hold(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
            dies.entity.setHealth(0);
            watches.entity.setGameMode(GameType.SPECTATOR);
        }).after(30, () -> {
            for (TestPlayer player : List.of(empties, swaps, dies, watches)) equal(1, honks(player, other).size(), "honks after it was interrupted");
            equal(2, honks(lost, other).size(), "honks when the client says nothing more");
        }).end();
    }

    private static List<BulbHonkPayload> honks(TestPlayer player, TestPlayer seenBy) {
        return seenBy.received(BulbHonkPayload.class).stream().filter(p -> p.playerId() == player.entity.getId()).toList();
    }
}
