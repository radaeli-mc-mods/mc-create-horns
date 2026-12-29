package com.radaeli.create_horns.showcase.clip;

import java.util.ArrayList;
import java.util.List;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.redstone.analogLever.AnalogLeverBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import com.radaeli.create_horns.api.HornDefinition;
import com.radaeli.create_horns.api.HornsApi;
import com.radaeli.create_horns.content.HornBlock;
import com.radaeli.create_horns.content.HornBlockEntity;
import com.radaeli.create_horns.registry.ModBlocks;

/** White quartz floor and wall in the look of the first showcase, one for each clip. The wall is north of the origin. */
public final class ClipStage {
    private static final BlockPos FIRST = new BlockPos(0, 150, -400);
    private static final int SPACING = 48;
    private static final int HALF_WIDTH = 14, FRONT = 14, HEIGHT = 16;
    private static final int MORNING = 4500;
    /** No updates around it, so that nothing drops or reconnects. */
    public static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;

    private ClipStage() {}

    public static BlockPos origin(int index) {
        return FIRST.offset(index * SPACING, 0, 0);
    }

    /** The studio stage of a clip, by its number. */
    static Place place(int index) {
        BlockPos origin = origin(index);
        return new Place(origin, origin.offset(-HALF_WIDTH, -1, -1), origin.offset(HALF_WIDTH, HEIGHT, FRONT), corners(origin),
                MORNING, ClipStage::quartz, level -> {});
    }

    static void build(ServerLevel level, Place place, Clip clip) {
        silence(level, place);
        settle(level, place.time());
        place.build().accept(level, place.origin());
        clip.set().accept(level, place.origin());
    }

    private static void quartz(ServerLevel level, BlockPos origin) {
        BlockState quartz = Blocks.SMOOTH_QUARTZ.defaultBlockState();
        BlockState cove = Blocks.SMOOTH_QUARTZ_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH);
        for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-HALF_WIDTH, -1, -1), origin.offset(HALF_WIDTH, HEIGHT, FRONT))) {
            boolean floor = pos.getY() <= origin.getY(), wall = pos.getZ() == origin.getZ() - 1;
            boolean corner = pos.getY() == origin.getY() + 1 && pos.getZ() == origin.getZ();
            BlockState state = floor || wall ? quartz : corner ? cove : Blocks.AIR.defaultBlockState();
            if (level.getBlockState(pos) != state) level.setBlock(pos, state, QUIET);
        }
    }

    /** Quartz at the far ends, in as many chunks as the stage has. They reach the client one by one. */
    private static List<BlockPos> corners(BlockPos origin) {
        List<BlockPos> corners = new ArrayList<>();
        for (int x : new int[] {-HALF_WIDTH, 0, HALF_WIDTH}) {
            corners.add(origin.offset(x, 0, FRONT));
            corners.add(origin.offset(x, 0, -1));
            corners.add(origin.offset(x, HEIGHT, -1));
        }
        return corners;
    }

    /** Same light and weather in every take. */
    private static void settle(ServerLevel level, int time) {
        GameRules rules = level.getGameRules();
        rules.getRule(GameRules.RULE_DAYLIGHT).set(false, level.getServer());
        rules.getRule(GameRules.RULE_WEATHER_CYCLE).set(false, level.getServer());
        rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, level.getServer());
        level.setDayTime(time);
        level.setWeatherParameters(1_000_000, 0, false, false);
    }

    static void silence(ServerLevel level, Place place) {
        for (BlockPos pos : BlockPos.betweenClosed(place.from(), place.to())) {
            if (level.getBlockEntity(pos) instanceof HornBlockEntity horn) HornsApi.stop(level, horn.source());
        }
    }

    /** Only for horns of one block. */
    public static HornBlockEntity horn(ServerLevel level, HornDefinition horn, BlockPos pos, Direction facing) {
        level.setBlock(pos, ModBlocks.get(horn).defaultBlockState().setValue(HornBlock.FACING, facing), Block.UPDATE_ALL);
        return (HornBlockEntity) level.getBlockEntity(pos);
    }

    static void lever(ServerLevel level, BlockPos support, Direction side) {
        level.setBlock(support.relative(side), AllBlocks.ANALOG_LEVER.getDefaultState()
                .setValue(BlockStateProperties.ATTACH_FACE, AttachFace.WALL)
                .setValue(BlockStateProperties.HORIZONTAL_FACING, side), Block.UPDATE_ALL);
    }

    /**
     * Moves a lever to a strength and lets the redstone know at once. A lever moved by hand only does it 15 ticks after
     * it stops, too late to hear what each strength sounds like.
     */
    static void pull(ServerLevel level, BlockPos support, Direction side, int strength) {
        BlockPos pos = support.relative(side);
        if (!(level.getBlockEntity(pos) instanceof AnalogLeverBlockEntity lever)) return;
        while (lever.getState() != strength) lever.changeState(lever.getState() > strength);
        Block block = level.getBlockState(pos).getBlock();
        level.updateNeighborsAt(pos, block);
        level.updateNeighborsAt(support, block);
    }
}
