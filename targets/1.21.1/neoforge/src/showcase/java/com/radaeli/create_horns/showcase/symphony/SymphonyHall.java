package com.radaeli.create_horns.showcase.symphony;

import java.util.ArrayList;
import java.util.List;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlock;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.AABB;

import com.radaeli.create_horns.api.HornMultiblock;
import com.radaeli.create_horns.config.HornsClientConfig;
import com.radaeli.create_horns.config.HornsServerConfig;
import com.radaeli.create_horns.content.HornBlockEntity;
import com.radaeli.create_horns.registry.HornDefinitions;
import com.radaeli.create_horns.showcase.StudioBuilder;
import com.radaeli.create_horns.showcase.clip.ClipStage;
import com.radaeli.create_horns.showcase.clip.Place;
import com.radaeli.create_horns.showcase.symphony.SymphonyScore.Part;

/**
 * A concert hall around a steam organ whose keys are horns. They stand on steps, the small ones in front and the big ones
 * on top, with a column for each note. Behind or under each horn is a post with a hidden lever: moving it powers the horn
 * and the lamp through the post, like any redstone in the game.
 *
 * <p>The origin is the middle of the floor right under the top step. The stage looks south, and the evening sun comes in
 * through the windows on the west.
 */
public final class SymphonyHall {
    private static final int HALF = 14, BACK = -9, END = 30, HEIGHT = 25;
    private static final int EVENING = 11400;
    private static final int TOP = 6;

    /** So that no shot takes the camera from one chunk to another, where Sodium may miss a frame. */
    public static final Place PLACE = place(new BlockPos(8, 150, -600));

    /** What the settings were before the clip. Only touched by the server. */
    private static @Nullable List<? extends String> volumes;
    private static boolean doppler;

    private SymphonyHall() {}

    private static Place place(BlockPos origin) {
        BlockPos from = origin.offset(-HALF - 1, 0, BACK - 1), to = origin.offset(HALF + 1, HEIGHT + 1, END);
        List<BlockPos> marks = new ArrayList<>();
        for (int x = -HALF; x <= HALF; x += 7) for (int z = BACK; z <= END; z += 13) marks.add(origin.offset(x, 0, z));
        return new Place(origin, from, to, marks, EVENING, SymphonyHall::build, level -> giveBack());
    }

    // --- horns ---

    /** The block that powers a horn, which is in front of it or, for the big ones, above it. */
    public static BlockPos post(BlockPos origin, Part part) {
        int side = part.column() < 2 ? -1 : 1;
        int x = side * (part.column() == 0 || part.column() == 3 ? 4 : 2);
        if (part.horn() == HornDefinitions.SCOOTER_BEEP) return origin.offset(x, 2, 5);
        if (part.horn() == HornDefinitions.KLAXON_HORN) return origin.offset(x, 4, 3);
        if (part.horn() == HornDefinitions.BRASS_BUGLE) return origin.offset(side * 3, 6, 1);
        return origin.offset(side * (part.horn() == HornDefinitions.AIRSHIP_TYFON ? 4 : 2), TOP + 1, -2);
    }

    public static BlockPos horn(BlockPos origin, Part part) {
        BlockPos post = post(origin, part);
        return big(part) ? post.above() : post.south();
    }

    /** Under the horn: the post itself and the block in front of it, or the one below the post. */
    private static List<BlockPos> lamps(BlockPos post, Part part) {
        return big(part) ? List.of(post, post.south()) : List.of(post.below());
    }

    private static boolean big(Part part) {
        return part.horn().multiblock() == HornMultiblock.TWO_BLOCK;
    }

    static void placeHorns(ServerLevel level, BlockPos origin) {
        // Before any horn: placing one updates the carpet under it, which falls as an item while there is no lever below
        for (Part part : SymphonyScore.PARTS) level.setBlock(post(origin, part).north(), lever(false), ClipStage.QUIET);
        for (Part part : SymphonyScore.PARTS) {
            BlockPos post = post(origin, part), horn = horn(origin, part);
            for (BlockPos lamp : lamps(post, part)) level.setBlock(lamp, Blocks.REDSTONE_LAMP.defaultBlockState(), ClipStage.QUIET);
            // Nobody sees this light, only the horn in it
            level.setBlock(horn.relative(Direction.SOUTH, big(part) ? 2 : 1), Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 13), ClipStage.QUIET);
            StudioBuilder.placeHornBlock(level, part.horn().id(), horn, Direction.SOUTH);
            if (level.getBlockEntity(horn) instanceof HornBlockEntity be) be.setTuning(part.tuning());
        }
        borrow();
    }

    /** Items that an earlier take left on the floor. */
    static void sweep(ServerLevel level) {
        AABB hall = AABB.encapsulatingFullBlocks(PLACE.from(), PLACE.to());
        level.getEntitiesOfClass(ItemEntity.class, hall).forEach(ItemEntity::discard);
    }

    private static BlockState lever(boolean on) {
        return Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.WALL).setValue(LeverBlock.FACING, Direction.NORTH)
                .setValue(LeverBlock.POWERED, on);
    }

    /** Moves the hidden lever of a horn. */
    static void signal(ServerLevel level, BlockPos origin, Part part, boolean on) {
        BlockPos post = post(origin, part), lever = post.north();
        level.setBlock(lever, lever(on), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        level.updateNeighborsAt(lever, Blocks.LEVER);
        level.updateNeighborsAt(post, Blocks.LEVER);
        if (!on) lamps(post, part).forEach(lamp -> lampOff(level, lamp));
    }

    /** At once. By itself a lamp takes four ticks more, and the short notes would run together. */
    private static void lampOff(ServerLevel level, BlockPos lamp) {
        level.setBlock(lamp, Blocks.REDSTONE_LAMP.defaultBlockState().setValue(RedstoneLampBlock.LIT, false), Block.UPDATE_CLIENTS);
    }

    // --- sound ---

    /**
     * As loud as the arrangement wants each horn, wherever the camera is. The server config can do it for any world; the clip
     * borrows it in memory and gives it back. So it does with the Doppler effect: a moving camera would put the horns out of tune.
     */
    private static void borrow() {
        ModConfigSpec.ConfigValue<List<? extends String>> config = volumeConfig();
        if (volumes == null) {
            volumes = config.get();
            doppler = dopplerConfig().get();
        }
        config.set(List.of(volume("klaxon_horn", 0.85), volume("scooter_beep", 0.4), volume("brass_bugle", 0.7),
                volume("airship_tyfon", 0.33), volume("ship_foghorn", 0.44)));
        dopplerConfig().set(false);
    }

    private static String volume(String horn, double volume) {
        return horn + " volume=" + volume + ",maxDistance=1000";
    }

    public static void giveBack() {
        if (volumes == null) return;
        volumeConfig().set(volumes);
        dopplerConfig().set(doppler);
        volumes = null;
    }

    private static ModConfigSpec.ConfigValue<Boolean> dopplerConfig() {
        return HornsClientConfig.SPEC.spec().getValues().get("sound.dopplerEnabled");
    }

    private static ModConfigSpec.ConfigValue<List<? extends String>> volumeConfig() {
        return HornsServerConfig.SPEC.spec().getValues().get("overrides.horns");
    }

    // --- building ---

    private static void build(ServerLevel level, BlockPos origin) {
        new Mason(level, origin).build();
    }

    /** Coordinates are from the origin. Works out the whole hall first, so that building it again changes only what is different. */
    private static final class Mason {
        private static final BlockState AIR = Blocks.AIR.defaultBlockState();
        private static final BlockState WOOD = Blocks.DARK_OAK_PLANKS.defaultBlockState();
        private static final BlockState STONE = Blocks.POLISHED_DEEPSLATE.defaultBlockState();
        private static final BlockState TILES = Blocks.DEEPSLATE_TILES.defaultBlockState();
        private static final BlockState COPPER = Blocks.WAXED_CUT_COPPER.defaultBlockState();
        private static final BlockState PIPE = Blocks.WAXED_COPPER_BLOCK.defaultBlockState();
        private static final BlockState VELVET = Blocks.RED_WOOL.defaultBlockState();
        private static final BlockState BEAM = Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState();
        private static final int WIDTH = 2 * HALF + 3, DEPTH = END - BACK + 2;

        private final ServerLevel level;
        private final BlockPos origin;
        private final BlockState[] plan = new BlockState[WIDTH * DEPTH * (HEIGHT + 2)];

        Mason(ServerLevel level, BlockPos origin) {
            this.level = level;
            this.origin = origin;
        }

        void build() {
            shell();
            windows();
            steps();
            organ();
            curtains();
            lights();
            for (int i = 0; i < plan.length; i++) {
                BlockState state = plan[i] == null ? AIR : plan[i];
                BlockPos pos = origin.offset(i % WIDTH - HALF - 1, i / (WIDTH * DEPTH), i / WIDTH % DEPTH + BACK - 1);
                if (level.getBlockState(pos) != state) level.setBlock(pos, state, ClipStage.QUIET);
            }
            wheel(0, 10, -4, 12);
            wheel(-8, 9, -3, -8);
            wheel(8, 9, -3, 8);
        }

        private void put(int x, int y, int z, BlockState state) {
            plan[(y * DEPTH + z - BACK + 1) * WIDTH + x + HALF + 1] = state;
        }

        private void box(int x1, int y1, int z1, int x2, int y2, int z2, BlockState state) {
            for (int y = y1; y <= y2; y++) for (int z = z1; z <= z2; z++) for (int x = x1; x <= x2; x++) put(x, y, z, state);
        }

        private void shell() {
            box(-HALF - 1, 0, BACK - 1, HALF + 1, 0, END, STONE);
            box(-HALF - 1, 1, BACK - 1, HALF + 1, HEIGHT, BACK - 1, TILES);
            box(-HALF - 1, 1, BACK, -HALF - 1, HEIGHT, END, TILES);
            box(HALF + 1, 1, BACK, HALF + 1, HEIGHT, END, TILES);
            box(-HALF - 1, 1, END, HALF + 1, HEIGHT, END, TILES);
            box(-HALF - 1, HEIGHT + 1, BACK - 1, HALF + 1, HEIGHT + 1, END, WOOD);
            box(-1, 0, 9, 1, 0, END - 1, VELVET);
            for (int side : new int[] {-1, 1}) box(side * 2, 0, 9, side * 2, 0, END - 1, COPPER);
            // The floor of the stage, with a brass edge
            box(-HALF, 0, BACK, HALF, 0, 8, WOOD);
            box(-HALF, 0, 8, HALF, 0, 8, AllBlocks.BRASS_CASING.getDefaultState());
            // Pillars and the beams they hold
            for (int z : new int[] {-2, 6, 14, 22}) {
                for (int side : new int[] {-1, 1}) {
                    box(side * HALF, 1, z, side * HALF, HEIGHT, z, BEAM);
                    put(side * HALF, 1, z, COPPER);
                    put(side * HALF, HEIGHT - 4, z, COPPER);
                    put(side * (HALF - 1), HEIGHT - 1, z, stair(side < 0 ? Direction.WEST : Direction.EAST, true));
                }
                box(-HALF, HEIGHT, z, HALF, HEIGHT, z, BEAM.setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
            }
        }

        private static BlockState stair(Direction facing, boolean upsideDown) {
            return Blocks.DARK_OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, facing).setValue(BlockStateProperties.HALF,
                    upsideDown ? net.minecraft.world.level.block.state.properties.Half.TOP : net.minecraft.world.level.block.state.properties.Half.BOTTOM);
        }

        private void windows() {
            // Tall arches between the pillars, clear on the side of the sun
            for (int middle : new int[] {2, 10, 18}) {
                for (int z = middle - 2; z <= middle + 2; z++) {
                    int top = 19 - Math.abs(z - middle);
                    for (int y = 4; y <= top; y++) {
                        boolean lead = y % 5 == 0;
                        put(-HALF - 1, y, z, lead ? COPPER : Blocks.GLASS.defaultBlockState());
                        put(HALF + 1, y, z, lead ? COPPER : Blocks.ORANGE_STAINED_GLASS.defaultBlockState());
                    }
                }
            }
            // The round one over the organ, lit from behind
            for (int x = -5; x <= 5; x++) {
                for (int y = 13; y <= 23; y++) {
                    double from = Math.hypot(x, y - 18);
                    if (from > 5.2) continue;
                    boolean spoke = x == 0 || y == 18 || Math.abs(x) == Math.abs(y - 18);
                    BlockState glass = from < 1 || from > 4.4 ? COPPER : spoke ? Blocks.YELLOW_STAINED_GLASS.defaultBlockState()
                            : from < 3 ? Blocks.ORANGE_STAINED_GLASS.defaultBlockState() : Blocks.RED_STAINED_GLASS.defaultBlockState();
                    put(x, y, BACK, glass);
                    put(x, y, BACK - 1, from <= 4.4 ? Blocks.SHROOMLIGHT.defaultBlockState() : TILES);
                }
            }
            for (int x = -HALF; x <= HALF; x++) for (int y = 1; y <= HEIGHT; y++) if (planned(x, y, BACK) == null) put(x, y, BACK, WOOD);
        }

        private @Nullable BlockState planned(int x, int y, int z) {
            return plan[(y * DEPTH + z - BACK + 1) * WIDTH + x + HALF + 1];
        }

        private void steps() {
            BlockState brass = AllBlocks.BRASS_CASING.getDefaultState();
            step(6, 2, 5);
            step(6, 4, 3);
            step(6, TOP, 1);
            box(-5, TOP + 1, -3, 5, TOP + 1, -1, WOOD);
            box(-5, TOP + 1, -1, 5, TOP + 1, -1, brass);
            // Room for the levers behind the posts, under a carpet
            for (Part part : SymphonyScore.PARTS) {
                BlockPos post = post(BlockPos.ZERO, part);
                put(post.getX(), post.getY(), post.getZ() - 1, null);
                if (!big(part)) put(post.getX(), post.getY() + 1, post.getZ() - 1, Blocks.RED_CARPET.defaultBlockState());
            }
        }

        private void step(int half, int top, int front) {
            box(-half, 1, BACK + 4, half, top, front, WOOD);
            box(-half, top - 1, front, half, top - 1, front, COPPER);
            for (int side : new int[] {-1, 1}) box(side * half, 1, front, side * half, top, front, BEAM);
            box(-half + 1, top, front, half - 1, top, front, VELVET);
        }

        private void organ() {
            // Pipes rise from the middle to the sides, in front of the round window
            for (int x = -12; x <= 12; x++) {
                int from = Math.abs(x);
                if (from < 2) continue;
                int top = Math.min(22, 11 + from + from / 2);
                boolean thick = from % 2 == 0;
                BlockState pipe = thick ? PIPE : AllBlocks.FLUID_PIPE.getDefaultState()
                        .setValue(BlockStateProperties.NORTH, false).setValue(BlockStateProperties.SOUTH, false)
                        .setValue(BlockStateProperties.EAST, false).setValue(BlockStateProperties.WEST, false)
                        .setValue(BlockStateProperties.UP, true).setValue(BlockStateProperties.DOWN, true);
                box(x, 1, -6, x, 7, -6, WOOD);
                box(x, 8, -6, x, thick ? top : top - 2, -6, pipe);
                if (thick) {
                    put(x, 9, -6, Blocks.WAXED_CHISELED_COPPER.defaultBlockState());
                    put(x, top, -6, Blocks.WAXED_CUT_COPPER_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM));
                }
            }
            for (int side : new int[] {-1, 1}) {
                box(Math.min(side * 7, side * 12), 1, -5, Math.max(side * 7, side * 12), 6, -4, WOOD);
                box(Math.min(side * 7, side * 12), 7, -5, Math.max(side * 7, side * 12), 7, -4, AllBlocks.BRASS_CASING.getDefaultState());
            }
        }

        private void curtains() {
            for (int side : new int[] {-1, 1}) {
                for (int from = 10; from <= HALF; from++) {
                    box(side * from, 1, from % 2 == 0 ? 7 : 8, side * from, HEIGHT, from % 2 == 0 ? 7 : 8, VELVET);
                }
            }
            for (int x = -HALF; x <= HALF; x++) {
                int drop = 2 + Math.abs(x) / 4 + (x % 2 == 0 ? 0 : 1);
                box(x, HEIGHT - drop, 8, x, HEIGHT, 8, VELVET);
                put(x, HEIGHT - drop - 1, 8, Blocks.YELLOW_WOOL.defaultBlockState());
            }
        }

        private void lights() {
            // Candles between the horns
            for (int x : new int[] {-5, -3, -1, 1, 3, 5}) {
                put(x, 3, 4, candles(2 + Math.abs(x) % 3));
                if (Math.abs(x) != 3) put(x, 5, 2, candles(1 + Math.abs(x) % 4));
            }
            for (int x : new int[] {-5, 0, 5}) put(x, TOP + 2, -1, candles(4));
            // Three chandeliers on each side of the aisle
            for (int z : new int[] {4, 14, 22}) {
                for (int side : new int[] {-1, 1}) {
                    int x = side * 8;
                    box(x, 17, z, x, HEIGHT, z, Blocks.CHAIN.defaultBlockState());
                    put(x, 16, z, AllBlocks.BRASS_CASING.getDefaultState());
                    for (Direction arm : Direction.Plane.HORIZONTAL) {
                        put(x + arm.getStepX(), 16, z + arm.getStepZ(), COPPER);
                        put(x + arm.getStepX(), 15, z + arm.getStepZ(), Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
                    }
                }
            }
            // Fill light on the horns, which nobody sees
            for (int x = -6; x <= 6; x += 4) for (int y = 3; y <= 11; y += 4) put(x, y, 8, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 14));
        }

        private static BlockState candles(int count) {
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
}
