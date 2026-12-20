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
public final class ShipFoghornPreviewBlock extends LargeHornBlock {
    private static final Map<Direction, VoxelShape> FRONT = HornShapes.allDirections(Shapes.or(
            box(1, 2, 2, 15, 16, 4),     // rim and grille
            box(2, 3, 4, 14, 15, 7),
            box(3, 4, 7, 13, 14, 10),
            box(4, 5, 10, 12, 13, 13),
            box(5, 6, 13, 11, 12, 16),
            box(4.5, 5.5, 13.5, 11.5, 12.5, 14.5), // neck band
            box(2, 0, 5, 14, 2, 16),     // plinth and saddle
            box(4, 2, 8, 12, 3.625, 10),
            box(14, 9, 15, 16, 11, 16))); // piston head crosses the seam at rest
    private static final Map<Direction, VoxelShape> BACK = HornShapes.allDirections(Shapes.or(
            box(2, 0, 0, 14, 2, 15),
            box(4, 2, 3, 12, 3, 14),
            box(4.5, 5.5, 0, 11.5, 12.5, 1), // socket
            box(4, 5, 1, 12, 13, 3),         // flange
            // The chamber sits one pixel below the two separate brass bands.
            box(2, 5, 3, 14, 13, 14),
            box(4, 3, 3, 12, 15, 14),
            box(1, 4, 4, 14, 14, 5),         // front band, with a slot for the rod
            box(3, 2, 4, 13, 16, 5),
            box(14, 4, 4, 15, 9, 5),
            box(14, 11, 4, 15, 14, 5),
            box(1, 4, 12, 15, 14, 13),       // rear band
            box(3, 2, 12, 13, 16, 13),
            box(3, 6, 14, 13, 12, 15),       // diaphragm cover
            box(5, 4, 14, 11, 14, 15),
            box(6, 7, 15, 10, 11, 16),
            box(14.5, 9.5, 0, 15.5, 10.5, 5), // exposed rod
            box(14, 8.5, 5, 16, 11.5, 12),
            box(0, 10, 9.5, 2, 12, 11.5)));

    public ShipFoghornPreviewBlock(HornDefinition definition, Properties properties) {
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
