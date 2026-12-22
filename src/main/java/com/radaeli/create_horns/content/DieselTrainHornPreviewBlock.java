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

/** Static outline of the command-only diesel train horn at rest, in north-facing model pixels. */
public final class DieselTrainHornPreviewBlock extends HornBlock {
    private static final Map<Direction, VoxelShape> OUTLINE = HornShapes.allDirections(Shapes.or(
            box(2, 1, 15, 14, 6, 16), // plate, bracket and inlet
            box(4, 2, 8, 12, 5, 15),
            box(7, 0, 10, 9, 2, 14),
            box(5, 5, 9, 11, 6, 11), // manifold
            box(1, 6, 8, 15, 9, 11),
            front(3, 0), front(8, 1), front(13, 3),
            rear(5, 14), rear(11, 13)));

    private static VoxelShape front(int x, int z) {
        return Shapes.or(rim(x, 8, z),
                box(x - 1.5, 6.5, z + 2, x + 1.5, 9.5, z + 3),
                box(x - 1, 7, z + 3, x + 1, 9, 7),
                box(x - 1.5, 6.5, 7, x + 1.5, 9.5, 8));
    }

    private static VoxelShape rear(int x, int z) {
        return Shapes.or(rim(x, 12, z - 2),
                box(x - 1.5, 10.5, z - 4, x + 1.5, 13.5, z - 2),
                box(x - 1, 9, Math.max(z - 5, 8.125), x + 1, 13, z - 4));
    }

    private static VoxelShape rim(int x, int y, int z) {
        return Shapes.or(
                box(x - 2, y + 1, z, x + 2, y + 2, z + 2),
                box(x - 2, y - 2, z, x + 2, y - 1, z + 2),
                box(x - 2, y - 1, z, x - 1, y + 1, z + 2),
                box(x + 1, y - 1, z, x + 2, y + 1, z + 2));
    }

    public DieselTrainHornPreviewBlock(HornDefinition definition, Properties properties) {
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
