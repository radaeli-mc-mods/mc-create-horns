package com.radaeli.create_horns.compat.create;

import net.minecraft.world.level.block.Block;

import com.simibubi.create.api.behaviour.interaction.MovingInteractionBehaviour;
import com.simibubi.create.api.behaviour.movement.MovementBehaviour;

import com.radaeli.create_horns.api.PositionResolvers;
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
    }
}
