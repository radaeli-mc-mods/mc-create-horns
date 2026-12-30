package com.radaeli.create_horns.content;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Where the mouth and the top of a horn's north-facing model point in the world. */
public final class HornOrientation {
    private HornOrientation() {}

    /** {@code null} for a block that faces nowhere. */
    public static @Nullable Direction mouth(BlockState state) {
        return state.hasProperty(BlockStateProperties.FACING) ? state.getValue(BlockStateProperties.FACING)
                : state.hasProperty(BlockStateProperties.HORIZONTAL_FACING) ? state.getValue(BlockStateProperties.HORIZONTAL_FACING) : null;
    }

    /** Quarter turns around the vertical axis of a horn on a floor or ceiling; north, the default, on a wall. */
    public static Direction heading(BlockState state) {
        Direction mouth = mouth(state);
        return mouth != null && mouth.getAxis().isVertical() && state.hasProperty(HornBlock.HEADING)
                ? state.getValue(HornBlock.HEADING) : Direction.NORTH;
    }

    /** Towards the player who placed it on a floor, away from them on a ceiling, up on a wall. */
    public static Direction top(BlockState state) {
        Direction mouth = mouth(state);
        if (mouth == Direction.UP) return heading(state).getOpposite();
        return mouth == Direction.DOWN ? heading(state) : Direction.UP;
    }

    /** The heading of a horn whose mouth and top point there, the inverse of {@link #top}. */
    static Direction heading(Direction mouth, Direction top) {
        if (mouth.getAxis().isHorizontal()) return Direction.NORTH;
        return mouth == Direction.UP ? top.getOpposite() : top;
    }
}
