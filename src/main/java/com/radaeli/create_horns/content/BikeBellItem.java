package com.radaeli.create_horns.content;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

import com.radaeli.create_horns.api.HornDefinition;
import com.radaeli.create_horns.server.BikeBellCycle;

/** Holding use keeps the bell raised and repeats the lever pull ({@link BikeBellCycle}). */
public final class BikeBellItem extends HandheldHornItem {
    public BikeBellItem(Block block, HornDefinition definition, Properties properties) {
        super(block, definition, properties);
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 72000;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        player.startUsingItem(hand);
        if (level instanceof ServerLevel server && player.isUsingItem() && player.getUsedItemHand() == hand) {
            BikeBellCycle.press(server, player, hand);
        }
        return InteractionResultHolder.consume(player.getItemInHand(hand));
    }
}
