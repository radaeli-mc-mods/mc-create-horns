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

/** Static outline of the command-only brass bugle at rest, in north-facing model pixels. */
public final class BrassBuglePreviewBlock extends HornBlock {
    private static final Map<Direction, VoxelShape> OUTLINE = HornShapes.allDirections(Shapes.or(
            box(5, 3, 15, 11, 13, 16), // wall plate, clamp and copper inlet
            box(6.5, 6.5, 13, 9.5, 9.5, 15),
            box(7, 1, 13, 9, 6, 15),
            box(6, 0, 12.5, 10, 1, 15.5),
            box(7, 5, 11, 9, 11, 13), // coil with an open centre
            box(7, 3, 6, 9, 5, 13),
            box(6.5, 2.5, 8.5, 9.5, 5.5, 9.5),
            box(7, 5, 6, 9, 9, 8),
            box(7, 9, 6, 9, 11, 11),
            box(9, 9, 11, 10, 11, 13), // valve boss, shaft and cross handle
            box(10, 9.5, 11.5, 12, 10.5, 12.5),
            box(11, 9.5, 9.5, 12, 10.5, 11.5),
            box(11, 8.5, 8.5, 12, 11.5, 9.5),
            box(10.5, 9.5, 8.5, 12.5, 10.5, 9.5),
            box(6.5, 8.5, 5, 9.5, 11.5, 6), // throat, collar, flare and open lip
            box(6, 8, 4, 10, 12, 5),
            box(5, 7, 3, 11, 13, 4),
            box(4, 13, 1, 12, 14, 3),
            box(4, 6, 1, 12, 7, 3),
            box(4, 7, 1, 5, 13, 3),
            box(11, 7, 1, 12, 13, 3)));

    public BrassBuglePreviewBlock(HornDefinition definition, Properties properties) {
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
