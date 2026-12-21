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

/** Static outline of the command-only bell at rest, in north-facing model pixels. */
public final class BikeBellPreviewBlock extends HornBlock {
    private static final Map<Direction, VoxelShape> OUTLINE = HornShapes.allDirections(Shapes.or(
            box(5.5, 5.5, 15, 10.5, 10.5, 16), // plate
            box(6.5, 6.5, 13, 9.5, 9.5, 15), // hub and collar
            box(5, 5, 12, 11, 11, 13), // rim
            box(5.5, 5.5, 10, 10.5, 10.5, 12), // shell
            box(7, 7, 9, 9, 9, 10), // cap
            box(7.5, 7.5, 8, 8.5, 8.5, 9), // bolt
            box(9.5, 7.5, 13, 12.5, 8.5, 14), // arm
            box(12.5, 7, 12.5, 13.5, 10, 14.5))); // paddle

    public BikeBellPreviewBlock(HornDefinition definition, Properties properties) {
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
