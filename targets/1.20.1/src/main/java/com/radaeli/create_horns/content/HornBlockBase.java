package com.radaeli.create_horns.content;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;

import com.radaeli.create_horns.api.HornDefinition;

/** The methods of a horn block that have another signature in each version of the game. */
@SuppressWarnings("deprecation")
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
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        // Let the Wrench reach IWrenchable#onWrenched; any other item sounds the horn like an empty hand.
        // The other hand only gets here after the Wrench had nothing to do.
        if (hand != InteractionHand.MAIN_HAND || player.getItemInHand(hand).is(HornBlock.WRENCHES)) return InteractionResult.PASS;
        if (!level.isClientSide) press(state, level, pos, player);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        beforeDestroyed(level, pos, state, player);
        super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    public boolean isPathfindable(BlockState state, BlockGetter level, BlockPos pos, PathComputationType type) {
        return false;
    }
}
