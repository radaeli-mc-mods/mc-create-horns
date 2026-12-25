package com.radaeli.create_horns.registry;

import java.util.function.Supplier;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;

import com.radaeli.create_horns.content.HornBlockEntity;
import com.radaeli.create_horns.platform.HornRegistrar;

public final class ModBlockEntities {
    /** Set by {@link #register}. */
    public static Supplier<BlockEntityType<HornBlockEntity>> HORN;

    private ModBlockEntities() {}

    @SuppressWarnings("DataFlowIssue")
    public static void register(HornRegistrar registrar) {
        HORN = registrar.register(Registries.BLOCK_ENTITY_TYPE, "horn",
                () -> BlockEntityType.Builder.of(HornBlockEntity::new, ModBlocks.blocks()).build(null));
    }
}
