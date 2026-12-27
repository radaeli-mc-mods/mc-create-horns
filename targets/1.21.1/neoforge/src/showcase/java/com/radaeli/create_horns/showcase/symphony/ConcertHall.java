package com.radaeli.create_horns.showcase.symphony;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlock;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;
import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallTorchBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.Vec3;

import com.radaeli.create_horns.showcase.clip.ClipStage;
import com.radaeli.create_horns.showcase.clip.Place;

/**
 * A concert hall with a steam organ, in more than one size. Works out the whole hall first, so that building it again
 * changes only what is different. Coordinates are from the origin, the middle of the stage: it looks south, and the evening
 * sun comes in through the windows on the west.
 */
final class ConcertHall {
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();
    static final BlockState WOOD = Blocks.DARK_OAK_PLANKS.defaultBlockState();
    private static final BlockState STONE = Blocks.POLISHED_DEEPSLATE.defaultBlockState();
    private static final BlockState TILES = Blocks.DEEPSLATE_TILES.defaultBlockState();
    private static final BlockState COPPER = Blocks.WAXED_CUT_COPPER.defaultBlockState();
    private static final BlockState PIPE = Blocks.WAXED_COPPER_BLOCK.defaultBlockState();
    private static final BlockState VELVET = Blocks.RED_WOOL.defaultBlockState();
    private static final BlockState BEAM = Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState();
    private static final int EVENING = 11400;
    private static final int BACK = -9;

    /**
     * @param half    from the middle to the wall on each side
     * @param end     where the wall behind the audience is
     * @param lift    how much higher the organ, the windows and the roof are than over the smallest stage
     * @param apron   the front edge of the stage
     * @param opening from the middle to the curtain on each side
     */
    record Size(int half, int end, int lift, int apron, int opening) {
        int height() {
            return 25 + lift;
        }
    }

    private final ServerLevel level;
    private final BlockPos origin;
    private final int half, end, lift, apron, opening, height, width, depth;
    private final BlockState[] plan;
    private final Size size;

    private ConcertHall(ServerLevel level, BlockPos origin, Size size) {
        this.level = level;
        this.origin = origin;
        this.size = size;
        half = size.half;
        end = size.end;
        lift = size.lift;
        apron = size.apron;
        opening = size.opening;
        height = size.height();
        width = 2 * half + 3;
        depth = end - BACK + 2;
        plan = new BlockState[width * depth * (height + 2)];
    }

    /** @param stage builds what the horns stand on */
    static Place place(BlockPos origin, Size size, Consumer<ConcertHall> stage) {
        BlockPos from = origin.offset(-size.half - 1, 0, BACK - 1), to = origin.offset(size.half + 1, size.height() + 1, size.end);
        List<BlockPos> marks = new ArrayList<>();
        for (int x = -size.half; x <= size.half; x += 7) for (int z = BACK; z <= size.end; z += 13) marks.add(origin.offset(x, 0, z));
        return new Place(origin, from, to, marks, EVENING, (level, at) -> new ConcertHall(level, at, size).build(stage), level -> {
            HornMix.giveBack();
            Audience.leave(level);
        });
    }

    private void build(Consumer<ConcertHall> stage) {
        shell();
        windows();
        organ();
        curtains();
        audience(size);
        chandeliers();
        stage.accept(this);
        for (int i = 0; i < plan.length; i++) {
            BlockState state = plan[i] == null ? AIR : plan[i];
            BlockPos pos = origin.offset(i % width - half - 1, i / (width * depth), i / width % depth + BACK - 1);
            if (level.getBlockState(pos) != state) level.setBlock(pos, state, ClipStage.QUIET);
        }
        wheel(0, 10 + lift, -4, 12);
        wheel(2 - opening, 9 + lift, -3, -8);
        wheel(opening - 2, 9 + lift, -3, 8);
    }

    void put(int x, int y, int z, BlockState state) {
        plan[(y * depth + z - BACK + 1) * width + x + half + 1] = state;
    }

    void box(int x1, int y1, int z1, int x2, int y2, int z2, BlockState state) {
        for (int y = y1; y <= y2; y++) for (int z = z1; z <= z2; z++) for (int x = x1; x <= x2; x++) put(x, y, z, state);
    }

    private void shell() {
        box(-half - 1, 0, BACK - 1, half + 1, 0, end, STONE);
        box(-half - 1, 1, BACK - 1, half + 1, height, BACK - 1, TILES);
        box(-half - 1, 1, BACK, -half - 1, height, end, TILES);
        box(half + 1, 1, BACK, half + 1, height, end, TILES);
        box(-half - 1, 1, end, half + 1, height, end, TILES);
        box(-half - 1, height + 1, BACK - 1, half + 1, height + 1, end, WOOD);
        box(-1, 0, apron + 1, 1, 0, end - 1, VELVET);
        for (int side : new int[] {-1, 1}) box(side * 2, 0, apron + 1, side * 2, 0, end - 1, COPPER);
        // The floor of the stage, with a brass edge
        box(-half, 0, BACK, half, 0, apron, WOOD);
        box(-half, 0, apron, half, 0, apron, AllBlocks.BRASS_CASING.getDefaultState());
        // Pillars and the beams they hold
        for (int z = -2; z < end - 4; z += 8) {
            for (int side : new int[] {-1, 1}) {
                box(side * half, 1, z, side * half, height, z, BEAM);
                put(side * half, 1, z, COPPER);
                put(side * half, height - 4, z, COPPER);
                put(side * (half - 1), height - 1, z, stair(side < 0 ? Direction.WEST : Direction.EAST, true));
            }
            box(-half, height, z, half, height, z, BEAM.setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
        }
    }

    private static BlockState stair(Direction facing, boolean upsideDown) {
        return Blocks.DARK_OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, facing).setValue(BlockStateProperties.HALF,
                upsideDown ? Half.TOP : Half.BOTTOM);
    }

    private void windows() {
        // Tall arches between the pillars, clear on the side of the sun
        for (int middle = 2; middle < end - 10; middle += 8) {
            for (int z = middle - 2; z <= middle + 2; z++) {
                int top = 19 + lift - Math.abs(z - middle);
                for (int y = 4; y <= top; y++) {
                    boolean lead = y % 5 == 0;
                    put(-half - 1, y, z, lead ? COPPER : Blocks.GLASS.defaultBlockState());
                    put(half + 1, y, z, lead ? COPPER : Blocks.ORANGE_STAINED_GLASS.defaultBlockState());
                }
            }
        }
        // The round one over the organ, lit from behind
        for (int x = -5; x <= 5; x++) {
            for (int rise = -5; rise <= 5; rise++) {
                int y = 18 + lift + rise;
                double from = Math.hypot(x, rise);
                if (from > 5.2) continue;
                boolean spoke = x == 0 || rise == 0 || Math.abs(x) == Math.abs(rise);
                BlockState glass = from < 1 || from > 4.4 ? COPPER : spoke ? Blocks.YELLOW_STAINED_GLASS.defaultBlockState()
                        : from < 3 ? Blocks.ORANGE_STAINED_GLASS.defaultBlockState() : Blocks.RED_STAINED_GLASS.defaultBlockState();
                put(x, y, BACK, glass);
                put(x, y, BACK - 1, from <= 4.4 ? Blocks.SHROOMLIGHT.defaultBlockState() : TILES);
            }
        }
        for (int x = -half; x <= half; x++) for (int y = 1; y <= height; y++) if (planned(x, y, BACK) == null) put(x, y, BACK, WOOD);
    }

    private @Nullable BlockState planned(int x, int y, int z) {
        return plan[(y * depth + z - BACK + 1) * width + x + half + 1];
    }

    /** One step, with lamps to come in the copper and horns on the velvet over it. */
    void step(int half, int top, int front) {
        box(-half, 1, BACK + 4, half, top, front, WOOD);
        box(-half, top - 1, front, half, top - 1, front, COPPER);
        for (int side : new int[] {-1, 1}) box(side * half, 1, front, side * half, top, front, BEAM);
        box(-half + 1, top, front, half - 1, top, front, VELVET);
    }

    private void organ() {
        // Pipes rise from the middle to the sides, in front of the round window
        for (int x = 2 - half; x <= half - 2; x++) {
            int from = Math.abs(x);
            if (from < 2) continue;
            int top = lift + Math.min(22, 11 + from + from / 2);
            boolean thick = from % 2 == 0;
            BlockState pipe = thick ? PIPE : AllBlocks.FLUID_PIPE.getDefaultState()
                    .setValue(BlockStateProperties.NORTH, false).setValue(BlockStateProperties.SOUTH, false)
                    .setValue(BlockStateProperties.EAST, false).setValue(BlockStateProperties.WEST, false)
                    .setValue(BlockStateProperties.UP, true).setValue(BlockStateProperties.DOWN, true);
            box(x, 1, -6, x, 7 + lift, -6, WOOD);
            box(x, 8 + lift, -6, x, thick ? top : top - 2, -6, pipe);
            if (thick) {
                put(x, 9 + lift, -6, Blocks.WAXED_CHISELED_COPPER.defaultBlockState());
                put(x, top, -6, Blocks.WAXED_CUT_COPPER_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM));
            }
        }
        for (int side : new int[] {-1, 1}) {
            int inner = side * (opening - 3), outer = side * (half - 2);
            box(Math.min(inner, outer), 1, -5, Math.max(inner, outer), 6 + lift, -4, WOOD);
            box(Math.min(inner, outer), 7 + lift, -5, Math.max(inner, outer), 7 + lift, -4, AllBlocks.BRASS_CASING.getDefaultState());
        }
    }

    private void curtains() {
        for (int side : new int[] {-1, 1}) {
            for (int from = opening; from <= half; from++) {
                int z = from % 2 == 0 ? apron - 1 : apron;
                box(side * from, 1, z, side * from, height, z, VELVET);
            }
        }
        for (int x = -half; x <= half; x++) {
            int drop = 2 + Math.abs(x) / 4 + (x % 2 == 0 ? 0 : 1);
            box(x, height - drop, apron, x, height, apron, VELVET);
            put(x, height - drop - 1, apron, Blocks.YELLOW_WOOL.defaultBlockState());
        }
    }

    /** Where the row of seats of a level is. Two free blocks are between a row and the next one, which is one block higher. */
    private static int row(Size size, int level) {
        return size.apron + 10 + 3 * level;
    }

    private static int levels(Size size) {
        return (size.end - 4 - row(size, 0)) / 3 + 1;
    }

    /** Every seat of the audience, from the front row to the back. */
    static List<BlockPos> chairs(BlockPos origin, Size size) {
        List<BlockPos> chairs = new ArrayList<>();
        for (int level = 0; level < levels(size); level++) {
            for (int side : new int[] {-1, 1}) for (int x = 4; x < size.half - 1; x++) chairs.add(origin.offset(side * x, level + 1, row(size, level)));
        }
        return chairs;
    }

    /** Terraces with Create's seats on both sides of the aisle, and what the conductor sees behind them. */
    private void audience(Size size) {
        int top = levels(size) - 1;
        for (int x = 4; x < half; x += 4) {
            for (int side : new int[] {-1, 1}) {
                box(side * x, 1, end - 1, side * x, height - 1, end - 1, BEAM);
                box(side * x + 1, 2, end - 1, side * x + 2, height - 4, end - 1, VELVET);
                put(side * x, top + 5, end - 2, Blocks.WALL_TORCH.defaultBlockState().setValue(WallTorchBlock.FACING, Direction.NORTH));
            }
        }
        // The doors
        box(-2, top + 1, end - 1, 2, top + 6, end - 1, COPPER);
        box(-1, top + 1, end - 1, 1, top + 5, end - 1, Blocks.SPRUCE_PLANKS.defaultBlockState());
        for (int level = 0; level <= top; level++) {
            int z = row(size, level);
            if (level > 0) {
                box(1 - half, 1, z - 2, half - 1, level, level == top ? end - 2 : z, WOOD);
                box(1 - half, level, z - 2, half - 1, level, z - 2, COPPER);
                box(-1, level, z - 2, 1, level, level == top ? end - 2 : z, VELVET);
                for (int x = -2; x <= 2; x++) put(x, level, z - 2, stair(Direction.SOUTH, false));
            }
            for (int side : new int[] {-1, 1}) {
                put(side * 3, level + 1, z, candles(1 + level % 3));
                // A glow over the seats, which nobody sees
                for (int x = 6; x < half - 1; x += 5) put(side * x, level + 4, z - 1, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 11));
            }
        }
        for (BlockPos chair : chairs(BlockPos.ZERO, size)) {
            // Red like the curtains, with the orange and brown of the copper and the wood
            int x = Math.abs(chair.getX());
            DyeColor color = x == 4 || x == half - 2 ? DyeColor.BROWN : (x + chair.getY()) % 4 == 0 ? DyeColor.ORANGE : DyeColor.RED;
            put(chair.getX(), chair.getY(), chair.getZ(), AllBlocks.SEATS.get(color).getDefaultState());
        }
    }

    /** Where the conductor stands, one block over the floor of the hall. */
    void podium(int z) {
        box(-1, 1, z - 1, 1, 1, z + 1, WOOD);
        box(-1, 1, z + 1, 1, 1, z + 1, AllBlocks.BRASS_CASING.getDefaultState());
        put(0, 1, z, VELVET);
        for (int side : new int[] {-1, 1}) {
            put(side * 2, 1, z - 1, candles(3));
            // Nobody sees this light, only the one on the podium
            put(side * 2, 3, z, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 13));
        }
    }

    /** The feet of the conductor. */
    static Vec3 conductor(BlockPos origin, int z) {
        return Vec3.atLowerCornerOf(origin).add(0.5, 2, z + 0.5);
    }

    private void chandeliers() {
        for (int z = 4; z < end - 6; z = z == 4 ? 14 : z + 8) {
            for (int side : new int[] {-1, 1}) {
                int x = side * (half - 6);
                box(x, 17 + lift, z, x, height, z, Blocks.CHAIN.defaultBlockState());
                put(x, 16 + lift, z, AllBlocks.BRASS_CASING.getDefaultState());
                for (Direction arm : Direction.Plane.HORIZONTAL) {
                    put(x + arm.getStepX(), 16 + lift, z + arm.getStepZ(), COPPER);
                    put(x + arm.getStepX(), 15 + lift, z + arm.getStepZ(), Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
                }
            }
        }
    }

    static BlockState candles(int count) {
        return Blocks.CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, count).setValue(CandleBlock.LIT, true);
    }

    /** A flywheel that faces the hall, with its motor behind it. */
    private void wheel(int x, int y, int z, int speed) {
        BlockPos pos = origin.offset(x, y, z);
        level.setBlock(pos.north(), AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(CreativeMotorBlock.FACING, Direction.SOUTH), Block.UPDATE_ALL);
        level.setBlock(pos, AllBlocks.FLYWHEEL.getDefaultState().setValue(BlockStateProperties.AXIS, Direction.Axis.Z), Block.UPDATE_ALL);
        if (level.getBlockEntity(pos.north()) instanceof CreativeMotorBlockEntity motor) motor.generatedSpeed.setValue(speed);
    }
}