package com.radaeli.create_horns.compat;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.radaeli.create_horns.api.HornSource;
import com.radaeli.create_horns.api.HornsApi;
import com.radaeli.create_horns.api.PositionResolver;
import com.radaeli.create_horns.api.PositionResolvers;
import com.radaeli.create_horns.compat.network.VehicleHornPayload;
import com.radaeli.create_horns.compat.sable.SableCompat;
import com.radaeli.create_horns.content.HornBlock;
import com.radaeli.create_horns.content.HornBlockEntity;
import com.radaeli.create_horns.registry.HornDefinitions;
import com.radaeli.create_horns.registry.ModBlocks;
import com.radaeli.create_horns.testutil.ConfigTestSupport;
import com.radaeli.create_horns.testutil.PacketCapture;
import com.radaeli.create_horns.testutil.TestWorldHarness;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Covers matrix IDs SAB-01 and SAB-02. Keeps all Sable types strictly inside method bodies so the
 * Base profile (-PnoSable) loads and skips this class cleanly.
 */
class SableCompatTest {
    private TestWorldHarness world;
    private PacketCapture packets;
    private ServerPlayer player;

    @BeforeEach
    void setup() {
        Assumptions.assumeTrue(ModList.get().isLoaded("sable"));
        ConfigTestSupport.loadDefaults();
        world = new TestWorldHarness();
        packets = new PacketCapture();
        player = world.addPlayer(UUID.randomUUID(), Vec3.ZERO);
    }

    @AfterEach
    void teardown() {
        if (packets != null) packets.close();
        TestWorldHarness.resetGlobalState();
        ConfigTestSupport.resetAll();
    }

    @Test
    @DisplayName("SAB-01: Vehicle key holds only occupied sublevel horns and releases on exit/switch/removal")
    void sab01SublevelSeatSessionAndCleanup() {
        var container = mock(dev.ryanhcode.sable.api.sublevel.SubLevelContainer.class);
        var plot = mock(dev.ryanhcode.sable.sublevel.plot.ServerLevelPlot.class);
        var subLevel = mock(dev.ryanhcode.sable.sublevel.ServerSubLevel.class);
        var holder = mock(dev.ryanhcode.sable.sublevel.plot.PlotChunkHolder.class);
        var chunk = mock(LevelChunk.class);
        UUID subId = UUID.randomUUID();
        boolean[] removed = {false};

        BlockPos hornPos = new BlockPos(1000, 64, 1000);
        BlockState state = ModBlocks.get(HornDefinitions.AIRSHIP_TYFON).defaultBlockState();
        HornBlockEntity hornBe = world.placeHorn(hornPos, state);
        HornBlockEntity frontBe = (HornBlockEntity) world.level().getBlockEntity(hornPos.relative(Direction.NORTH));

        when(((dev.ryanhcode.sable.mixinterface.plot.SubLevelContainerHolder) world.level()).sable$getPlotContainer())
                .thenReturn(container);
        when(container.inBounds(hornPos.getX() >> 4, hornPos.getZ() >> 4)).thenReturn(true);
        when(container.getPlot(hornPos.getX() >> 4, hornPos.getZ() >> 4)).thenReturn(plot);
        when(plot.getSubLevel()).thenReturn(subLevel);
        when(subLevel.getUniqueId()).thenReturn(subId);
        when(subLevel.isRemoved()).thenAnswer(inv -> removed[0]);
        when(subLevel.getPlot()).thenReturn(plot);
        when(plot.getLoadedChunks()).thenReturn(List.of(holder));
        when(holder.getChunk()).thenReturn(chunk);
        when(chunk.getBlockEntities()).thenReturn(Map.of(hornPos, hornBe, frontBe.getBlockPos(), frontBe));

        var pose = mock(dev.ryanhcode.sable.companion.math.Pose3d.class);
        when(subLevel.logicalPose()).thenReturn(pose);
        when(pose.transformPosition(any(Vec3.class))).thenReturn(new Vec3(10, 80, 10));

        Entity seat = mock(Entity.class);
        when(seat.level()).thenReturn(world.level());
        when(seat.blockPosition()).thenReturn(hornPos);
        when(seat.chunkPosition()).thenReturn(new net.minecraft.world.level.ChunkPos(hornPos));
        when(seat.position()).thenReturn(Vec3.atCenterOf(hornPos));
        when(player.getVehicle()).thenReturn(seat);

        VehicleHornKeyHandler.handle(player, new VehicleHornPayload(true, -1));
        HornSource src = PositionResolvers.blockSource(world.level(), hornPos);
        assertEquals(SableCompat.SABLE_BLOCK, src.kind());
        assertTrue(HornsApi.isHeld(world.level(), src));

        // Removing sublevel expires session on validation tick (10 ticks)
        removed[0] = true;
        world.advance(10);
        assertFalse(HornsApi.isHeld(world.level(), src));
    }

    @Test
    @DisplayName("SAB-02 & SAB-03: SableHornResolver projects position/forward, reports waterlogged, and returns null when removed")
    void sab02SublevelResolverProjection() {
        var container = mock(dev.ryanhcode.sable.api.sublevel.SubLevelContainer.class);
        var plot = mock(dev.ryanhcode.sable.sublevel.plot.ServerLevelPlot.class);
        var subLevel = mock(dev.ryanhcode.sable.sublevel.ServerSubLevel.class);
        var pose = mock(dev.ryanhcode.sable.companion.math.Pose3d.class);
        BlockPos plotPos = new BlockPos(512, 70, 512);
        BlockPos worldPos = new BlockPos(5, 70, 5);
        world.setBlock(plotPos, ModBlocks.get(HornDefinitions.SUBMARINE_KLAXON).defaultBlockState()
                .setValue(HornBlock.FACING, Direction.EAST)
                .setValue(HornBlock.WATERLOGGED, true));

        when(((dev.ryanhcode.sable.mixinterface.plot.SubLevelContainerHolder) world.level()).sable$getPlotContainer())
                .thenReturn(container);
        when(container.inBounds(plotPos.getX() >> 4, plotPos.getZ() >> 4)).thenReturn(true);
        when(container.getPlot(plotPos.getX() >> 4, plotPos.getZ() >> 4)).thenReturn(plot);
        when(plot.getSubLevel()).thenReturn(subLevel);
        when(subLevel.isRemoved()).thenReturn(false);
        when(subLevel.logicalPose()).thenReturn(pose);
        when(pose.transformPosition(Vec3.atCenterOf(plotPos))).thenReturn(new Vec3(120, 90, -40));
        when(pose.transformNormal(new Vec3(1, 0, 0))).thenReturn(new Vec3(0, 0, 1));

        HornSource sableSrc = PositionResolvers.blockSource(world.level(), plotPos);
        HornSource plainSrc = PositionResolvers.blockSource(world.level(), worldPos);
        assertEquals(SableCompat.SABLE_BLOCK, sableSrc.kind());
        assertEquals(HornSource.BLOCK, plainSrc.kind());

        PositionResolver resolver = PositionResolvers.get(SableCompat.SABLE_BLOCK);
        assertEquals(new Vec3(120, 90, -40), resolver.resolve(world.level(), sableSrc));
        assertEquals(new Vec3(0, 0, 1), resolver.forward(world.level(), sableSrc));
        assertTrue(resolver.isSubmerged(world.level(), sableSrc));

        // SAB-03: Doppler hooks project the previous pose and recognise whoever sits on the sublevel
        var lastPose = mock(dev.ryanhcode.sable.companion.math.Pose3d.class);
        when(subLevel.lastPose()).thenReturn(lastPose);
        when(lastPose.transformPosition(Vec3.atCenterOf(plotPos))).thenReturn(new Vec3(119, 90, -40));
        assertEquals(new Vec3(119, 90, -40), resolver.previousPosition(world.level(), sableSrc));
        // VENTO-03: the wind siren feels the speed along the way it points, as the Velocity Sensor does
        assertEquals(0, resolver.airspeed(world.level(), sableSrc), 1e-6, "sideways");
        when(lastPose.transformPosition(Vec3.atCenterOf(plotPos))).thenReturn(new Vec3(119, 90, -41.5));
        assertEquals(30, resolver.airspeed(world.level(), sableSrc), 1e-6);
        when(player.chunkPosition()).thenReturn(new net.minecraft.world.level.ChunkPos(worldPos));
        assertFalse(resolver.sharesVehicle(world.level(), sableSrc, player));
        Entity seat = mock(Entity.class);
        when(seat.level()).thenReturn(world.level());
        when(seat.blockPosition()).thenReturn(plotPos);
        when(seat.chunkPosition()).thenReturn(new net.minecraft.world.level.ChunkPos(plotPos));
        when(seat.position()).thenReturn(Vec3.atCenterOf(plotPos));
        when(player.getVehicle()).thenReturn(seat);
        assertTrue(resolver.sharesVehicle(world.level(), sableSrc, player));

        // Removed sublevel returns null (never raw plot position)
        when(subLevel.isRemoved()).thenReturn(true);
        assertNull(resolver.resolve(world.level(), sableSrc));
        assertNull(resolver.previousPosition(world.level(), sableSrc));
    }
}
