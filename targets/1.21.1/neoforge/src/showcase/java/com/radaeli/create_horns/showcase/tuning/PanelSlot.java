package com.radaeli.create_horns.showcase.tuning;

import com.simibubi.create.foundation.blockEntity.behaviour.ValueBoxTransform;

import net.createmod.catnip.math.VecHelper;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Where a panel sits on the bell: its top, or all four sides. */
class PanelSlot extends ValueBoxTransform.Sided {
    private final boolean top;

    PanelSlot(boolean top) {
        this.top = top;
        this.direction = top ? Direction.UP : Direction.NORTH;
    }

    @Override
    protected Vec3 getSouthLocation() {
        return VecHelper.voxelSpace(8, 8, 13.05);
    }

    @Override
    protected boolean isSideActive(BlockState state, Direction side) {
        return top ? side == Direction.UP : side.getAxis().isHorizontal();
    }
}
