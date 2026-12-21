package com.radaeli.create_horns;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.radaeli.create_horns.api.HornSource;
import com.radaeli.create_horns.api.HornTrigger;
import com.radaeli.create_horns.api.HornsApi;
import com.radaeli.create_horns.api.PositionResolvers;
import com.radaeli.create_horns.compat.VehicleHornHolds;
import com.radaeli.create_horns.compat.loconautics.LoconauticsCompat;
import com.radaeli.create_horns.content.HornBlockEntity;
import com.radaeli.create_horns.registry.HornDefinitions;
import com.lycoris.loconautics.common.sable.SubLevelBlocks;
import com.lycoris.loconautics.common.sable.SubLevelData;
import com.lycoris.loconautics.content.analogcontroller.TrainHorn;
import com.lycoris.loconautics.trainphysics.TrainConsist;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.math.Pose3d;
import dev.ryanhcode.sable.mixinterface.plot.SubLevelContainerHolder;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.plot.LevelPlot;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class LoconauticsCompatTest {
    private final BlockPos pos = new BlockPos(4, 70, 8);
    private final HornSource source = HornSource.block(pos);
    private ServerLevel level;
    private HornBlockEntity horn;
    private long time;

    @BeforeEach
    void setup() {
        org.junit.jupiter.api.Assumptions.assumeTrue(ModList.get().isLoaded("loconautics"));
        level = mock(ServerLevel.class);
        horn = mock(HornBlockEntity.class);
        when(level.dimension()).thenReturn(Level.OVERWORLD);
        when(level.getGameTime()).thenAnswer(call -> time);
        when(level.isLoaded(pos)).thenReturn(true);
        when(level.getBlockEntity(pos)).thenReturn(horn);
        when(horn.controller()).thenReturn(horn);
        when(horn.definition()).thenReturn(HornDefinitions.DIESEL_TRAIN_HORN);
        when(horn.source()).thenReturn(source);
        when(horn.getBlockPos()).thenReturn(pos);
        when(horn.controllerPos()).thenReturn(pos);
        when(horn.noteIndex()).thenReturn(2);
    }

    @AfterEach
    void clear() {
        VehicleHornHolds.clear();
        if (ModList.get().isLoaded("loconautics")) LoconauticsCompat.onStopped(null);
    }

    @Test
    void allOptionalMixinsApplyToTheirActualTargets() throws Exception {
        for (String name : new String[] {
                "com.lycoris.loconautics.content.analogcontroller.TrainHorn",
                "com.lycoris.loconautics.content.schedule.ArrivalChime",
                "com.lycoris.loconautics.content.boiler.firebox.BoilerWhistles"}) {
            assertTrue(Arrays.stream(Class.forName(name).getDeclaredMethods())
                    .anyMatch(method -> method.getName().contains("createHorns$")), name);
        }
    }

    @Test
    void trainWithoutCreateWhistlesFindsAHornAndSoundsConnectedCarriages() {
        Cases.trainWithoutCreateWhistles(level, pos, source, horn, () -> time, t -> time = t);
    }

    private static final class Cases {
        static void trainWithoutCreateWhistles(ServerLevel level, BlockPos pos, HornSource source, HornBlockEntity horn,
                                               java.util.function.LongSupplier getTime, java.util.function.LongConsumer setTime) {
        var container = mock(SubLevelContainer.class);
        var plot = mock(LevelPlot.class);
        var first = mock(ServerSubLevel.class);
        var second = mock(ServerSubLevel.class);
        var pose = mock(Pose3d.class);
        UUID firstId = UUID.randomUUID(), secondId = UUID.randomUUID();
        when(((SubLevelContainerHolder) level).sable$getPlotContainer()).thenReturn(container);
        when(container.getPlot(anyInt(), anyInt())).thenReturn(plot);
        when(plot.getSubLevel()).thenReturn(first);
        when(first.getUniqueId()).thenReturn(firstId);
        when(first.logicalPose()).thenReturn(pose);
        when(second.logicalPose()).thenReturn(pose);
        when(pose.transformPosition(any(Vec3.class))).thenAnswer(call -> call.getArgument(0));
        when(pose.transformPosition(any(org.joml.Vector3d.class))).thenAnswer(call -> call.getArgument(0));
        BlockPos farPos = pos.offset(20, 0, 0);
        HornBlockEntity farHorn = mock(HornBlockEntity.class);
        when(farHorn.getBlockPos()).thenReturn(farPos);
        when(farHorn.controllerPos()).thenReturn(farPos);
        when(farHorn.definition()).thenReturn(HornDefinitions.DIESEL_TRAIN_HORN);
        when(farHorn.source()).thenReturn(HornSource.block(farPos));
        var uncoupled = mock(ServerSubLevel.class);
        UUID uncoupledId = UUID.randomUUID();
        BlockPos uncoupledPos = pos.offset(40, 0, 0);
        HornBlockEntity uncoupledHorn = mock(HornBlockEntity.class);
        when(uncoupledHorn.getBlockPos()).thenReturn(uncoupledPos);
        when(uncoupledHorn.controllerPos()).thenReturn(uncoupledPos);
        when(uncoupledHorn.definition()).thenReturn(HornDefinitions.DIESEL_TRAIN_HORN);
        when(uncoupledHorn.source()).thenReturn(HornSource.block(uncoupledPos));
        try (var consists = mockStatic(TrainConsist.class); var data = mockStatic(SubLevelData.class);
             var blocks = mockStatic(SubLevelBlocks.class); var api = mockStatic(HornsApi.class);
             var positions = mockStatic(PositionResolvers.class)) {
            consists.when(() -> TrainConsist.connectedSubLevels(level, firstId)).thenReturn(Set.of(firstId, secondId));
            data.when(() -> SubLevelData.resolve(level, firstId)).thenReturn(first);
            data.when(() -> SubLevelData.resolve(level, secondId)).thenReturn(second);
            data.when(() -> SubLevelData.resolve(level, uncoupledId)).thenReturn(uncoupled);
            blocks.when(() -> SubLevelBlocks.findAll(first, HornBlockEntity.class)).thenReturn(List.of(horn));
            blocks.when(() -> SubLevelBlocks.findAll(second, HornBlockEntity.class)).thenReturn(List.of(farHorn));
            blocks.when(() -> SubLevelBlocks.findAll(uncoupled, HornBlockEntity.class)).thenReturn(List.of(uncoupledHorn));
            BlockPos controls = pos.offset(-2, 0, 0);
            assertEquals(pos, TrainHorn.nearestWhistle(level, controls));
            LoconauticsCompat.soundConsist(level, controls, true);
            assertTrue(VehicleHornHolds.isHeld(level, source));
            assertTrue(VehicleHornHolds.isHeld(level, farHorn.source()));
            assertFalse(VehicleHornHolds.isHeld(level, uncoupledHorn.source()));
            setTime.accept(10);
            LoconauticsCompat.soundConsist(level, controls, false);
            assertFalse(VehicleHornHolds.isHeld(level, source));
            assertFalse(VehicleHornHolds.isHeld(level, farHorn.source()));
        }
        }
    }

    @Test
    void repeatedKeepalivesSustainAndReleaseAtTheSelectedNoteAndWorldPosition() {
        try (var api = mockStatic(HornsApi.class); var positions = mockStatic(PositionResolvers.class)) {
            Vec3 world = new Vec3(12, 80, 16);
            positions.when(() -> PositionResolvers.resolve(level, source)).thenReturn(world);
            api.when(() -> HornsApi.isActive(level, source)).thenReturn(true);
            LoconauticsCompat.blow(level, pos, true);
            time = 5;
            LoconauticsCompat.blow(level, pos, true);
            api.verify(() -> HornsApi.start(level, source, world, HornDefinitions.DIESEL_TRAIN_HORN.id(), 2, HornTrigger.HELD), times(1));
            time = 10;
            LoconauticsCompat.blow(level, pos, false);
            api.verify(() -> HornsApi.release(level, source, false));
            assertFalse(VehicleHornHolds.isHeld(level, source));
        }
    }

    @Test
    void lostInputExpiresAndAnIndependentHolderKeepsSounding() {
        try (var api = mockStatic(HornsApi.class); var positions = mockStatic(PositionResolvers.class)) {
            api.when(() -> HornsApi.isActive(level, source)).thenReturn(true);
            LoconauticsCompat.blow(level, pos, true);
            Object other = new Object();
            VehicleHornHolds.hold(level, source, pos.getCenter(), HornDefinitions.DIESEL_TRAIN_HORN.id(), 2, other);
            time = 21;
            LoconauticsCompat.onTick(null);
            api.verify(() -> HornsApi.release(level, source, false), never());
            VehicleHornHolds.release(level, source, other, false);
            api.verify(() -> HornsApi.release(level, source, false));
        }
    }

    @Test
    void arrivalIsASinglePulseAndDoesNotInterruptAHeldHorn() {
        try (var api = mockStatic(HornsApi.class); var positions = mockStatic(PositionResolvers.class)) {
            LoconauticsCompat.arrival(level, pos);
            api.verify(() -> HornsApi.start(level, source, pos.getCenter(), HornDefinitions.DIESEL_TRAIN_HORN.id(), 2, HornTrigger.CLICK));
            api.when(() -> HornsApi.isHeld(level, source)).thenReturn(true);
            LoconauticsCompat.arrival(level, pos);
            api.verify(() -> HornsApi.start(level, source, pos.getCenter(), HornDefinitions.DIESEL_TRAIN_HORN.id(), 2, HornTrigger.CLICK), times(1));
        }
    }

    @Test
    void boilerWhistlesDeduplicatesPoweredHornsAndPreservesRedstoneOnRelease() {
        BlockPos boilerA = pos.west();
        BlockPos fireboxB = pos.south();
        var boiler = new com.lycoris.loconautics.content.boiler.BoilerStructure(
                boilerA, List.of(fireboxB), List.of(boilerA), null, null, null, null, List.of(), 1f, 1f, 0);
        when(horn.isPowered()).thenReturn(true);

        java.util.Set<BlockPos> found = new java.util.HashSet<>();
        LoconauticsCompat.addPoweredHorns(level, boiler, found);
        assertEquals(Set.of(pos), found);

        // Unpowered horn is excluded
        when(horn.isPowered()).thenReturn(false);
        found.clear();
        LoconauticsCompat.addPoweredHorns(level, boiler, found);
        assertTrue(found.isEmpty());

        // Releasing Loconautics hold while redstone is powered drops hold without releasing horn
        when(horn.isPowered()).thenReturn(true);
        try (var api = mockStatic(HornsApi.class); var positions = mockStatic(PositionResolvers.class)) {
            LoconauticsCompat.blow(level, pos, true);
            LoconauticsCompat.blow(level, pos, false);
            api.verify(() -> HornsApi.release(any(), any(), anyBoolean()), never());
            assertFalse(VehicleHornHolds.isHeld(level, source));
        }
    }

    @Test
    void arrivalIgnoresFrontHalfOfLargeHornAndUnloadedBlocks() {
        BlockPos frontPos = pos.north();
        HornBlockEntity frontPart = mock(HornBlockEntity.class);
        when(level.isLoaded(frontPos)).thenReturn(true);
        when(level.getBlockEntity(frontPos)).thenReturn(frontPart);
        when(frontPart.controller()).thenReturn(horn);

        BlockPos unloadedPos = pos.east(50);
        when(level.isLoaded(unloadedPos)).thenReturn(false);

        try (var api = mockStatic(HornsApi.class); var positions = mockStatic(PositionResolvers.class)) {
            LoconauticsCompat.arrival(level, frontPos);
            LoconauticsCompat.arrival(level, unloadedPos);
            api.verifyNoInteractions();
            verify(level, never()).getBlockEntity(unloadedPos);
        }
    }
}
