package com.radaeli.create_horns.content;

import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import com.radaeli.create_horns.api.HornDefinition;

/** Command-only preview. Each outline uses the local coordinates of its own block, facing north. */
public final class AirshipTyfonPreviewBlock extends LargeHornBlock {
    private static final Map<Direction, VoxelShape> FRONT = HornShapes.allDirections(Shapes.or(
            box(1, 0, 2, 15, 2, 15),
            box(6, 2, 6, 10, 4, 8),
            resonator(4), resonator(12)));
    private static final Map<Direction, VoxelShape> BACK = HornShapes.allDirections(Shapes.or(
            box(1, 0, 1, 15, 2, 15),
            box(3, 2, 4, 13, 4, 12),
            box(2, 4, 2, 14, 13, 14),
            box(1.5, 3.5, 3, 14.5, 13.5, 4),
            box(1.5, 3.5, 12, 14.5, 13.5, 13),
            box(5, 13, 5, 11, 15, 11),
            box(7, 15, 7, 9, 16, 9),
            box(4, 6, 14, 12, 12, 15),
            box(6, 7, 15, 10, 11, 16),
            box(14, 6, 5, 15, 12, 11), // gauge and pointer
            box(15, 7, 7, 16, 10, 10),
            box(1, 7, 6, 2, 11, 10), // bleed valve
            box(0, 8, 7, 1, 10, 9),
            box(2, 7, 0, 6, 11, 2),
            box(10, 7, 0, 14, 11, 2)));

    private static VoxelShape resonator(int x) {
        return Shapes.or(
                box(x - 2, 2, 6, x + 2, 6.25, 8),
                box(x - 1.5, 7.5, 13, x + 1.5, 10.5, 16),
                box(x - 2.5, 6.5, 9, x + 2.5, 11.5, 13),
                box(x - 3, 6, 5, x + 3, 12, 9),
                box(x - 3.5, 5.5, 2, x + 3.5, 12.5, 5),
                box(x - 3.5, 5.5, 0, x + 3.5, 6.5, 2),
                box(x - 3.5, 11.5, 0, x + 3.5, 12.5, 2),
                box(x - 3.5, 6.5, 0, x - 2.5, 11.5, 2),
                box(x + 2.5, 6.5, 0, x + 3.5, 11.5, 2));
    }

    public AirshipTyfonPreviewBlock(HornDefinition definition, Properties properties) {
        super(definition, properties.pushReaction(PushReaction.BLOCK).noLootTable());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return (state.getValue(PART) == HornPart.FRONT ? FRONT : BACK).get(state.getValue(FACING));
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        // Keep the production horn's solid volumes independent of the preview outline.
        return super.getShape(state, level, pos, context);
    }

    @Override
    public ItemStack getCloneItemStack(BlockState state, HitResult target, LevelReader level, BlockPos pos, Player player) {
        return ItemStack.EMPTY;
    }
}
