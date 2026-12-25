package com.radaeli.create_horns.content;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;

import com.radaeli.create_horns.api.HornDefinition;

/** The methods of a horn block that have another signature in each version of the game. */
abstract class HornBlockBase extends Block implements HornDefinitionHolder {
    private final HornDefinition definition;

    HornBlockBase(HornDefinition definition, Properties properties) {
        super(properties);
        this.definition = definition;
    }

    @Override
    public HornDefinition hornDefinition() {
        return definition;
    }

    /** Right-click with anything but the Wrench, on the server. */
    protected abstract void press(BlockState state, Level level, BlockPos pos, Player player);

    /** A player is about to break the block. */
    protected void beforeDestroyed(Level level, BlockPos pos, BlockState state, Player player) {}

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        // Let the Wrench reach IWrenchable#onWrenched; any other item sounds the horn like an empty hand.
        if (stack.is(HornBlock.WRENCHES)) return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide) press(state, level, pos, player);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        beforeDestroyed(level, pos, state, player);
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }
}
