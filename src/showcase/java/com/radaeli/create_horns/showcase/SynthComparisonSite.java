package com.radaeli.create_horns.showcase;

import java.util.List;

import com.simibubi.create.AllBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import com.radaeli.create_horns.api.HornDefinition;
import com.radaeli.create_horns.api.HornMultiblock;
import com.radaeli.create_horns.api.HornRegistry;

/**
 * Every current horn on wood with its synthesized {@code new_} copy to its right on iron. Two rows face the aisle where
 * the player stands, each in catalog order from the left. The analog lever on the side of a block holds the horn above
 * it, at the pressure the lever is set to.
 */
final class SynthComparisonSite {
    static final BlockPos ORIGIN = new BlockPos(0, 180, -128);
    static final int COLUMNS = 6;
    /** From one pair to the next, and from a current horn to its copy. */
    static final int STRIDE = 5;
    static final int PAIR = 2;
    private static final int WIDTH = (COLUMNS - 1) * STRIDE + PAIR;
    /** Between the supports of the two rows. */
    private static final int AISLE = 12;
    private static final int MARGIN = 3;

    private SynthComparisonSite() {}

    /** Where the horns of a pair point: the first row to the south, the second back at it. */
    static Direction facing(int index) {
        return index < COLUMNS ? Direction.SOUTH : Direction.NORTH;
    }

    /** The block under a horn of a pair. */
    static BlockPos support(int index, boolean copy) {
        Direction facing = facing(index);
        BlockPos left = ORIGIN.above(2);
        if (facing == Direction.NORTH) left = left.offset(WIDTH, 0, AISLE);
        return left.relative(facing.getCounterClockWise(), index % COLUMNS * STRIDE + (copy ? PAIR : 0));
    }

    static void build(ServerLevel level) {
        List<HornDefinition> copies = List.copyOf(HornRegistry.commandOnly());
        BlockPos from = ORIGIN.offset(-MARGIN, 0, -MARGIN);
        BlockPos to = ORIGIN.offset(WIDTH + MARGIN, 4, AISLE + MARGIN);
        for (BlockPos pos : BlockPos.betweenClosed(from, to)) {
            boolean floor = pos.getY() == ORIGIN.getY();
            // without updates to the neighbours, or the signs and levers of the last build drop as items
            level.setBlock(pos, (floor ? Blocks.SMOOTH_QUARTZ : Blocks.AIR).defaultBlockState(),
                    Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS);
        }
        for (int i = 0; i < copies.size(); i++) {
            HornDefinition copy = copies.get(i);
            place(level, copy.base(), support(i, false), facing(i), Blocks.OAK_PLANKS);
            place(level, copy, support(i, true), facing(i), Blocks.IRON_BLOCK);
        }
    }

    private static void place(ServerLevel level, HornDefinition horn, BlockPos support, Direction facing, Block material) {
        boolean large = horn.multiblock() == HornMultiblock.TWO_BLOCK;
        BlockPos front = large ? support.relative(facing) : support;
        for (BlockPos pos : BlockPos.betweenClosed(support, front)) {
            level.setBlock(pos.below(), Blocks.SMOOTH_QUARTZ.defaultBlockState(), Block.UPDATE_CLIENTS);
            level.setBlock(pos, material.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        StudioBuilder.placeHornBlock(level, horn.id(), support.above(), large ? facing : Direction.UP);
        Direction right = facing.getCounterClockWise(); // seen from the aisle; in front it would hide the tuning panel
        level.setBlock(support.relative(right), AllBlocks.ANALOG_LEVER.getDefaultState()
                .setValue(BlockStateProperties.ATTACH_FACE, AttachFace.WALL)
                .setValue(BlockStateProperties.HORIZONTAL_FACING, right), Block.UPDATE_ALL);
        BlockPos sign = front.below().relative(facing);
        level.setBlock(sign, Blocks.OAK_WALL_SIGN.defaultBlockState().setValue(WallSignBlock.FACING, facing), Block.UPDATE_CLIENTS);
        if (level.getBlockEntity(sign) instanceof SignBlockEntity be) {
            String[] words = horn.name().split("_");
            be.updateText(text -> {
                for (int line = 0; line < words.length && line < 4; line++) {
                    text = text.setMessage(line, Component.literal(words[line] + (line < words.length - 1 ? "_" : "")));
                }
                return text;
            }, true);
        }
    }

    static void visit(ServerPlayer player) {
        player.setGameMode(GameType.CREATIVE);
        player.getAbilities().flying = false;
        player.onUpdateAbilities();
        player.teleportTo(player.serverLevel(), ORIGIN.getX() + WIDTH / 2.0 + 0.5, ORIGIN.getY() + 1, ORIGIN.getZ() + AISLE / 2.0 + 0.5, 180, 5);
    }
}
