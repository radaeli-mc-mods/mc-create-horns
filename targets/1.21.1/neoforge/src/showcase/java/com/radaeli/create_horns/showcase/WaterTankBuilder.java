package com.radaeli.create_horns.showcase;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Builds the showcase tank east of the comparison site. */
public final class WaterTankBuilder {
    public static final BlockPos ORIGIN = new BlockPos(96, 180, -64);
    private static final int LAST = 9;

    private WaterTankBuilder() {}

    public static void build(ServerLevel level) {
        var glass = Blocks.GLASS.defaultBlockState();
        for (int y = 0; y <= LAST; y++) {
            for (int z = 0; z <= LAST; z++) {
                for (int x = 0; x <= LAST; x++) {
                    if (x == 0 || x == LAST || y == 0 || y == LAST || z == 0 || z == LAST) {
                        level.setBlock(ORIGIN.offset(x, y, z), glass, Block.UPDATE_CLIENTS);
                    }
                }
            }
        }

        var water = Blocks.WATER.defaultBlockState();
        for (int y = 1; y < LAST; y++) {
            for (int z = 1; z < LAST; z++) {
                for (int x = 1; x < LAST; x++) {
                    level.setBlock(ORIGIN.offset(x, y, z), water, Block.UPDATE_CLIENTS);
                }
            }
        }
    }
}
