package com.radaeli.create_horns.showcase;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import com.radaeli.create_horns.api.HornMultiblock;
import com.radaeli.create_horns.api.HornRegistry;

/** Walkable wall with the whole catalog side by side, outside the recording bays. Viewed from the south, east is right. */
public final class ComparisonSite {
    public static final BlockPos ORIGIN = new BlockPos(0, 180, -64);
    public static final int STRIDE = 2;
    private static final int DEPTH = 12;

    private ComparisonSite() {}

    public static void build(ServerLevel level) {
        var horns = List.copyOf(HornRegistry.catalog());
        int width = horns.size() * STRIDE;
        for (int x = -1; x < width; x++) {
            boolean divider = (x + 1) % STRIDE == 0;
            for (int z = 0; z <= DEPTH; z++) {
                put(level, ORIGIN.offset(x, 0, z), divider && z <= 5 ? Blocks.LIGHT_GRAY_CONCRETE : Blocks.SMOOTH_QUARTZ);
            }
            for (int y = 1; y <= 5; y++) {
                put(level, ORIGIN.offset(x, y, 0), divider ? Blocks.QUARTZ_PILLAR : Blocks.SMOOTH_QUARTZ);
            }
        }
        for (int i = 0; i < horns.size(); i++) {
            var horn = horns.get(i);
            boolean large = horn.multiblock() == HornMultiblock.TWO_BLOCK;
            var base = ORIGIN.east(i * STRIDE);
            // The lower plinth sits forward so the wall and both mouths remain accessible.
            for (int z = 1; z <= (large ? 4 : 3); z++) {
                put(level, base.offset(0, 1, z), Blocks.SMOOTH_QUARTZ);
                if (large && z <= 2) put(level, base.offset(0, 3, z), Blocks.SMOOTH_QUARTZ);
            }
            StudioBuilder.placeHornBlock(level, horn.id(), base.offset(0, 4, 1), Direction.SOUTH);
            StudioBuilder.placeHornBlock(level, horn.id(), base.offset(0, 2, 3), large ? Direction.SOUTH : Direction.UP);
        }
    }

    private static void put(ServerLevel level, BlockPos pos, Block block) {
        level.setBlock(pos, block.defaultBlockState(), Block.UPDATE_CLIENTS);
    }

    static void visit(ServerPlayer player) {
        player.setGameMode(GameType.CREATIVE);
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
        player.teleportTo(player.serverLevel(), ORIGIN.getX() + 1, ORIGIN.getY() + 3,
                ORIGIN.getZ() + 8, 180, 13);
    }
}
