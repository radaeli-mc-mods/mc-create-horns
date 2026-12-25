package com.radaeli.create_horns.content;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

/** The methods of a horn item that have another signature in each version of the game. */
abstract class HornItemBase extends BlockItem {
    HornItemBase(Block block, Properties properties) {
        super(block, properties);
    }

    /** How long it can be held in use; 0 when it is used at once. */
    protected int holdTicks() {
        return 0;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return holdTicks();
    }
}
