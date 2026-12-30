package com.radaeli.create_horns.compat.create;

import java.util.UUID;
import java.util.function.Function;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;
import net.minecraft.world.phys.Vec3;

import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import com.simibubi.create.content.contraptions.Contraption;
import com.simibubi.create.content.trains.entity.Carriage;
import com.simibubi.create.content.trains.entity.CarriageContraptionEntity;
import com.simibubi.create.content.trains.entity.Train;

import com.radaeli.create_horns.api.HornClientState;
import com.radaeli.create_horns.api.HornSource;
import com.radaeli.create_horns.api.HornStateHolder;
import com.radaeli.create_horns.api.PositionResolver;
import com.radaeli.create_horns.content.HornOrientation;

/**
 * Resolves horns carried by Create contraptions and train carriages to the moving block's world position, on
 * both sides. The client resolves them while the contraption entity is present (entity tracking range);
 * beyond that it follows the server's position updates ({@link #syncsPosition()}).
 */
final class ContraptionHornResolver implements PositionResolver {
    @Override
    public @Nullable Vec3 resolve(Level level, HornSource source) {
        AbstractContraptionEntity entity = ContraptionHorns.entity(level, source);
        if (entity != null) return entity.toGlobalVector(Vec3.atCenterOf(source.pos()), 1f);
        if (ContraptionHorns.CARRIAGE.equals(source.kind()) && !level.isClientSide) {
            // Carriage without an entity right now (e.g. between dimensions): its anchor is close enough.
            Train train = source.container().map(id -> ContraptionHorns.train(level, id)).orElse(null);
            if (train != null && source.entityId() >= 0 && source.entityId() < train.carriages.size()) {
                Carriage.DimensionalCarriageEntity dce = train.carriages.get(source.entityId()).getDimensionalIfPresent(level.dimension());
                if (dce != null && dce.positionAnchor != null) return dce.positionAnchor;
            }
        }
        return null;
    }

    @Override
    public @Nullable Vec3 previousPosition(Level level, HornSource source) {
        AbstractContraptionEntity entity = ContraptionHorns.entity(level, source);
        return entity == null ? null : entity.toGlobalVector(Vec3.atCenterOf(source.pos()), 0f, true);
    }

    /** Any carriage of the same train, or the same contraption. */
    @Override
    public boolean sharesVehicle(Level level, HornSource source, Entity listener) {
        UUID id = source.container().orElse(null);
        if (id == null) return false;
        boolean carriage = ContraptionHorns.CARRIAGE.equals(source.kind());
        for (Entity vehicle = listener.getVehicle(); vehicle != null; vehicle = vehicle.getVehicle()) {
            if (carriage ? vehicle instanceof CarriageContraptionEntity c && id.equals(c.trainId) : id.equals(vehicle.getUUID())) return true;
        }
        return false;
    }

    @Override
    public boolean isValid(Level level, HornSource source) {
        AbstractContraptionEntity entity = ContraptionHorns.entity(level, source);
        if (entity == null) return false;
        StructureBlockInfo info = ContraptionHorns.blockInfo(entity, source.pos());
        return info != null && ContraptionHorns.definition(info.state()) != null;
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
        AbstractContraptionEntity entity = ContraptionHorns.entity(level, source);
        StructureBlockInfo info = entity == null ? null : ContraptionHorns.blockInfo(entity, source.pos());
        Direction direction = info == null ? null : local.apply(info.state());
        return direction == null ? null : entity.applyRotation(Vec3.atLowerCornerOf(direction.getNormal()), 1f).normalize();
    }

    @Override
    public boolean isSubmerged(Level level, HornSource source) {
        AbstractContraptionEntity entity = ContraptionHorns.entity(level, source);
        StructureBlockInfo info = entity == null ? null : ContraptionHorns.blockInfo(entity, source.pos());
        if (info == null) return false;
        BlockState state = info.state();
        return state.hasProperty(BlockStateProperties.WATERLOGGED) && state.getValue(BlockStateProperties.WATERLOGGED);
    }

    @Override
    public boolean syncsPosition() {
        return true;
    }

    /** The block entity Create renders for the moving block (client contraption), so its animation follows. */
    @Override
    public @Nullable HornClientState clientState(Level level, HornSource source) {
        AbstractContraptionEntity entity = ContraptionHorns.entity(level, source);
        Contraption contraption = entity == null ? null : entity.getContraption();
        if (contraption == null) return null;
        BlockEntity be = contraption.getBlockEntityClientSide(source.pos());
        return be instanceof HornStateHolder holder ? holder.hornClientState() : null;
    }
}
