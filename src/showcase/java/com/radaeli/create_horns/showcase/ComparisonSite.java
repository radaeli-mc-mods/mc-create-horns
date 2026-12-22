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
import com.radaeli.create_horns.registry.ModBlocks;

/** Walkable comparison wall outside the recording bays. Viewed from the south, east is right. */
final class ComparisonSite {
    static final BlockPos ORIGIN = new BlockPos(0, 180, -64);
    static final int STRIDE = 3;
    private static final int DEPTH = 12;

    private ComparisonSite() {}

    private static List<ModBlocks.Preview> catalog() {
        return HornRegistry.all().stream()
                .flatMap(def -> ModBlocks.PREVIEWS.stream().filter(pair -> pair.definition() == def))
                .toList();
    }

    static void build(ServerLevel level) {
        var pairs = catalog();
        int width = pairs.size() * STRIDE;
        for (int x = -1; x < width; x++) {
            boolean divider = (x + 1) % STRIDE == 0;
            for (int z = 0; z <= DEPTH; z++) {
                put(level, ORIGIN.offset(x, 0, z), divider && z <= 5 ? Blocks.LIGHT_GRAY_CONCRETE : Blocks.SMOOTH_QUARTZ);
            }
            for (int y = 1; y <= 5; y++) {
                put(level, ORIGIN.offset(x, y, 0), divider ? Blocks.QUARTZ_PILLAR : Blocks.SMOOTH_QUARTZ);
            }
        }
        for (int i = 0; i < pairs.size(); i++) {
            var pair = pairs.get(i);
            boolean large = pair.definition().multiblock() == HornMultiblock.TWO_BLOCK;
            for (int side = 0; side < 2; side++) {
                var id = side == 0 ? pair.definition().id() : pair.id();
                var base = ORIGIN.east(i * STRIDE + side);
                // The lower plinth sits forward so the wall and both mouths remain accessible.
                for (int z = 1; z <= (large ? 4 : 3); z++) {
                    put(level, base.offset(0, 1, z), Blocks.SMOOTH_QUARTZ);
                    if (large && z <= 2) put(level, base.offset(0, 3, z), Blocks.SMOOTH_QUARTZ);
                }
                StudioBuilder.placeHornBlock(level, id, base.offset(0, 4, 1), Direction.SOUTH);
                StudioBuilder.placeHornBlock(level, id, base.offset(0, 2, 3), large ? Direction.SOUTH : Direction.UP);
            }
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
