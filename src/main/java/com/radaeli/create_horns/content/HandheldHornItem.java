package com.radaeli.create_horns.content;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

import com.radaeli.create_horns.api.HornDefinition;
import com.radaeli.create_horns.api.HornSource;
import com.radaeli.create_horns.api.HornTrigger;
import com.radaeli.create_horns.api.HornsApi;
import com.radaeli.create_horns.config.HornsServerConfig;
import com.radaeli.create_horns.registry.HornDefinitions;
import com.radaeli.create_horns.server.BulbHornCycle;

/**
 * Block item of a handheld horn ({@code bike_bell}, {@code bulb_horn}): right-click on a block places it,
 * right-click in the air rings it at the player, following them ({@link HornSource#entity}).
 */
public class HandheldHornItem extends BlockItem implements HornDefinitionHolder {
    private final HornDefinition definition;

    public HandheldHornItem(Block block, HornDefinition definition, Properties properties) {
        super(block, properties);
        this.definition = definition;
    }

    @Override
    public HornDefinition hornDefinition() {
        return definition;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (definition.base() == HornDefinitions.BULB_HORN) {
            if (level instanceof ServerLevel server) BulbHornCycle.press(server, player, hand);
            return InteractionResultHolder.consume(stack);
        }
        if (level instanceof ServerLevel server) {
            boolean played = HornsApi.start(server, HornSource.entity(player.getId()), player.getEyePosition(),
                    definition.id(), definition.defaultNote(), HornTrigger.CLICK);
            int cooldown = HornsServerConfig.SPEC.isLoaded() ? HornsServerConfig.CLICK_COOLDOWN_TICKS.get() : 4;
            if (played && cooldown > 0) player.getCooldowns().addCooldown(this, cooldown);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
