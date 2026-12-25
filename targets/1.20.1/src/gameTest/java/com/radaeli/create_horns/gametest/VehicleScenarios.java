package com.radaeli.create_horns.gametest;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.Create;
import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import com.simibubi.create.content.contraptions.actors.trainControls.ControlsBlock;
import com.simibubi.create.content.contraptions.bearing.BearingBlock;
import com.simibubi.create.content.contraptions.bearing.MechanicalBearingBlockEntity;
import com.simibubi.create.content.contraptions.glue.SuperGlueEntity;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlock;
import com.simibubi.create.content.trains.entity.CarriageContraptionEntity;
import com.simibubi.create.content.trains.entity.Train;
import com.simibubi.create.content.trains.station.StationBlockEntity;
import com.simibubi.create.content.trains.track.ITrackBlock;
import com.simibubi.create.content.trains.track.TrackBlock;
import com.simibubi.create.content.trains.track.TrackShape;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import com.radaeli.create_horns.api.HornDefinition;
import com.radaeli.create_horns.api.HornPhase;
import com.radaeli.create_horns.api.HornSource;
import com.radaeli.create_horns.api.HornsApi;
import com.radaeli.create_horns.api.PositionResolvers;
import com.radaeli.create_horns.compat.VehicleHornHolds;
import com.radaeli.create_horns.compat.VehicleHornSessions;
import com.radaeli.create_horns.compat.VehicleHornSessions.Channel;
import com.radaeli.create_horns.compat.VehicleHornSessions.Target;
import com.radaeli.create_horns.compat.create.ContraptionHorns;
import com.radaeli.create_horns.compat.network.TrainWhistlePayload;
import com.radaeli.create_horns.compat.network.VehicleHornPayload;
import com.radaeli.create_horns.content.HornBlock;
import com.radaeli.create_horns.content.HornBlockEntity;
import com.radaeli.create_horns.content.HornPart;
import com.radaeli.create_horns.content.LargeHornBlock;
import com.radaeli.create_horns.network.HornPositionsPayload;
import com.radaeli.create_horns.registry.HornDefinitions;
import com.radaeli.create_horns.registry.ModBlocks;
import com.radaeli.create_horns.tuning.BlastStyle;
import com.radaeli.create_horns.tuning.HornTuning;
import com.radaeli.create_horns.tuning.HornTuning.Mood;

import static com.radaeli.create_horns.gametest.Check.equal;
import static com.radaeli.create_horns.gametest.Check.that;

/** Horns on contraptions and trains that Create itself assembles and moves. */
final class VehicleScenarios {
    private static final int NOTE = HornTuning.DEFAULT.encode();

    private VehicleScenarios() {}

    static void register(HornGameTests suite) {
        suite.add("vei_03_sessions_end", h -> sessions(new Scene(h)));
        suite.add("vei_04_inputs_share_a_horn", h -> holds(new Scene(h)));
        suite.add("vei_01_vei_02_vei_05_vei_07_turning_contraption", h -> contraption(new Scene(h)));
        suite.add("shared", "tre_01_tre_02_train", 400, h -> train(new Scene(h)));
    }

    // --- inputs ---

    private static void sessions(Scene s) {
        TestPlayer driver = s.player(8, 1, 5), leaves = s.player(8, 1, 6);
        HornDefinition horn = HornDefinitions.KLAXON_HORN;
        HornSource silent = Scene.anywhere(), invalid = Scene.anywhere(), gone = Scene.anywhere();
        boolean[] seated = {true};
        // Sessions advance at the end of a tick, after these steps.
        s.after(0, () -> {
            press(s, driver, Channel.VEHICLE_KEY, silent, horn, () -> true);
            press(s, driver, Channel.TRAIN_WHISTLE, invalid, horn, () -> seated[0]);
            press(s, leaves, Channel.VEHICLE_KEY, gone, horn, () -> true);
        }).after(5, () -> {
            driver.send(new VehicleHornPayload(true, -1)); // what the client repeats while the key is down
            driver.send(new TrainWhistlePayload(UUID.randomUUID(), true));
            seated[0] = false;
            leaves.leave();
        }).after(1, () -> that(!HornsApi.isHeld(s.level, gone), "held by someone who left")).after(5, () -> {
            that(!VehicleHornSessions.isHolding(driver.entity, Channel.TRAIN_WHISTLE), "held by someone who got up");
            that(!HornsApi.isHeld(s.level, invalid), "held by someone who got up");
        }).after(15, () -> {
            that(VehicleHornSessions.isHolding(driver.entity, Channel.VEHICLE_KEY), "ended 20 ticks after the last word of the client");
        }).after(1, () -> {
            that(!VehicleHornSessions.isHolding(driver.entity, Channel.VEHICLE_KEY), "goes on 21 ticks after the last word of the client");
            that(!HornsApi.isHeld(s.level, silent), "held without a session");
        }).end();
    }

    private static void press(Scene s, TestPlayer player, Channel channel, HornSource source, HornDefinition horn, java.util.function.BooleanSupplier valid) {
        VehicleHornSessions.press(player.entity, channel, List.of(new Target(source, s.center(8, 1, 8), horn.id(), NOTE)), p -> valid.getAsBoolean());
    }

    private static void holds(Scene s) {
        TestPlayer driver = s.player(8, 1, 5), other = s.player(8, 1, 6);
        HornSource shared = Scene.anywhere(), toot = Scene.anywhere();
        Vec3 pos = s.center(8, 1, 8);
        HornDefinition horn = HornDefinitions.DIESEL_TRAIN_HORN;
        Object a = new Object(), b = new Object(), key = new Object();
        BlockPos[] placed = {s.at(3, 1, 10), s.at(12, 1, 10)};
        TestPlayer[] keys = {driver, other};
        HornBlockEntity[] horns = new HornBlockEntity[2];
        for (int i = 0; i < 2; i++) horns[i] = s.horn(HornDefinitions.SCOOTER_BEEP, placed[i]);
        int once = HornTuning.DEFAULT.with(BlastStyle.SHORT).encode();
        s.after(2, () -> {
            VehicleHornHolds.hold(s.level, shared, pos, horn.id(), NOTE, a);
            VehicleHornHolds.hold(s.level, shared, pos, horn.id(), NOTE, b);
            for (int i = 0; i < 2; i++) {
                s.power(placed[i].north(), true);
                VehicleHornSessions.press(keys[i].entity, Channel.VEHICLE_KEY, List.of(Target.of(horns[i])), p -> true);
            }
        });
        for (int i = 0; i < 60; i++) s.after(1, () -> {
            VehicleHornHolds.hold(s.level, toot, pos, HornDefinitions.SCOOTER_BEEP.id(), once, key); // a holder may repeat itself
            for (TestPlayer player : keys) player.send(new VehicleHornPayload(true, -1));
        });
        s.after(0, () -> {
            equal(1, driver.starts(toot).size(), "toots of one hold");
            VehicleHornHolds.release(s.level, toot, key, false);
            VehicleHornHolds.release(s.level, shared, a, false);
            s.phase(HornPhase.SUSTAIN, shared, "one of two let go");
            VehicleHornHolds.release(s.level, shared, b, false);
            s.phase(HornPhase.RELEASE, shared, "both let go");

            s.power(placed[0].north(), false);
            other.send(new VehicleHornPayload(false, -1));
            for (HornBlockEntity be : horns) that(HornsApi.isHeld(s.level, be.source()), "the key and redstone cut each other");
            driver.send(new VehicleHornPayload(false, -1));
            s.power(placed[1].north(), false);
            for (HornBlockEntity be : horns) s.phase(HornPhase.RELEASE, be.source(), "neither the key nor redstone");
        }).end();
    }

    // --- a contraption on a bearing ---

    private static void contraption(Scene s) {
        TestPlayer player = s.player(8, 1, 1), passenger = s.player(8, 1, 2);
        BlockPos parked = s.at(1, 1, 1);
        s.horn(HornDefinitions.KLAXON_HORN, parked);
        BlockPos bearing = s.at(8, 2, 8), anchor = bearing.above();
        BlockPos hornAt = anchor.offset(3, 1, 0), leverAt = anchor.offset(2, 1, 0), foghornAt = anchor.offset(-3, 1, 0);
        HornTuning tuning = new HornTuning(Mood.DARK, 19, BlastStyle.NORMAL);
        s.set(bearing, AllBlocks.MECHANICAL_BEARING.getDefaultState().setValue(BearingBlock.FACING, Direction.UP));
        for (int x = -3; x <= 3; x++) s.set(anchor.offset(x, 0, 0), Blocks.OAK_PLANKS.defaultBlockState());
        s.set(leverAt, Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.FLOOR));
        s.horn(ModBlocks.get(HornDefinitions.KLAXON_HORN).defaultBlockState().setValue(HornBlock.FACING, Direction.UP), hornAt);
        BlockState foghorn = ModBlocks.get(HornDefinitions.SHIP_FOGHORN).defaultBlockState().setValue(LargeHornBlock.FACING, Direction.NORTH);
        s.horn(foghorn, foghornAt).setTuning(tuning);
        s.level.addFreshEntity(new SuperGlueEntity(s.level, SuperGlueEntity.span(anchor.offset(-3, 0, 0), hornAt)));
        AbstractContraptionEntity[] found = new AbstractContraptionEntity[1];
        HornSource[] sources = new HornSource[2];
        BlockPos hornIn = hornAt.subtract(anchor), leverIn = leverAt.subtract(anchor), foghornIn = foghornAt.subtract(anchor);
        s.after(2, () -> s.set(bearing.below(), AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(CreativeMotorBlock.FACING, Direction.UP))).until(() -> {
            var entities = s.level.getEntitiesOfClass(AbstractContraptionEntity.class, new AABB(bearing).inflate(4));
            equal(1, entities.size(), "contraptions");
            found[0] = entities.get(0);
        }).after(5, () -> {
            AbstractContraptionEntity entity = found[0];
            equal(2, ContraptionHorns.horns(entity).size(), "horns on the contraption");
            sources[0] = ContraptionHorns.source(entity, hornIn);
            sources[1] = ContraptionHorns.source(entity, foghornIn);
            that(!HornsApi.isActive(s.level, sources[0]), "sounds with nothing");

            that(entity.handlePlayerInteraction(player.entity, leverIn, Direction.UP, InteractionHand.MAIN_HAND), "the lever cannot be used");
        }).after(1, () -> {
            that(HornsApi.isHeld(s.level, sources[0]), "a lever on the contraption does not hold the horn");
            player.forget();
        }).after(20, () -> {
            Vec3 pos = found[0].toGlobalVector(Vec3.atCenterOf(hornIn), 1);
            that(pos.distanceTo(Vec3.atCenterOf(hornAt)) > 1, "the contraption does not turn");
            equal(pos, PositionResolvers.resolve(s.level, sources[0]), "position of the horn");
            var updates = player.received(HornPositionsPayload.class).stream().flatMap(p -> p.updates().stream())
                    .filter(u -> u.source().equals(sources[0])).toList();
            that(updates.size() >= 4, "only " + updates.size() + " positions in 20 ticks");
            that(updates.get(updates.size() - 1).velocity().length() > 0.1, "the horn is sent as if it stood still");
            found[0].handlePlayerInteraction(player.entity, leverIn, Direction.UP, InteractionHand.MAIN_HAND);
        }).after(1, () -> {
            that(!HornsApi.isHeld(s.level, sources[0]), "the lever does not let go of the horn");

            that(found[0].handlePlayerInteraction(player.entity, foghornIn.north(), Direction.UP, InteractionHand.MAIN_HAND), "the horn cannot be clicked");
            that(HornsApi.isActive(s.level, sources[1]), "a click on the front of the foghorn does nothing");
            equal(tuning.encode(), player.starts(sources[1]).get(0).note(), "tuning on the contraption");
            HornsApi.stop(s.level, sources[1]);

            int id = found[0].getId();
            player.send(new VehicleHornPayload(true, id));
            that(!HornsApi.isHeld(s.level, sources[1]), "the key works without the controls");
            found[0].setControllingPlayer(player.entity.getUUID());
            player.send(new VehicleHornPayload(true, id));
            for (HornSource source : sources) that(HornsApi.isHeld(s.level, source), "the key does not hold every horn");
            player.send(new VehicleHornPayload(false, id));
            for (HornSource source : sources) that(!HornsApi.isHeld(s.level, source), "the key does not let go");

            // Only who drives this one, from less than 128 blocks away.
            passenger.send(new VehicleHornPayload(true, id));
            that(!HornsApi.isHeld(s.level, sources[1]), "the key works for someone else");
            player.send(new VehicleHornPayload(true, passenger.entity.getId()));
            player.send(new VehicleHornPayload(true, Integer.MAX_VALUE));
            that(!HornsApi.isHeld(s.level, sources[1]), "the key works on something that is no vehicle");
            Vec3 stood = player.entity.position();
            player.moveTo(found[0].position().add(0, 0, 128));
            player.send(new VehicleHornPayload(true, id));
            that(!HornsApi.isHeld(s.level, sources[1]), "the key works 128 blocks away");
            player.moveTo(found[0].position().add(0, 0, 127));
            player.send(new VehicleHornPayload(true, id));
            that(HornsApi.isHeld(s.level, sources[1]), "the key does not work 127 blocks away");
            that(!HornsApi.isActive(s.level, HornSource.block(parked)), "the key sounds a horn that is not on the vehicle");
            player.send(new VehicleHornPayload(false, id));
            player.moveTo(stood);

            found[0].handlePlayerInteraction(player.entity, leverIn, Direction.UP, InteractionHand.MAIN_HAND);
        }).after(2, () -> {
            that(HornsApi.isHeld(s.level, sources[0]), "the lever does not hold the horn again");
            ((MechanicalBearingBlockEntity) s.level.getBlockEntity(bearing)).disassemble();
            s.set(bearing.below(), Blocks.AIR.defaultBlockState());
        }).after(2, () -> {
            for (HornSource source : sources) s.phase(HornPhase.IDLE, source, "on a contraption that is gone");
            // The contraption turned, so the horn may be on any side.
            int backs = 0, fronts = 0;
            for (BlockPos pos : BlockPos.betweenClosed(s.at(0, 0, 0), s.at(15, 8, 15))) {
                BlockState state = s.level.getBlockState(pos);
                if (!(state.getBlock() instanceof LargeHornBlock)) continue;
                if (state.getValue(LargeHornBlock.PART) == HornPart.FRONT) {
                    fronts++;
                    continue;
                }
                backs++;
                equal(tuning, s.hornAt(pos).tuning(), "tuning after the contraption");
            }
            equal(1, backs, "backs of the foghorn");
            equal(1, fronts, "fronts of the foghorn");
        }).end();
    }

    // --- a train ---

    private static void train(Scene s) {
        TestPlayer driver = s.player(2, 1, 8);
        int middle = 8;
        for (int z = 0; z < 16; z++) {
            s.set(s.at(middle, 0, z), Blocks.STONE.defaultBlockState());
            s.set(s.at(middle, 1, z), AllBlocks.TRACK.getDefaultState().setValue(TrackBlock.SHAPE, TrackShape.ZO));
        }
        BlockPos target = s.at(middle, 1, 1), stationAt = s.at(middle - 3, 1, 1);
        s.set(stationAt.below(), Blocks.STONE.defaultBlockState());
        CarriageContraptionEntity[] carriage = new CarriageContraptionEntity[1];
        Train[] train = new Train[1];
        long[] tooted = new long[1];
        BlockPos bogey = target.south().above();
        BlockPos[] horns = {bogey.above(2), bogey.above(2).south(3)};
        HornSource[] sources = new HornSource[2];
        s.after(5, () -> {
            ItemStack station = AllBlocks.TRACK_STATION.asStack();
            driver.hold(InteractionHand.MAIN_HAND, station);
            driver.entity.setYRot(Direction.NORTH.toYRot()); // the station goes at the end the player looks to
            driver.use(target, Direction.UP);
            driver.use(stationAt.below(), Direction.UP);
            that(s.level.getBlockEntity(stationAt) instanceof StationBlockEntity, "the station was not placed");
        }).after(10, () -> {
            StationBlockEntity station = (StationBlockEntity) s.level.getBlockEntity(stationAt);
            that(station.enterAssemblyMode(driver.entity), "the station does not assemble");
            equal(Direction.SOUTH, station.getAssemblyDirection(), "direction of the train");
            driver.hold(InteractionHand.MAIN_HAND, AllBlocks.RAILWAY_CASING.asStack());
            BlockPos under = target.south();
            BlockState track = s.level.getBlockState(under);
            that(station.trackClicked(driver.entity, InteractionHand.MAIN_HAND, (ITrackBlock) track.getBlock(), track, under), "no bogey");
            for (int z = 0; z <= 3; z++) s.set(bogey.above().south(z), AllBlocks.RAILWAY_CASING.getDefaultState());
            for (BlockPos horn : horns) s.horn(HornDefinitions.DIESEL_TRAIN_HORN, horn);
            s.set(horns[0].south(), AllBlocks.TRAIN_CONTROLS.getDefaultState().setValue(ControlsBlock.FACING, Direction.SOUTH));
            s.level.addFreshEntity(new SuperGlueEntity(s.level, SuperGlueEntity.span(bogey, horns[1])));
            station.assemble(driver.entity.getUUID());
        }).until(() -> {
            var found = s.level.getEntitiesOfClass(CarriageContraptionEntity.class, new AABB(bogey).inflate(4));
            equal(1, found.size(), "carriages");
            carriage[0] = found.get(0);
        }).after(5, () -> {
            train[0] = carriage[0].getCarriage().train;
            var mounted = ContraptionHorns.horns(carriage[0]).stream()
                    .sorted(Comparator.comparingDouble(h -> h.worldPos().distanceTo(carriage[0].position()))).toList();
            equal(2, mounted.size(), "train horns");
            for (int i = 0; i < 2; i++) sources[i] = mounted.get(i).source();
            equal(ContraptionHorns.CARRIAGE, sources[0].kind(), "kind of source");

            driver.send(new TrainWhistlePayload(train[0].id, true));
            that(!HornsApi.isActive(s.level, sources[0]), "someone who does not drive whistles");
            carriage[0].setControllingPlayer(driver.entity.getUUID());
            driver.send(new TrainWhistlePayload(UUID.randomUUID(), true));
            that(!HornsApi.isActive(s.level, sources[0]), "the whistle of another train");
            driver.send(new TrainWhistlePayload(train[0].id, true));
            for (HornSource source : sources) that(HornsApi.isHeld(s.level, source), "the whistle does not hold a train horn");
        }).after(10, () -> {
            driver.send(new TrainWhistlePayload(train[0].id, false));
            for (HornSource source : sources) that(!HornsApi.isHeld(s.level, source), "the whistle does not let go");
        }).after(60, () -> {
            // A trip long enough to be announced, called off far from the station.
            for (HornSource source : sources) s.phase(HornPhase.IDLE, source, "after the whistle");
            train[0].navigation.distanceToDestination = 90;
            train[0].navigation.announceArrival = true;
        }).after(2, () -> train[0].navigation.announceArrival = false).after(10, () -> {
            for (HornSource source : sources) s.phase(HornPhase.IDLE, source, "after a trip was called off");
            train[0].navigation.announceArrival = true;
        }).after(2, () -> {
            that(train[0].navigation.announceArrival, "Create announced it too early");
            train[0].navigation.distanceToDestination = 55;
            driver.forget();
        }).until(() -> that(HornsApi.isActive(s.level, sources[0]), "the arrival is not announced")).after(0, () -> {
            that(!HornsApi.isActive(s.level, sources[1]), "every horn toots at once");
            tooted[0] = s.level.getGameTime();
        }).until(() -> that(HornsApi.isActive(s.level, sources[1]), "the next horn does not toot")).after(0, () -> {
            // 2 ticks for each block it is farther from the front, in a straight line
            Vec3 front = carriage[0].position();
            double[] away = Stream.of(sources).mapToDouble(h -> PositionResolvers.resolve(s.level, h).distanceTo(front)).toArray();
            equal(2 * Math.round(away[1] - away[0]), s.level.getGameTime() - tooted[0], "ticks until the next horn");
        }).after(100, () -> {
            for (HornSource source : sources) equal(1, driver.starts(source).size(), "toots of an arrival");
            Create.RAILWAYS.removeTrain(train[0].id);
            carriage[0].discard();
        }).end();
    }
}
