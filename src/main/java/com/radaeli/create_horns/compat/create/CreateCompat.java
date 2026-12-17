package com.radaeli.create_horns.compat.create;

import net.minecraft.world.level.block.Block;

import com.simibubi.create.api.behaviour.interaction.MovingInteractionBehaviour;
import com.simibubi.create.api.behaviour.movement.MovementBehaviour;
import com.simibubi.create.api.contraption.BlockMovementChecks;
import com.simibubi.create.api.contraption.BlockMovementChecks.CheckResult;

import com.radaeli.create_horns.api.PositionResolvers;
import com.radaeli.create_horns.content.LargeHornBlock;
import com.radaeli.create_horns.content.contraption.HornMovementBehaviour;
import com.radaeli.create_horns.content.contraption.HornMovingInteraction;
import com.radaeli.create_horns.registry.ModBlocks;

/** Registers horn support for Create contraptions and trains. */
public final class CreateCompat {
    private CreateCompat() {}

    public static void registerResolvers() {
        ContraptionHornResolver resolver = new ContraptionHornResolver();
        PositionResolvers.register(ContraptionHorns.CONTRAPTION, resolver);
        PositionResolvers.register(ContraptionHorns.CARRIAGE, resolver);
    }

    public static void registerBehaviours() {
        HornMovementBehaviour movement = new HornMovementBehaviour();
        HornMovingInteraction interaction = new HornMovingInteraction();
        ModBlocks.all().values().forEach(holder -> {
            Block block = holder.get();
            MovementBehaviour.REGISTRY.register(block, movement);
            MovingInteractionBehaviour.REGISTRY.register(block, interaction);
        });
        registerLargeHornMovementChecks();
    }

    /**
     * Two-block horns use {@code PushReaction.BLOCK} so vanilla pistons cannot split them, which blocks
     * Create's fallback movement check. Also keep both halves attached together, avoid pre-placement
     * {@code updateShape} tearing them apart on disassembly (brittle), and stay glueable on all faces.
     */
    private static void registerLargeHornMovementChecks() {
        BlockMovementChecks.registerMovementAllowedCheck((state, level, pos) ->
                state.getBlock() instanceof LargeHornBlock ? CheckResult.SUCCESS : CheckResult.PASS);
        BlockMovementChecks.registerAttachedCheck((state, level, pos, side) ->
                state.getBlock() instanceof LargeHornBlock && side == LargeHornBlock.partnerDirection(state)
                        ? CheckResult.SUCCESS
                        : CheckResult.PASS);
        BlockMovementChecks.registerBrittleCheck(state ->
                state.getBlock() instanceof LargeHornBlock ? CheckResult.SUCCESS : CheckResult.PASS);
        BlockMovementChecks.registerNotSupportiveCheck((state, side) ->
                state.getBlock() instanceof LargeHornBlock ? CheckResult.FAIL : CheckResult.PASS);
    }
}
