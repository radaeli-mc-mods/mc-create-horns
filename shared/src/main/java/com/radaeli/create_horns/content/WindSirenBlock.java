package com.radaeli.create_horns.content;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import com.radaeli.create_horns.api.HornDefinition;

/** A horn that the wind of a moving vehicle sounds, once a redstone signal arms it: {@link WindSirenBlockEntity}. */
public class WindSirenBlock extends HornBlock {
    public WindSirenBlock(HornDefinition definition, Properties properties) {
        super(definition, properties);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new WindSirenBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return (l, p, s, be) -> {
            if (be instanceof WindSirenBlockEntity siren) siren.tickWind();
        };
    }
}
