package com.radaeli.create_horns;

import java.util.*;

import com.radaeli.create_horns.api.*;
import com.radaeli.create_horns.compat.*;
import com.radaeli.create_horns.compat.VehicleHornSessions.Channel;
import com.radaeli.create_horns.compat.create.*;
import com.radaeli.create_horns.compat.network.VehicleHornPayload;
import com.radaeli.create_horns.content.*;
import com.radaeli.create_horns.server.HornService;
import com.simibubi.create.content.contraptions.*;
import com.simibubi.create.content.trains.entity.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;

import static com.radaeli.create_horns.registry.HornDefinitions.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class VehicleTest extends HornFixture {
    @ParameterizedTest
    @ValueSource(strings = {"expired","dismounted","logout","dimension"})
    void sessionLifetime(String reason) {
        var p = player(1);
        when(level.players()).thenReturn(List.of());
        var event = mock(ServerTickEvent.Post.class);
        var server = mock(MinecraftServer.class);
        var players = mock(PlayerList.class);
        when(event.getServer()).thenReturn(server);
        when(server.getPlayerList()).thenReturn(players);
        when(players.getPlayer(p.getUUID())).thenReturn(p);
        var targets = List.of(new VehicleHornSessions.Target(source, Vec3.ZERO, SCOOTER_BEEP.id(), 1));
        VehicleHornSessions.press(p, Channel.VEHICLE_KEY, targets, player -> !reason.equals("dismounted"));
        time = 5;
        VehicleHornSessions.press(p, Channel.VEHICLE_KEY, targets, player -> true);
        time = 9;
        VehicleHornSessions.onServerTick(event);
        assertTrue(HornService.isHeld(level, source));
        time = 10;
        switch (reason) {
            case "logout" -> when(players.getPlayer(p.getUUID())).thenReturn(null);
            case "dimension" -> when(p.level()).thenReturn(null);
            case "expired" -> {
                time = 25;
                VehicleHornSessions.onServerTick(event);
                assertTrue(HornService.isHeld(level, source));
                time++;
            }
        }
        VehicleHornSessions.onServerTick(event);
        assertFalse(VehicleHornSessions.isHolding(p, Channel.VEHICLE_KEY));
        assertFalse(HornService.isHeld(level, source));
    }

    @ParameterizedTest
    @ValueSource(booleans = {true,false})
    void placedRedstoneAndKey(boolean redstoneFirst) {
        var p = player(1);
        when(level.players()).thenReturn(List.of());
        var be = placed(SCOOTER_BEEP);
        be.updateRedstone(true);
        VehicleHornSessions.press(p, Channel.VEHICLE_KEY, List.of(VehicleHornSessions.Target.of(be)), player -> true);
        advance(12);
        if (redstoneFirst) be.updateRedstone(false);
        else VehicleHornSessions.release(p, Channel.VEHICLE_KEY);
        assertTrue(HornService.isHeld(level, be.source()));
        if (redstoneFirst) VehicleHornSessions.release(p, Channel.VEHICLE_KEY);
        else be.updateRedstone(false);
        assertEquals(HornPhase.RELEASE, HornService.phase(level, be.source()));
    }

    private void mount(AbstractContraptionEntity entity, int id) {
        var contraption = mock(Contraption.class);
        var back = BuiltInRegistries.BLOCK.get(SHIP_FOGHORN.id()).defaultBlockState().setValue(LargeHornBlock.PART, HornPart.BACK);
        var front = LargeHornBlock.partnerPos(BlockPos.ZERO, back);
        when(entity.getContraption()).thenReturn(contraption);
        when(contraption.getBlocks()).thenReturn(Map.of(
                BlockPos.ZERO, new StructureBlockInfo(BlockPos.ZERO, back, null),
                front, new StructureBlockInfo(front, back.setValue(LargeHornBlock.PART, HornPart.FRONT), null)));
        when(entity.getId()).thenReturn(id);
        when(entity.getUUID()).thenReturn(UUID.randomUUID());
        when(entity.isAlive()).thenReturn(true);
        when(entity.toGlobalVector(any(), eq(1f))).thenReturn(new Vec3(id, 0, 0));
        when(level.getEntity(id)).thenReturn(entity);
        assertEquals(1, ContraptionHorns.horns(entity).size());
    }

    @Test
    void controlledVehicleOnlyAndMovingAnchor() {
        var p = player(1);
        when(level.players()).thenReturn(List.of());
        var v = mock(AbstractContraptionEntity.class);
        mount(v, 7);
        var key = ContraptionHorns.source(v, BlockPos.ZERO);
        var down = new VehicleHornPayload(true, 7);
        VehicleHornKeyHandler.handle(p, new VehicleHornPayload(true, 8));
        VehicleHornKeyHandler.handle(p, down);
        assertFalse(VehicleHornSessions.isHolding(p, Channel.VEHICLE_KEY));
        var driver = Optional.of(p.getUUID());
        when(v.getControllingPlayer()).thenReturn(driver);
        when(p.distanceToSqr(v)).thenReturn(128d * 128);
        VehicleHornKeyHandler.handle(p, down);
        assertFalse(HornsApi.isActive(level, key));
        when(p.distanceToSqr(v)).thenReturn(127d * 127);
        VehicleHornKeyHandler.handle(p, down);
        assertTrue(HornService.isHeld(level, key));
        assertEquals(new Vec3(7, 0, 0), HornService.position(level, key));
        var moved = new Vec3(-8, 7, 90);
        when(v.toGlobalVector(any(), eq(1f))).thenReturn(moved);
        advance(4);
        assertEquals(moved, HornService.position(level, key));
        when(v.isAlive()).thenReturn(false);
        advance(1);
        assertFalse(HornsApi.isActive(level, key));
        VehicleHornKeyHandler.handle(p, new VehicleHornPayload(false, 7));
        assertFalse(VehicleHornHolds.isHeld(level, key));
    }

    @ParameterizedTest
    @CsvSource({"true,60,true","false,60,false","true,68,false","true,101,false"})
    void arrivalFlagIsConsumedOnce(boolean armed, double distance, boolean expected) {
        var train = mock(Train.class);
        train.id = UUID.randomUUID();
        train.navigation = mock(Navigation.class);
        var carriage = mock(Carriage.class);
        carriage.train = train;
        var v = mock(CarriageContraptionEntity.class);
        when(v.getCarriage()).thenReturn(carriage);
        when(v.position()).thenReturn(Vec3.ZERO);
        mount(v, 7);
        var key = ContraptionHorns.source(v, BlockPos.ZERO);
        try (var lookup = mockStatic(ContraptionHorns.class, CALLS_REAL_METHODS);
             var api = mockStatic(HornsApi.class)) {
            train.carriages = List.of();
            lookup.when(() -> ContraptionHorns.carriageEntities(level, train)).thenReturn(List.of(v));
            train.navigation.announceArrival = armed;
            TrainHornEvents.observe(level, v);
            time++;
            train.navigation.announceArrival = false;
            train.navigation.distanceToDestination = distance;
            TrainHornEvents.observe(level, v);
            TrainHornEvents.observe(level, v);
            TrainHornEvents.onLevelTick(tick);
            time++;
            TrainHornEvents.observe(level, v);
            TrainHornEvents.onLevelTick(tick);
            api.verify(() -> HornsApi.start(level, key, new Vec3(7, 0, 0), SHIP_FOGHORN.id(), 1, HornTrigger.CLICK), times(expected ? 1 : 0));
        }
    }

    @Test
    void manualWhistleAndKeyShareBothCarriages() {
        var p = player(1);
        when(level.players()).thenReturn(List.of());
        var train = mock(Train.class);
        train.id = UUID.randomUUID();
        var a = mock(CarriageContraptionEntity.class);
        var b = mock(CarriageContraptionEntity.class);
        mount(a, 7);
        mount(b, 8);
        a.trainId = b.trainId = train.id;
        b.carriageIndex = 1;
        var keys = List.of(ContraptionHorns.source(a, BlockPos.ZERO), ContraptionHorns.source(b, BlockPos.ZERO));
        train.carriages = List.of();
        try (var lookup = mockStatic(ContraptionHorns.class, CALLS_REAL_METHODS)) {
            lookup.when(() -> ContraptionHorns.train(level, train.id)).thenReturn(train);
            lookup.when(() -> ContraptionHorns.carriageEntities(level, train)).thenReturn(List.of(a,b));
            TrainHornEvents.onWhistle(p, train.id, true);
            assertFalse(VehicleHornSessions.isHolding(p, Channel.TRAIN_WHISTLE));
            var driver = Optional.of(p.getUUID());
            when(a.getControllingPlayer()).thenReturn(driver);
            TrainHornEvents.onWhistle(p, train.id, true);
            for (var key : keys) assertTrue(HornService.isHeld(level, key));
            VehicleHornKeyHandler.handle(p, new VehicleHornPayload(true, 7));
            TrainHornEvents.onWhistle(p, train.id, false);
            for (var key : keys) assertTrue(HornService.isHeld(level, key));
            VehicleHornKeyHandler.handle(p, new VehicleHornPayload(false, 7));
            for (var key : keys) assertFalse(HornService.isHeld(level, key));
        }
    }
}
