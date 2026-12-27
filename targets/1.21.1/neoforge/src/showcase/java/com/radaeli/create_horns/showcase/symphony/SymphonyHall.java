package com.radaeli.create_horns.showcase.symphony;

import java.util.List;
import java.util.Map;

import com.simibubi.create.AllBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import com.radaeli.create_horns.api.HornMultiblock;
import com.radaeli.create_horns.content.HornBlockEntity;
import com.radaeli.create_horns.registry.HornDefinitions;
import com.radaeli.create_horns.showcase.StudioBuilder;
import com.radaeli.create_horns.showcase.clip.ClipStage;
import com.radaeli.create_horns.showcase.clip.Place;
import com.radaeli.create_horns.showcase.symphony.SymphonyScore.Part;

/**
 * The stage of {@link SymphonyClip}: a steam organ whose keys are horns. They stand on steps, the small ones in front and the big ones
 * on top, with a column for each note. Behind or under each horn is a post with a hidden lever: moving it powers the horn
 * and the lamp through the post, like any redstone in the game.
 *
 * <p>The origin is the middle of the floor right under the top step.
 */
public final class SymphonyHall {
    static final int PODIUM = 11;
    private static final int TOP = 6;
    private static final Map<String, Double> VOLUMES = Map.of("klaxon_horn", 0.9, "scooter_beep", 0.42, "brass_bugle", 0.75,
            "airship_tyfon", 0.57, "ship_foghorn", 0.75);

    private static final ConcertHall.Size SIZE = new ConcertHall.Size(14, 30, 0, 8, 10);

    /** So that no shot takes the camera from one chunk to another, where Sodium may miss a frame. */
    public static final Place PLACE = ConcertHall.place(new BlockPos(8, 150, -600), SIZE, SymphonyHall::steps);

    private SymphonyHall() {}

    public static List<BlockPos> chairs() {
        return ConcertHall.chairs(PLACE.origin(), SIZE);
    }

    private static void steps(ConcertHall hall) {
        hall.step(6, 2, 5);
        hall.step(6, 4, 3);
        hall.step(6, TOP, 1);
        hall.box(-5, TOP + 1, -3, 5, TOP + 1, -1, ConcertHall.WOOD);
        hall.box(-5, TOP + 1, -1, 5, TOP + 1, -1, AllBlocks.BRASS_CASING.getDefaultState());
        // Room for the levers behind the posts, under a carpet
        for (Part part : SymphonyScore.PARTS) {
            BlockPos post = post(BlockPos.ZERO, part);
            hall.put(post.getX(), post.getY(), post.getZ() - 1, null);
            if (!big(part)) hall.put(post.getX(), post.getY() + 1, post.getZ() - 1, Blocks.RED_CARPET.defaultBlockState());
        }
        hall.podium(PODIUM);
        // Candles between the horns
        for (int x : new int[] {-5, -3, -1, 1, 3, 5}) {
            hall.put(x, 3, 4, ConcertHall.candles(2 + Math.abs(x) % 3));
            if (Math.abs(x) != 3) hall.put(x, 5, 2, ConcertHall.candles(1 + Math.abs(x) % 4));
        }
        for (int x : new int[] {-5, 0, 5}) hall.put(x, TOP + 2, -1, ConcertHall.candles(4));
        // Fill light on the horns, which nobody sees
        for (int x = -6; x <= 6; x += 4) for (int y = 3; y <= 11; y += 4) hall.put(x, y, 8, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 14));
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

    /** Of all the horns of a kind. */
    static Vec3 middle(String horn) {
        return SymphonyScore.PARTS.stream().filter(part -> part.horn().id().getPath().equals(horn))
                .map(part -> horn(PLACE.origin(), part).getCenter()).reduce((a, b) -> a.lerp(b, 0.5)).orElseThrow();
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
        Audience.enter(level, ConcertHall.chairs(origin, SIZE), ConcertHall.conductor(origin, PODIUM));
        HornMix.borrow(VOLUMES);
    }

    /** Items and guests that an earlier take left. */
    static void sweep(ServerLevel level, Place place) {
        AABB hall = AABB.encapsulatingFullBlocks(place.from(), place.to());
        level.getEntitiesOfClass(ItemEntity.class, hall).forEach(ItemEntity::discard);
        Audience.sweep(level, hall);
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
}
