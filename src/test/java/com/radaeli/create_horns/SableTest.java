package com.radaeli.create_horns;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import com.radaeli.create_horns.api.*;
import com.radaeli.create_horns.compat.sable.SableCompat;
import com.radaeli.create_horns.content.HornBlock;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.math.Pose3d;
import dev.ryanhcode.sable.mixinterface.plot.SubLevelContainerHolder;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.plot.ServerLevelPlot;
import dev.ryanhcode.sable.sublevel.plot.PlotChunkHolder;
import net.minecraft.core.*;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static com.radaeli.create_horns.registry.HornDefinitions.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SableTest extends HornFixture {
    @Test
    void seatAndWorldProjection() {
        var p = player(1);
        assertNull(SableCompat.vehicleHorns(p));
        var seat = mock(Entity.class);
        when(seat.level()).thenReturn(level);
        when(seat.chunkPosition()).thenReturn(new ChunkPos(0, 0));
        when(p.getVehicle()).thenReturn(seat);
        var container = mock(SubLevelContainer.class);
        var plot = mock(ServerLevelPlot.class);
        var vehicle = mock(ServerSubLevel.class);
        var pose = mock(Pose3d.class);
        var holder = mock(PlotChunkHolder.class);
        var chunk = mock(LevelChunk.class);
        var be = placed(SCOOTER_BEEP);
        var pos = BlockPos.ZERO;
        var id = UUID.randomUUID();
        when(((SubLevelContainerHolder) level).sable$getPlotContainer()).thenReturn(container);
        when(container.getPlot(anyInt(), anyInt())).thenReturn(plot);
        when(plot.getSubLevel()).thenReturn(vehicle);
        when(vehicle.getUniqueId()).thenReturn(id);
        when(vehicle.getPlot()).thenReturn(plot);
        when(plot.getLoadedChunks()).thenReturn(List.of(holder));
        when(holder.getChunk()).thenReturn(chunk);
        when(chunk.getBlockEntities()).thenReturn(Map.of(pos, be));
        when(vehicle.logicalPose()).thenReturn(pose);
        when(level.isLoaded(pos)).thenReturn(true);
        when(level.getBlockState(pos)).thenReturn(be.getBlockState().setValue(HornBlock.FACING, Direction.NORTH));
        assertEquals(id, SableCompat.vehicleId(p));
        var targets = SableCompat.vehicleHorns(p);
        assertEquals(1, targets.size());
        assertEquals(be.source(), targets.getFirst().source());
        var key = new HornSource(SableCompat.SABLE_BLOCK, pos, -1, Optional.empty());
        var resolver = PositionResolvers.get(key.kind());
        var world = new Vec3(-300, 82, 1);
        when(pose.transformPosition(pos.getCenter())).thenReturn(world);
        when(pose.transformNormal(new Vec3(0, 0, -1))).thenReturn(new Vec3(2, 0, 0));
        assertEquals(world, resolver.resolve(level, key));
        assertEquals(new Vec3(1, 0, 0), resolver.forward(level, key));
        assertTrue(resolver.syncsPosition());
        when(vehicle.isRemoved()).thenReturn(true);
        assertNull(resolver.resolve(level, key));
        assertNull(SableCompat.vehicleId(p));
        assertNull(SableCompat.vehicleHorns(p));
    }
}
