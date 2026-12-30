package com.radaeli.create_horns.compat.sable;

import java.util.function.Function;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;

import com.radaeli.create_horns.api.HornClientState;
import com.radaeli.create_horns.api.HornSource;
import com.radaeli.create_horns.api.HornStateHolder;
import com.radaeli.create_horns.api.PositionResolver;
import com.radaeli.create_horns.content.HornOrientation;

/**
 * A horn block placed inside a Sable sublevel plot. The block entity lives at plot coordinates (far from where
 * the vehicle flies), so every tick the block centre is projected through the sublevel's pose to world space,
 * on both sides. A client that has not loaded the sublevel gets {@code null} and follows the server's position
 * updates instead ({@link #syncsPosition()}); never the raw plot position.
 */
final class SableHornResolver implements PositionResolver {
    private static @Nullable SubLevel subLevel(Level level, BlockPos pos) {
        SubLevel subLevel = Sable.HELPER.getContaining(level, pos);
        return subLevel == null || subLevel.isRemoved() ? null : subLevel;
    }

    @Override
    public @Nullable Vec3 resolve(Level level, HornSource source) {
        SubLevel subLevel = subLevel(level, source.pos());
        return subLevel == null ? null : subLevel.logicalPose().transformPosition(Vec3.atCenterOf(source.pos()));
    }

    @Override
    public @Nullable Vec3 previousPosition(Level level, HornSource source) {
        SubLevel subLevel = subLevel(level, source.pos());
        return subLevel == null ? null : subLevel.lastPose().transformPosition(Vec3.atCenterOf(source.pos()));
    }

    @Override
    public @Nullable Vec3 renderPosition(Level level, HornSource source, float partialTick) {
        // the pose Sable draws the sublevel with, so the sound keeps still relative to the camera riding it
        return subLevel(level, source.pos()) instanceof ClientSubLevel client
                ? client.renderPose(partialTick).transformPosition(Vec3.atCenterOf(source.pos())) : null;
    }

    /** Seated on the sublevel or standing on it. */
    @Override
    public boolean sharesVehicle(Level level, HornSource source, Entity listener) {
        SubLevel own = Sable.HELPER.getTrackingOrVehicleSubLevel(listener);
        return own != null && own == subLevel(level, source.pos());
    }

    @Override
    public boolean isValid(Level level, HornSource source) {
        if (!level.isLoaded(source.pos())) return true;
        return level.getBlockEntity(source.pos()) instanceof HornStateHolder;
    }

    @Override
    public @Nullable Vec3 forward(Level level, HornSource source) {
        return direction(level, source, HornOrientation::mouth);
    }

    @Override
    public @Nullable Vec3 top(Level level, HornSource source) {
        return direction(level, source, HornOrientation::top);
    }

    private static @Nullable Vec3 direction(Level level, HornSource source, Function<BlockState, Direction> local) {
        SubLevel subLevel = subLevel(level, source.pos());
        if (subLevel == null || !level.isLoaded(source.pos())) return null;
        Direction direction = local.apply(level.getBlockState(source.pos()));
        return direction == null ? null : subLevel.logicalPose().transformNormal(Vec3.atLowerCornerOf(direction.getNormal())).normalize();
    }

    @Override
    public boolean isSubmerged(Level level, HornSource source) {
        if (!level.isLoaded(source.pos())) return false;
        BlockState state = level.getBlockState(source.pos());
        return state.hasProperty(BlockStateProperties.WATERLOGGED) && state.getValue(BlockStateProperties.WATERLOGGED);
    }

    @Override
    public boolean syncsPosition() {
        return true;
    }

    /** The plot's own block entity is the one Sable renders, so the animation state stays on it. */
    @Override
    public @Nullable HornClientState clientState(Level level, HornSource source) {
        if (!level.isLoaded(source.pos())) return null;
        return level.getBlockEntity(source.pos()) instanceof HornStateHolder holder ? holder.hornClientState() : null;
    }
}
