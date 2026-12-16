package com.radaeli.create_horns.showcase;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.phys.AABB;

import com.radaeli.create_horns.content.HornBlock;
import com.radaeli.create_horns.content.HornPart;
import com.radaeli.create_horns.content.LargeHornBlock;

/**
 * Constructs the 4x3 white quartz studio grid (predominantly Smooth Quartz cyclorama walls + subtle
 * Quartz Pillar/Chiseled accents + open-air SE sunlight for Complementary Reimagined High).
 */
public final class StudioBuilder {
    private static final int HALF_WIDTH = 12;
    private static final int FLOOR_FRONT = 12;
    private static final int WALL_HEIGHT = 16; // Tall enough for 9:16 vertical shots without clipping sky

    private StudioBuilder() {}

    public static void buildStudio(ServerLevel level) {
        configureEnvironment(level);
        clearNonPlayerEntities(level);
        for (ShowcaseScenes.Bay bay : ShowcaseScenes.BAYS) {
            buildBay(level, bay);
        }
        buildRangeBay(level);
    }

    public static void configureEnvironment(ServerLevel level) {
        GameRules rules = level.getGameRules();
        rules.getRule(GameRules.RULE_DAYLIGHT).set(false, level.getServer());
        rules.getRule(GameRules.RULE_WEATHER_CYCLE).set(false, level.getServer());
        rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, level.getServer());
        rules.getRule(GameRules.RULE_DOFIRETICK).set(false, level.getServer());
        rules.getRule(GameRules.RULE_RANDOMTICKING).set(0, level.getServer());
        level.setDayTime(ShowcaseScenes.STUDIO_TIME_OF_DAY);
        level.setWeatherParameters(1_000_000, 0, false, false);
    }

    private static void clearNonPlayerEntities(ServerLevel level) {
        int maxX = ShowcaseScenes.ORIGIN_X + 3 * ShowcaseScenes.BAY_SPACING + 20;
        int maxZ = ShowcaseScenes.ORIGIN_Z + 3 * ShowcaseScenes.BAY_SPACING + 20;
        AABB mainGrid = new AABB(
                ShowcaseScenes.ORIGIN_X - 20, ShowcaseScenes.ORIGIN_Y - 10, ShowcaseScenes.ORIGIN_Z - 20,
                maxX, ShowcaseScenes.ORIGIN_Y + 40, maxZ
        );
        int ry = ShowcaseScenes.rangeY(level);
        AABB rangeRunway = new AABB(
                ShowcaseScenes.RANGE_X - 150, ry - 10, ShowcaseScenes.RANGE_Z - 20,
                ShowcaseScenes.RANGE_X + 150, ry + 50,
                ShowcaseScenes.RANGE_Z + ShowcaseScenes.RANGE_RUNWAY_LENGTH + 20
        );
        for (Entity entity : level.getEntities((Entity) null, mainGrid, e -> !(e instanceof Player))) {
            entity.discard();
        }
        for (Entity entity : level.getEntities((Entity) null, rangeRunway, e -> !(e instanceof Player))) {
            entity.discard();
        }
    }

    private static void buildBay(ServerLevel level, ShowcaseScenes.Bay bay) {
        int cx = bay.centerX();
        int cy = bay.centerY();
        int cz = bay.centerZ();

        int backWallZ = bay.mountType() == ShowcaseScenes.MountType.WALL_SOUTH ? cz - 1 : cz - 6;
        int floorMinZ = backWallZ - 1;
        int floorMaxZ = cz + FLOOR_FRONT;

        BlockState air = Blocks.AIR.defaultBlockState();
        BlockState smoothQuartz = Blocks.SMOOTH_QUARTZ.defaultBlockState();
        BlockState quartzPillar = Blocks.QUARTZ_PILLAR.defaultBlockState();
        BlockState chiseledQuartz = Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState();
        BlockState quartzBlock = Blocks.QUARTZ_BLOCK.defaultBlockState();
        BlockState coveStair = Blocks.SMOOTH_QUARTZ_STAIRS.defaultBlockState()
                .setValue(StairBlock.FACING, Direction.NORTH)
                .setValue(StairBlock.HALF, Half.BOTTOM);

        // 1. Clear airspace cleanly above the bay
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int x = cx - HALF_WIDTH; x <= cx + HALF_WIDTH; x++) {
            for (int z = floorMinZ; z <= floorMaxZ; z++) {
                for (int y = cy + 1; y <= cy + WALL_HEIGHT + 4; y++) {
                    cursor.set(x, y, z);
                    if (!level.getBlockState(cursor).isAir()) {
                        level.setBlock(cursor, air, Block.UPDATE_CLIENTS);
                    }
                }
            }
        }

        // 2. Solid white Smooth Quartz floor + subfloor (prevents any light leak from below)
        for (int x = cx - HALF_WIDTH; x <= cx + HALF_WIDTH; x++) {
            for (int z = floorMinZ; z <= floorMaxZ; z++) {
                level.setBlock(cursor.set(x, cy - 1, z), smoothQuartz, Block.UPDATE_CLIENTS);
                boolean perimeter = x == cx - HALF_WIDTH || x == cx + HALF_WIDTH || z == floorMaxZ;
                level.setBlock(cursor.set(x, cy, z), perimeter ? quartzBlock : smoothQuartz, Block.UPDATE_CLIENTS);
            }
        }

        // 3. Tall white Smooth Quartz cyclorama back wall (skipped for LOGO_PEDESTAL to give a clear sky backdrop)
        if (bay.mountType() != ShowcaseScenes.MountType.LOGO_PEDESTAL) {
            for (int x = cx - HALF_WIDTH; x <= cx + HALF_WIDTH; x++) {
                for (int y = cy + 1; y <= cy + WALL_HEIGHT; y++) {
                    // Subtle architectural quartz pillar pilasters far from center (outside 9:16 crop but nice in wide views)
                    boolean pilaster = (x == cx - 8 || x == cx + 8);
                    BlockState wallBlock = pilaster ? quartzPillar : smoothQuartz;
                    level.setBlock(cursor.set(x, y, backWallZ), wallBlock, Block.UPDATE_CLIENTS);
                }
                // Cyclorama cove at base of back wall
                level.setBlock(cursor.set(x, cy + 1, backWallZ + 1), coveStair, Block.UPDATE_CLIENTS);
            }
        }

        // 4. Mount-specific architectural plinth / mounting block
        switch (bay.mountType()) {
            case WALL_SOUTH -> {
                // Clean flush mounting block directly behind the horn (chiseled quartz subtle studio detail)
                level.setBlock(cursor.set(cx, cy + 3, backWallZ), chiseledQuartz, Block.UPDATE_CLIENTS);
            }
            case FLOOR_UP -> {
                // Sleek 3x3 stepped white quartz pedestal (1 block high)
                buildPedestal(level, cx - 1, cx + 1, cz - 1, cz + 1, cy + 1, smoothQuartz, chiseledQuartz, cx, cz);
            }
            case FLOOR_TWO_BLOCK_SOUTH -> {
                // Sleek 3x4 stepped white quartz pedestal for 2-block Colossal horns
                buildPedestal(level, cx - 1, cx + 1, cz - 1, cz + 2, cy + 1, smoothQuartz, smoothQuartz, cx, cz);
            }
            case LOGO_PEDESTAL -> {
                // Clean flush 1x2 Smooth Quartz pedestal (2 blocks tall) matching the square logo reference framing
                level.setBlock(cursor.set(cx, cy + 1, cz), smoothQuartz, Block.UPDATE_CLIENTS);
                level.setBlock(cursor.set(cx, cy + 1, cz + 1), smoothQuartz, Block.UPDATE_CLIENTS);
                level.setBlock(cursor.set(cx, cy + 2, cz), smoothQuartz, Block.UPDATE_CLIENTS);
                level.setBlock(cursor.set(cx, cy + 2, cz + 1), smoothQuartz, Block.UPDATE_CLIENTS);
            }
            case RANGE_STAGE -> {}
        }

        // 5. Place the horn block(s)
        placeHorn(level, bay);
    }

    /**
     * Builds the dedicated grounded white quartz range plaza/runway far west of the main studio grid.
     * Sits flush with the terrain surface, 289 blocks wide (+/-144 blocks, 3x wider floor) with a
     * 36-block-tall (2x height) edge-to-edge Smooth Quartz cyclorama back wall so zero edges or terrain ever appear.
     */
    public static void buildRangeBay(ServerLevel level) {
        int cx = ShowcaseScenes.RANGE_X;
        int cy = ShowcaseScenes.rangeY(level);
        int cz = ShowcaseScenes.RANGE_Z;
        int backWallZ = cz - 6;
        int runwayEndZ = cz + ShowcaseScenes.RANGE_RUNWAY_LENGTH;
        int floorHalfW = 144; // 289 blocks wide (3x wider)
        int rangeWallHeight = 36; // 2x taller cyclorama back wall
        int minY = level.getMinBuildHeight() + 1;

        BlockState air = Blocks.AIR.defaultBlockState();
        BlockState smoothQuartz = Blocks.SMOOTH_QUARTZ.defaultBlockState();
        BlockState quartzPillar = Blocks.QUARTZ_PILLAR.defaultBlockState();
        BlockState chiseledQuartz = Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState();
        BlockState quartzBricks = Blocks.QUARTZ_BRICKS.defaultBlockState();
        BlockState quartzBlock = Blocks.QUARTZ_BLOCK.defaultBlockState();
        BlockState coveStair = Blocks.SMOOTH_QUARTZ_STAIRS.defaultBlockState()
                .setValue(StairBlock.FACING, Direction.NORTH)
                .setValue(StairBlock.HALF, Half.BOTTOM);

        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        int laneHalfW = 8;

        // 1. Extra-wide grounded Smooth Quartz plaza floor (289 blocks wide, flush on terrain)
        for (int z = backWallZ - 1; z <= runwayEndZ; z++) {
            int dist = z - cz;
            boolean major25 = (dist > 0 && dist % 25 == 0);
            boolean klaxonMax64 = (dist == 64);
            int clearTopY = (z <= cz + 14) ? (cy + rangeWallHeight + 4) : (cy + 16);

            for (int x = cx - floorHalfW; x <= cx + floorHalfW; x++) {
                // Clear any terrain/foliage above the grounded studio floor
                for (int y = cy + 1; y <= clearTopY; y++) {
                    cursor.set(x, y, z);
                    if (!level.getBlockState(cursor).isAir()) {
                        level.setBlock(cursor, air, Block.UPDATE_CLIENTS);
                    }
                }

                // Grounded subfloor: fill downward into any hollow/dip up to 8 blocks so nothing can ever float
                for (int dy = 1; dy <= 8 && cy - dy >= minY; dy++) {
                    cursor.set(x, cy - dy, z);
                    if (level.getBlockState(cursor).isSolid()) {
                        if (dy == 1) {
                            level.setBlock(cursor, smoothQuartz, Block.UPDATE_CLIENTS);
                        }
                        break;
                    }
                    level.setBlock(cursor, smoothQuartz, Block.UPDATE_CLIENTS);
                }

                // Main floor surface (pure white Smooth Quartz with subtle architectural distance lane stripes)
                int absDx = Math.abs(x - cx);
                BlockState floor = smoothQuartz;
                if (dist >= 13 && absDx <= laneHalfW) {
                    if (absDx == laneHalfW) {
                        floor = (major25 || klaxonMax64) ? chiseledQuartz : quartzBlock;
                    } else if (klaxonMax64) {
                        floor = chiseledQuartz;
                    } else if (major25) {
                        floor = quartzBricks;
                    }
                }
                level.setBlock(cursor.set(x, cy, z), floor, Block.UPDATE_CLIENTS);
            }

            // Low quartz pillar side bollards along the central lane at 25m, 50m, 64m (3rd), 75m (4th), 100m
            if (dist >= 13 && (major25 || klaxonMax64)) {
                level.setBlock(cursor.set(cx - laneHalfW, cy + 1, z), quartzPillar, Block.UPDATE_CLIENTS);
                level.setBlock(cursor.set(cx + laneHalfW, cy + 1, z), quartzPillar, Block.UPDATE_CLIENTS);
            }
        }

        // 2. Full-width 289x36 Smooth Quartz cyclorama back wall
        for (int x = cx - floorHalfW; x <= cx + floorHalfW; x++) {
            boolean pilaster = (x != cx && Math.abs(x - cx) % 16 == 0);
            BlockState wallBlock = pilaster ? quartzPillar : smoothQuartz;
            for (int y = cy + 1; y <= cy + rangeWallHeight; y++) {
                level.setBlock(cursor.set(x, y, backWallZ), wallBlock, Block.UPDATE_CLIENTS);
            }
            level.setBlock(cursor.set(x, cy + 1, backWallZ + 1), coveStair, Block.UPDATE_CLIENTS);
        }

        // 3. Shared white quartz gallery plinth supporting both horns side by side
        buildPedestal(level, cx - 3, cx + 3, cz - 2, cz + 2, cy + 1, smoothQuartz, smoothQuartz, cx, cz);

        // Clean 2-block mounting pillar behind the left Tier 2 Klaxon so it stands at eye level next to the Foghorn
        BlockPos klaxonPos = ShowcaseScenes.rangeT2Pos(cy);
        BlockPos klaxonMount = klaxonPos.north();
        level.setBlock(klaxonMount.below(), quartzPillar, Block.UPDATE_CLIENTS);
        level.setBlock(klaxonMount, chiseledQuartz, Block.UPDATE_CLIENTS);

        // 4. Place both horns (Tier 2 Klaxon on the left, Tier 4 Ship Foghorn on the right)
        placeHornBlock(level, ShowcaseScenes.RANGE_T2_ID, klaxonPos, Direction.SOUTH);
        placeHornBlock(level, ShowcaseScenes.RANGE_T4_ID, ShowcaseScenes.rangeT4Pos(cy), Direction.SOUTH);
    }

    private static void buildPedestal(ServerLevel level, int minX, int maxX, int minZ, int maxZ, int y,
                                      BlockState main, BlockState centerBlock, int cx, int cz) {
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                BlockState state = (x == cx && z == cz) ? centerBlock : main;
                level.setBlock(cursor.set(x, y, z), state, Block.UPDATE_CLIENTS);
            }
        }
        // Clean beveled smooth_quartz_stairs trim around the plinth
        for (int x = minX; x <= maxX; x++) {
            level.setBlock(cursor.set(x, y, minZ - 1), stair(Direction.SOUTH), Block.UPDATE_CLIENTS);
            level.setBlock(cursor.set(x, y, maxZ + 1), stair(Direction.NORTH), Block.UPDATE_CLIENTS);
        }
        for (int z = minZ; z <= maxZ; z++) {
            level.setBlock(cursor.set(minX - 1, y, z), stair(Direction.EAST), Block.UPDATE_CLIENTS);
            level.setBlock(cursor.set(maxX + 1, y, z), stair(Direction.WEST), Block.UPDATE_CLIENTS);
        }
        // Corner slabs for crisp gallery finish
        BlockState slab = Blocks.SMOOTH_QUARTZ_SLAB.defaultBlockState();
        level.setBlock(cursor.set(minX - 1, y, minZ - 1), slab, Block.UPDATE_CLIENTS);
        level.setBlock(cursor.set(maxX + 1, y, minZ - 1), slab, Block.UPDATE_CLIENTS);
        level.setBlock(cursor.set(minX - 1, y, maxZ + 1), slab, Block.UPDATE_CLIENTS);
        level.setBlock(cursor.set(maxX + 1, y, maxZ + 1), slab, Block.UPDATE_CLIENTS);
    }

    private static BlockState stair(Direction facing) {
        return Blocks.SMOOTH_QUARTZ_STAIRS.defaultBlockState()
                .setValue(StairBlock.FACING, facing)
                .setValue(StairBlock.HALF, Half.BOTTOM);
    }

    public static void placeHorn(ServerLevel level, ShowcaseScenes.Bay bay) {
        if (bay.mountType() == ShowcaseScenes.MountType.RANGE_STAGE) {
            int ry = ShowcaseScenes.rangeY(level);
            placeHornBlock(level, ShowcaseScenes.RANGE_T2_ID, ShowcaseScenes.rangeT2Pos(ry), Direction.SOUTH);
            placeHornBlock(level, ShowcaseScenes.RANGE_T4_ID, ShowcaseScenes.rangeT4Pos(ry), Direction.SOUTH);
            return;
        }
        placeHornBlock(level, bay.hornId(), bay.hornPos(), bay.facing());
    }

    public static void placeHornBlock(ServerLevel level, net.minecraft.resources.ResourceLocation hornId, BlockPos pos, Direction facing) {
        Block block = BuiltInRegistries.BLOCK.get(hornId);
        if (block instanceof LargeHornBlock) {
            BlockState back = block.defaultBlockState()
                    .setValue(LargeHornBlock.FACING, facing)
                    .setValue(LargeHornBlock.PART, HornPart.BACK);
            BlockState front = block.defaultBlockState()
                    .setValue(LargeHornBlock.FACING, facing)
                    .setValue(LargeHornBlock.PART, HornPart.FRONT);
            // Use UPDATE_KNOWN_SHAPE on the first block so updateShape does not break it before front is placed
            level.setBlock(pos, back, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            level.setBlock(pos.relative(facing), front, Block.UPDATE_ALL);
        } else if (block instanceof HornBlock) {
            BlockState state = block.defaultBlockState()
                    .setValue(HornBlock.FACING, facing)
                    .setValue(HornBlock.WATERLOGGED, false);
            level.setBlock(pos, state, Block.UPDATE_ALL);
        }
    }
}
