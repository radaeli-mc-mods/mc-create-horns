package com.radaeli.create_horns.content;

import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import com.radaeli.create_horns.api.HornDefinition;

/** Static outline of the command-only submarine klaxon at rest, in north-facing model pixels. */
public final class SubmarineKlaxonPreviewBlock extends HornBlock {
    private static final Map<Direction, VoxelShape> OUTLINE = HornShapes.allDirections(Shapes.or(
            box(1, 1, 14, 15, 12, 16),
            box(2, 2, 5, 14, 11, 14),
            box(1.5, 1.5, 5, 14.5, 11.5, 6),
            box(1.5, 1.5, 12, 14.5, 11.5, 13),
            box(2, 2, 3, 14, 11, 5), // frame with closed louvers
            box(2, 2, 0, 3, 11, 1),
            box(13, 2, 0, 14, 11, 1),
            box(3, 10, 0, 13, 11, 1),
            box(3, 2, 0, 13, 3, 1),
            box(5.5, 3, 0, 6.5, 10, 1),
            box(9.5, 3, 0, 10.5, 10, 1),
            box(2, 10, 1, 3, 11, 3), // cage ties
            box(13, 10, 1, 14, 11, 3),
            box(2, 2, 1, 3, 3, 3),
            box(13, 2, 1, 14, 3, 3),
            box(5, 11, 6, 11, 16, 12))); // beacon cage

    public SubmarineKlaxonPreviewBlock(HornDefinition definition, Properties properties) {
        super(definition, properties.noLootTable());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return OUTLINE.get(state.getValue(FACING));
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return super.getShape(state, level, pos, context);
    }

    @Override
    public ItemStack getCloneItemStack(BlockState state, HitResult target, LevelReader level, BlockPos pos, Player player) {
        return ItemStack.EMPTY;
    }
}
