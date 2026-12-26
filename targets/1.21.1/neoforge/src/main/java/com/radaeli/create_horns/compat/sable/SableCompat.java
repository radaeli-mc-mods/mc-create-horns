package com.radaeli.create_horns.compat.sable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.jetbrains.annotations.Nullable;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.sublevel.plot.PlotChunkHolder;

import com.radaeli.create_horns.CreateHorns;
import com.radaeli.create_horns.api.HornSource;
import com.radaeli.create_horns.api.PositionResolvers;
import com.radaeli.create_horns.compat.VehicleHornKeyHandler;
import com.radaeli.create_horns.compat.VehicleHornSessions.Target;
import com.radaeli.create_horns.compat.VehicleProvider;
import com.radaeli.create_horns.content.HornBlockEntity;

/**
 * Sable / Create Aeronautics support. Only class-loaded when {@code ModList.isLoaded("sable")}; nothing outside
 * this package references Sable types.
 */
public final class SableCompat {
    /** Horn block inside a sublevel plot: {@code pos} = plot block position. */
    public static final ResourceLocation SABLE_BLOCK = CreateHorns.id("sable_block");

    private SableCompat() {}

    public static void init() {
        PositionResolvers.register(SABLE_BLOCK, new SableHornResolver());
        // Deterministic per position: a block in the plot grid always belongs to a sublevel.
        PositionResolvers.registerBlockSourceMapper((level, pos) ->
                Sable.HELPER.isInPlotGrid(level, pos.getX() >> 4, pos.getZ() >> 4)
                        ? new HornSource(SABLE_BLOCK, pos.immutable(), -1, Optional.empty()) : null);
        VehicleHornKeyHandler.register((player, payload) -> vehicle(player));
    }

    /** The sublevel whose seat the player sits on. */
    private static @Nullable SubLevel seat(ServerPlayer player) {
        if (player.getVehicle() == null) return null;
        SubLevel subLevel = Sable.HELPER.getVehicleSubLevel(player);
        return subLevel == null || subLevel.isRemoved() ? null : subLevel;
    }

    /** The sublevel the player is seated on, with every horn in it. */
    public static VehicleProvider.@Nullable Vehicle vehicle(ServerPlayer player) {
        SubLevel subLevel = seat(player);
        if (subLevel == null) return null;
        List<Target> targets = new ArrayList<>();
        for (PlotChunkHolder holder : subLevel.getPlot().getLoadedChunks()) {
            LevelChunk chunk = holder.getChunk();
            if (chunk == null) continue;
            for (BlockEntity be : chunk.getBlockEntities().values()) {
                if (be instanceof HornBlockEntity horn && horn.definition() != null && !horn.definition().soundsWithWind(horn.noteIndex())
                        && horn.controllerPos().equals(horn.getBlockPos())) {
                    targets.add(Target.of(horn));
                }
            }
        }
        UUID id = subLevel.getUniqueId();
        return new VehicleProvider.Vehicle(targets, p -> {
            SubLevel current = seat(p);
            return current != null && id.equals(current.getUniqueId());
        });
    }
}
