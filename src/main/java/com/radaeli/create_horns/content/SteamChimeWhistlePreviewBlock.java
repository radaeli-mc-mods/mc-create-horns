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

/** Static outline of the command-only steam chime whistle at rest, in north-facing model pixels. */
public final class SteamChimeWhistlePreviewBlock extends HornBlock {
    private static final Map<Direction, VoxelShape> OUTLINE = HornShapes.allDirections(Shapes.or(
            box(4, 4, 15, 12, 12, 16), // flange
            box(5, 6, 12, 11, 10, 15), box(6, 5, 12, 10, 11, 15), // chest
            box(4, 5, 10, 12, 11, 12), box(5, 4, 10, 11, 12, 12), // bowl
            pipe(8, 9.5, 0), pipe(6, 6.5, 2), pipe(10, 6.5, 4),
            box(7.5, 6, 5, 8.5, 8, 10), // connecting rod
            box(11, 6, 12, 13, 10, 15), // valve chest
            box(13, 7, 12, 14, 9, 14), // pivot, lever and knob
            box(13, 8, 8, 14, 9, 12),
            box(13, 7, 7, 15, 9, 8),
            box(11, 11, 11, 14, 12, 12), // anchor and spring
            box(13, 9, 11, 14, 11, 12)));

    private static VoxelShape pipe(int x, double y, int z) {
        return Shapes.or(
                box(x - 2, y - 2, z, x + 2, y + 2, z + 1),
                box(x - 1.5, y - 1.5, z + 1, x + 1.5, y + 1.5, 10));
    }

    public SteamChimeWhistlePreviewBlock(HornDefinition definition, Properties properties) {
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
