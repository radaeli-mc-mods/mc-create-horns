package com.radaeli.create_horns.tuning;

import com.simibubi.create.foundation.blockEntity.behaviour.ValueBoxTransform;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** A panel's place on the horn: every side shows both, each on its own half, wherever the outline of the model ends. */
class PanelSlot extends ValueBoxTransform.Sided {
    enum Half { UPPER, LOWER, WHOLE }

    private static final double MIN_SPREAD = 2.75 / 16;

    private final Half half;

    PanelSlot(Half half) {
        this.half = half;
        this.direction = Direction.NORTH;
    }

    private static AABB bounds(BlockPos pos, BlockState state) {
        var shape = state.getShape(EmptyBlockGetter.INSTANCE, pos); // at rest, so that the panels stay put while it moves
        return shape.isEmpty() ? new AABB(0, 0, 0, 1, 1, 1) : shape.bounds();
    }

    /** Upper and lower on the sides; north and south on the top and bottom. */
    private Direction upper() {
        return direction.getAxis().isVertical() ? Direction.NORTH : Direction.UP;
    }

    @Override
    public Vec3 getLocalOffset(LevelAccessor level, BlockPos pos, BlockState state) {
        AABB box = bounds(pos, state);
        Direction.Axis axis = direction.getAxis();
        boolean far = direction.getAxisDirection() == Direction.AxisDirection.POSITIVE;
        Vec3 face = box.getCenter().with(axis, far ? box.max(axis) + 0.01 : box.min(axis) - 0.01);
        if (half == Half.WHOLE) return face;
        Direction.Axis split = upper().getAxis();
        double spread = Math.max(MIN_SPREAD, (box.max(split) - box.min(split)) / 4);
        return face.relative(half == Half.UPPER ? upper() : upper().getOpposite(), spread);
    }

    @Override
    public boolean testHit(LevelAccessor level, BlockPos pos, BlockState state, Vec3 localHit) {
        if (half == Half.WHOLE) return true;
        Vec3 fromCenter = localHit.subtract(bounds(pos, state).getCenter());
        boolean up = fromCenter.dot(Vec3.atLowerCornerOf(upper().getNormal())) >= 0;
        return up == (half == Half.UPPER);
    }

    @Override
    protected Vec3 getSouthLocation() {
        return Vec3.ZERO; // replaced by getLocalOffset
    }

    @Override
    protected boolean isSideActive(BlockState state, Direction side) {
        return true;
    }

    @Override
    public float getScale() {
        return 0.4f;
    }
}
