package com.radaeli.create_horns.registry;

import java.util.function.Supplier;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

import com.radaeli.create_horns.CreateHorns;
import com.radaeli.create_horns.content.HornBlockEntity;

public final class ModBlockEntities {
    private static final DeferredRegister<BlockEntityType<?>> TYPES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, CreateHorns.MOD_ID);

    @SuppressWarnings("DataFlowIssue")
    public static final Supplier<BlockEntityType<HornBlockEntity>> HORN = TYPES.register("horn",
            () -> BlockEntityType.Builder.of(HornBlockEntity::new, ModBlocks.blocks()).build(null));

    private ModBlockEntities() {}

    public static void register(IEventBus modBus) {
        TYPES.register(modBus);
    }
}
