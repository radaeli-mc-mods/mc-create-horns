package com.radaeli.create_horns.content.contraption;

import org.jetbrains.annotations.Nullable;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;

import com.simibubi.create.api.behaviour.movement.MovementBehaviour;
import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import com.simibubi.create.content.contraptions.behaviour.MovementContext;
import com.simibubi.create.content.trains.entity.CarriageContraptionEntity;

import com.radaeli.create_horns.api.HornDefinition;
import com.radaeli.create_horns.api.HornSource;
import com.radaeli.create_horns.compat.VehicleHornHolds;
import com.radaeli.create_horns.compat.create.ContraptionHorns;
import com.radaeli.create_horns.compat.create.TrainHornEvents;
import com.radaeli.create_horns.content.HornBlockEntity;

/**
 * Horn blocks on Create contraptions and trains. The horn's sound, particles and world effects follow the
 * moving block through the contraption/carriage {@code PositionResolver}; this behaviour feeds it the inputs
 * that exist while moving: redstone inside the contraption ({@link ContraptionRedstone}) and, on trains, the
 * automatic arrival whistle ({@link TrainHornEvents}). Manual inputs (train whistle, vehicle key, clicks) come
 * in through their own handlers. Logic runs on the server only; the client side is driven by the horn payloads.
 */
public class HornMovementBehaviour implements MovementBehaviour {
    /** Per-actor runtime (not saved: redstone is re-read from the contraption after a reload). */
    private static final class Runtime {
        @Nullable HornSource source;
        boolean powered;
        long poweredSince;
    }

    @Override
    public void tick(MovementContext context) {
        if (!(context.world instanceof ServerLevel level)) return;
        AbstractContraptionEntity entity = context.contraption.entity;
        HornDefinition def = ContraptionHorns.definition(context.state);
        if (entity == null || def == null) return;
        if (entity instanceof CarriageContraptionEntity carriage) TrainHornEvents.observe(level, carriage);
        if (!ContraptionHorns.isController(context.state)) return;

        Runtime runtime = runtime(context);
        HornSource source = ContraptionHorns.source(entity, context.localPos);
        if (runtime.source != null && !runtime.source.equals(source)) releaseRedstone(level, runtime, false);
        runtime.source = source;

        boolean powered = ContraptionRedstone.hasSignal(context.contraption.getBlocks(), context.localPos, context.state);
        if (powered == runtime.powered) return;
        long now = level.getGameTime();
        if (powered) {
            runtime.powered = true;
            runtime.poweredSince = now;
            StructureBlockInfo info = context.contraption.getBlocks().get(context.localPos);
            int note = ContraptionHorns.note(info == null ? context.blockEntityData : info.nbt(), def);
            if (def.soundsWithWind(note)) return;
            VehicleHornHolds.hold(level, source, entity.toGlobalVector(context.localPos.getCenter(), 1f), def.id(), note, runtime);
        } else {
            releaseRedstone(level, runtime, now - runtime.poweredSince < HornBlockEntity.PULSE_THRESHOLD_TICKS);
        }
    }

    @Override
    public void onDisabledByControls(MovementContext context) {
        MovementBehaviour.super.onDisabledByControls(context);
        if (context.world instanceof ServerLevel level && context.temporaryData instanceof Runtime runtime) {
            releaseRedstone(level, runtime, false);
        }
    }

    @Override
    public void stopMoving(MovementContext context) {
        if (context.world instanceof ServerLevel level && context.temporaryData instanceof Runtime runtime) {
            releaseRedstone(level, runtime, false);
        }
    }

    private static void releaseRedstone(ServerLevel level, Runtime runtime, boolean pulse) {
        if (runtime.powered && runtime.source != null) VehicleHornHolds.release(level, runtime.source, runtime, pulse);
        runtime.powered = false;
    }

    private static Runtime runtime(MovementContext context) {
        if (context.temporaryData instanceof Runtime runtime) return runtime;
        Runtime runtime = new Runtime();
        context.temporaryData = runtime;
        return runtime;
    }
}
