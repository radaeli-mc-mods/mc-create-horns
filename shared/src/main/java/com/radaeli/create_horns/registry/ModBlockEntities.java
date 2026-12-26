package com.radaeli.create_horns.registry;

import java.util.function.Supplier;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import com.radaeli.create_horns.content.HornBlockEntity;
import com.radaeli.create_horns.content.WindSirenBlock;
import com.radaeli.create_horns.content.WindSirenBlockEntity;
import com.radaeli.create_horns.platform.HornRegistrar;

public final class ModBlockEntities {
    /** Set by {@link #register}. */
    public static Supplier<BlockEntityType<HornBlockEntity>> HORN;

    private ModBlockEntities() {}

    @SuppressWarnings("DataFlowIssue")
    public static void register(HornRegistrar registrar) {
        HORN = registrar.register(Registries.BLOCK_ENTITY_TYPE, "horn",
                () -> BlockEntityType.Builder.of(ModBlockEntities::create, ModBlocks.blocks()).build(null));
    }

    private static HornBlockEntity create(BlockPos pos, BlockState state) {
        return state.getBlock() instanceof WindSirenBlock ? new WindSirenBlockEntity(pos, state) : new HornBlockEntity(pos, state);
    }
}
