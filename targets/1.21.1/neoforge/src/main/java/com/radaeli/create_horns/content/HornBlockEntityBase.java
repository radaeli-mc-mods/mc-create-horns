package com.radaeli.create_horns.content;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;

/** Saves and loads with the signatures of this version of the game. */
abstract class HornBlockEntityBase extends SmartBlockEntity {
    HornBlockEntityBase(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    protected abstract void save(CompoundTag tag, boolean clientPacket);

    protected abstract void load(CompoundTag tag, boolean clientPacket);

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        save(tag, clientPacket);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        load(tag, clientPacket);
    }
}
