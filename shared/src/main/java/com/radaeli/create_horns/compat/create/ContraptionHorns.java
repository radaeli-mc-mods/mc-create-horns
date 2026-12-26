package com.radaeli.create_horns.compat.create;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;
import net.minecraft.world.phys.Vec3;

import com.simibubi.create.Create;
import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import com.simibubi.create.content.contraptions.Contraption;
import com.simibubi.create.content.trains.entity.Carriage;
import com.simibubi.create.content.trains.entity.CarriageContraptionEntity;
import com.simibubi.create.content.trains.entity.Train;

import com.radaeli.create_horns.CreateHorns;
import com.radaeli.create_horns.api.HornDefinition;
import com.radaeli.create_horns.api.HornSource;
import com.radaeli.create_horns.compat.VehicleHornSessions.Target;
import com.radaeli.create_horns.compat.VehicleProvider;
import com.radaeli.create_horns.compat.network.VehicleHornPayload;
import com.radaeli.create_horns.content.HornDefinitionHolder;
import com.radaeli.create_horns.content.HornPart;
import com.radaeli.create_horns.content.LargeHornBlock;

/**
 * Horn blocks carried by Create contraptions. Two source kinds identify them:
 * <ul>
 *   <li>{@link #CONTRAPTION}: any contraption; {@code entityId} = contraption entity id, {@code container} =
 *       entity UUID, {@code pos} = local block position.</li>
 *   <li>{@link #CARRIAGE}: a train carriage; {@code container} = train id, {@code entityId} = carriage index,
 *       {@code pos} = local block position. Carriage entities are discarded and re-created as trains cross
 *       loaded/unloaded areas, so the train identity is the stable key.</li>
 * </ul>
 */
public final class ContraptionHorns {
    public static final ResourceLocation CONTRAPTION = CreateHorns.id("contraption");
    public static final ResourceLocation CARRIAGE = CreateHorns.id("carriage");

    private ContraptionHorns() {}

    /** One controller horn block of a contraption. */
    public record MountedHorn(AbstractContraptionEntity entity, BlockPos localPos, BlockState state, HornDefinition definition, int note) {
        public HornSource source() {
            return ContraptionHorns.source(entity, localPos);
        }

        public Vec3 worldPos() {
            return entity.toGlobalVector(Vec3.atCenterOf(localPos), 1f);
        }
    }

    /** The train or contraption whose controls the player is using. */
    public static @Nullable VehicleProvider.Vehicle controlledVehicle(ServerPlayer player, VehicleHornPayload payload) {
        int id = payload.contraptionId();
        ServerLevel level = player.serverLevel();
        if (id < 0 || !(level.getEntity(id) instanceof AbstractContraptionEntity entity)
                || !TrainHornEvents.isControlling(player, entity)) return null;
        List<Target> targets = new ArrayList<>();
        for (MountedHorn horn : vehicleHorns(level, entity)) {
            targets.add(new Target(horn.source(), horn.worldPos(), horn.definition().id(), horn.note()));
        }
        return new VehicleProvider.Vehicle(targets,
                p -> p.level().getEntity(id) instanceof AbstractContraptionEntity e && TrainHornEvents.isControlling(p, e));
    }

    /** The horn that the block sounds as on a contraption. A wind-driven one is silent there: only sublevels give it wind. */
    public static @Nullable HornDefinition definition(BlockState state) {
        return state.getBlock() instanceof HornDefinitionHolder holder && !holder.hornDefinition().windDriven() ? holder.hornDefinition() : null;
    }

    /** Whether the block owns the horn logic (the front part of a two-block horn delegates to the back). */
    public static boolean isController(BlockState state) {
        return !(state.getBlock() instanceof LargeHornBlock) || state.getValue(LargeHornBlock.PART) == HornPart.BACK;
    }

    /** Selected note stored in the captured block-entity data, or the definition's default. */
    public static int note(@Nullable CompoundTag blockEntityData, HornDefinition definition) {
        return definition.savedNote(blockEntityData);
    }

    public static HornSource source(AbstractContraptionEntity entity, BlockPos localPos) {
        if (entity instanceof CarriageContraptionEntity carriage && carriage.trainId != null) {
            return new HornSource(CARRIAGE, localPos.immutable(), carriage.carriageIndex, Optional.of(carriage.trainId));
        }
        return new HornSource(CONTRAPTION, localPos.immutable(), entity.getId(), Optional.of(entity.getUUID()));
    }

    /** The contraption entity a source of kind {@link #CONTRAPTION} or {@link #CARRIAGE} lives in, if present. */
    public static @Nullable AbstractContraptionEntity entity(Level level, HornSource source) {
        if (CARRIAGE.equals(source.kind())) {
            Train train = source.container().map(id -> train(level, id)).orElse(null);
            if (train == null || source.entityId() < 0 || source.entityId() >= train.carriages.size()) return null;
            Carriage.DimensionalCarriageEntity dce = train.carriages.get(source.entityId()).getDimensionalIfPresent(level.dimension());
            CarriageContraptionEntity entity = dce == null || dce.entity == null ? null : dce.entity.get();
            return entity != null && entity.isAlive() ? entity : null;
        }
        Entity entity = level.getEntity(source.entityId());
        UUID expected = source.container().orElse(null);
        if (entity instanceof AbstractContraptionEntity ace && (expected == null || expected.equals(ace.getUUID()))) {
            return ace.isAlive() ? ace : null;
        }
        if (expected != null && level instanceof ServerLevel server && server.getEntity(expected) instanceof AbstractContraptionEntity ace) {
            return ace.isAlive() ? ace : null;
        }
        return null;
    }

    public static @Nullable Train train(Level level, UUID trainId) {
        var railways = Create.RAILWAYS.sided(level);
        return railways == null ? null : railways.trains.get(trainId);
    }

    /** The captured block at a local position of the source's contraption. */
    public static @Nullable StructureBlockInfo blockInfo(AbstractContraptionEntity entity, BlockPos localPos) {
        Contraption contraption = entity.getContraption();
        return contraption == null ? null : contraption.getBlocks().get(localPos);
    }

    /** Every controller horn on one contraption. */
    public static List<MountedHorn> horns(AbstractContraptionEntity entity) {
        List<MountedHorn> horns = new ArrayList<>();
        Contraption contraption = entity.getContraption();
        if (contraption == null) return horns;
        for (Map.Entry<BlockPos, StructureBlockInfo> entry : contraption.getBlocks().entrySet()) {
            BlockState state = entry.getValue().state();
            HornDefinition def = definition(state);
            if (def == null || !isController(state)) continue;
            horns.add(new MountedHorn(entity, entry.getKey(), state, def, note(entry.getValue().nbt(), def)));
        }
        return horns;
    }

    /** Carriage entities of a train present in {@code level} (carriage order; missing ones skipped). */
    public static List<CarriageContraptionEntity> carriageEntities(Level level, Train train) {
        List<CarriageContraptionEntity> entities = new ArrayList<>();
        for (Carriage carriage : train.carriages) {
            Carriage.DimensionalCarriageEntity dce = carriage.getDimensionalIfPresent(level.dimension());
            CarriageContraptionEntity entity = dce == null || dce.entity == null ? null : dce.entity.get();
            if (entity != null && entity.isAlive()) entities.add(entity);
        }
        return entities;
    }

    /** Every controller horn on a whole train (or on the single contraption when it is not a carriage). */
    public static List<MountedHorn> vehicleHorns(Level level, AbstractContraptionEntity entity) {
        if (entity instanceof CarriageContraptionEntity carriage && carriage.trainId != null) {
            Train train = train(level, carriage.trainId);
            if (train != null) {
                List<MountedHorn> horns = new ArrayList<>();
                for (CarriageContraptionEntity e : carriageEntities(level, train)) horns.addAll(horns(e));
                return horns;
            }
        }
        return horns(entity);
    }
}
