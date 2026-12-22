package com.radaeli.create_horns.showcase;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.contraptions.glue.SuperGlueEntity;
import com.simibubi.create.content.trains.track.TrackShape;
import com.simibubi.create.content.trains.track.TrackBlock;

import com.radaeli.create_horns.registry.HornDefinitions;

/**
 * Fixed geometry of the {@code /horns_bench} site: a straight track along +Z, a station, one carriage built
 * next to the station and, for the trackside variant, a grid of horns. Everything sits at constant world
 * coordinates so every capture sees the same scene and cleanup works after a restart.
 */
final class BenchSite {
    static final int X = 12_000;
    static final int Y = 150;
    static final int Z = 12_000;

    private static final int TRACK_HALF = 128;
    private static final int STATION_Z = Z - 100;
    /**
     * Create looks for the first bogey one block past the station's target track, so that is where the carriage
     * starts; it extends towards +Z.
     */
    private static final int CARRIAGE_Z = STATION_Z + 1;
    private static final int SECOND_BOGEY_OFFSET = 18;
    private static final int HORN_ROW = 5;

    private BenchSite() {}

    static BlockPos stationPos() {
        return new BlockPos(X - 2, Y, STATION_Z);
    }

    /** Where a standing player watches the train, beside the middle of the track. */
    static Vec3 standingSpot() {
        return new Vec3(X - 5.5, Y, Z + 0.5);
    }

    static void forceChunks(ServerLevel level, boolean forced) {
        ChunkPos min = new ChunkPos(new BlockPos(X - 16, Y, Z - TRACK_HALF - 16));
        ChunkPos max = new ChunkPos(new BlockPos(X + 32, Y, Z + TRACK_HALF + 16));
        for (int cx = min.x; cx <= max.x; cx++) {
            for (int cz = min.z; cz <= max.z; cz++) {
                level.setChunkForced(cx, cz, forced);
            }
        }
    }

    static void clear(ServerLevel level) {
        for (SuperGlueEntity glue : level.getEntitiesOfClass(SuperGlueEntity.class,
                new AABB(X - 8, Y - 1, Z - TRACK_HALF, X + 24, Y + 8, Z + TRACK_HALF))) {
            glue.discard();
        }
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        // The floor (Y - 1) stays so that stopping never drops the player.
        for (int y = Y + 6; y >= Y; y--) {
            for (int x = X - 8; x <= X + 24; x++) {
                for (int z = Z - TRACK_HALF; z <= Z + TRACK_HALF; z++) {
                    if (!level.getBlockState(cursor.set(x, y, z)).isAir()) {
                        level.setBlock(cursor, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                    }
                }
            }
        }
    }

    /** Floor, track and station. The carriage comes later, once the station has a track graph. */
    static void buildTrack(ServerLevel level) {
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int x = X - 8; x <= X + 24; x++) {
            for (int z = Z - TRACK_HALF; z <= Z + TRACK_HALF; z++) {
                level.setBlock(cursor.set(x, Y - 1, z), Blocks.SMOOTH_STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
        BlockState track = AllBlocks.TRACK.getDefaultState().setValue(TrackBlock.SHAPE, TrackShape.ZO);
        for (int z = Z - TRACK_HALF; z <= Z + TRACK_HALF; z++) {
            level.setBlock(new BlockPos(X, Y, z), track, Block.UPDATE_ALL);
        }

        BlockPos station = stationPos();
        level.setBlock(station, AllBlocks.TRACK_STATION.getDefaultState(), Block.UPDATE_ALL);
        BlockEntity be = level.getBlockEntity(station);
        if (be == null) throw new IllegalStateException("Track station has no block entity");
        CompoundTag tag = be.saveWithoutMetadata(level.registryAccess());
        tag.put("TargetTrack", NbtUtils.writeBlockPos(new BlockPos(X, Y, STATION_Z).subtract(station)));
        tag.putBoolean("TargetDirection", true); // assembles towards +Z
        be.loadWithComponents(tag, level.registryAccess());
        be.setChanged();
    }

    /** Bogeys, a 5-wide deck with a seat and controls, {@code horns} horn blocks and the super glue. */
    static void buildCarriage(ServerLevel level, int horns) {
        BlockState bogey = AllBlocks.SMALL_BOGEY.getDefaultState()
                .setValue(BlockStateProperties.HORIZONTAL_AXIS, Direction.Axis.Z);
        level.setBlock(new BlockPos(X, Y + 1, CARRIAGE_Z), bogey, Block.UPDATE_ALL);
        level.setBlock(new BlockPos(X, Y + 1, CARRIAGE_Z + SECOND_BOGEY_OFFSET), bogey, Block.UPDATE_ALL);

        for (int x = X - 2; x <= X + 2; x++) {
            for (int z = CARRIAGE_Z - 1; z <= CARRIAGE_Z + 22; z++) {
                level.setBlock(new BlockPos(x, Y + 2, z), Blocks.SMOOTH_STONE.defaultBlockState(), Block.UPDATE_ALL);
            }
        }
        level.setBlock(new BlockPos(X, Y + 3, CARRIAGE_Z + 20),
                AllBlocks.SEATS.get(DyeColor.WHITE).getDefaultState(), Block.UPDATE_ALL);
        level.setBlock(new BlockPos(X, Y + 3, CARRIAGE_Z + 21), AllBlocks.TRAIN_CONTROLS.getDefaultState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH), Block.UPDATE_ALL);

        for (int i = 0; i < horns; i++) {
            // A single horn sits mid-deck; a full load fills 5 x 20.
            BlockPos pos = horns == 1 ? new BlockPos(X, Y + 3, CARRIAGE_Z + 10)
                    : new BlockPos(X - 2 + i % HORN_ROW, Y + 3, CARRIAGE_Z + i / HORN_ROW);
            placeHorn(level, pos);
        }

        level.addFreshEntity(new SuperGlueEntity(level,
                new AABB(X - 2, Y + 1, CARRIAGE_Z - 1, X + 3, Y + 4, CARRIAGE_Z + 23)));
    }

    /** Horns fixed beside the middle of the track (10 columns every other block when there are 100). */
    static List<BlockPos> buildTracksideHorns(ServerLevel level, int horns) {
        List<BlockPos> placed = new ArrayList<>();
        for (int i = 0; i < horns; i++) {
            BlockPos pos = horns == 1 ? new BlockPos(X + 5, Y, Z)
                    : new BlockPos(X + 5 + 2 * (i % 10), Y, Z - 9 + 2 * (i / 10));
            placeHorn(level, pos);
            placed.add(pos);
        }
        return placed;
    }

    private static void placeHorn(ServerLevel level, BlockPos pos) {
        StudioBuilder.placeHornBlock(level, HornDefinitions.DIESEL_TRAIN_HORN.id(), pos, Direction.WEST);
    }
}
