package com.radaeli.create_horns;

import java.util.List;
import java.util.UUID;

import com.radaeli.create_horns.api.*;
import com.radaeli.create_horns.compat.VehicleHornSessions;
import com.radaeli.create_horns.compat.create.TrainHornEvents;
import com.radaeli.create_horns.content.HornBlockEntity;
import com.radaeli.create_horns.server.HornService;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import org.junit.jupiter.api.*;

import static org.mockito.Mockito.*;

abstract class HornFixture {
    final ServerLevel level = mock(ServerLevel.class);
    final LevelTickEvent.Post tick = mock(LevelTickEvent.Post.class);
    final HornSource source = HornSource.fixed(UUID.randomUUID());
    long time;

    @BeforeAll
    static void serverConfig() {
        if (!com.radaeli.create_horns.config.HornsServerConfig.SPEC.isLoaded())
            net.neoforged.fml.config.ConfigTracker.INSTANCE.loadDefaultServerConfigs();
    }

    @BeforeEach
    void clock() {
        when(level.dimension()).thenReturn(Level.OVERWORLD);
        when(level.getGameTime()).thenAnswer(call -> time);
        when(tick.getLevel()).thenReturn(level);
    }

    @AfterEach
    void reset() {
        HornService.onServerStopped(null);
        VehicleHornSessions.onServerStopped(null);
        TrainHornEvents.onServerStopped(null);
    }

    void advance(int ticks) {
        for (int i = 0; i < ticks; i++) {
            time++;
            HornService.onLevelTick(tick);
        }
    }

    HornBlockEntity placed(HornDefinition horn) {
        var state = BuiltInRegistries.BLOCK.get(horn.id()).defaultBlockState();
        var be = new HornBlockEntity(BlockPos.ZERO, state);
        when(level.getBlockState(BlockPos.ZERO)).thenReturn(state);
        when(level.getBlockEntity(BlockPos.ZERO)).thenReturn(be);
        be.setLevel(level);
        return be;
    }

    ServerPlayer player(int entityId) {
        var p = mock(ServerPlayer.class);
        UUID id = UUID.randomUUID();
        when(p.getUUID()).thenReturn(id);
        when(p.getId()).thenReturn(entityId);
        when(p.serverLevel()).thenReturn(level);
        when(p.level()).thenReturn(level);
        when(p.position()).thenReturn(Vec3.ZERO);
        when(p.getEyePosition()).thenReturn(Vec3.ZERO);
        when(p.isAlive()).thenReturn(true);
        when(level.getPlayerByUUID(id)).thenReturn(p);
        when(level.getEntity(entityId)).thenReturn(p);
        when(level.players()).thenReturn(List.of(p));
        return p;
    }
}
