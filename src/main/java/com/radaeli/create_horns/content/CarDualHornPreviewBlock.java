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

/** Static outline of the command-only Dual Snail Horn at rest, in north-facing model pixels. */
public final class CarDualHornPreviewBlock extends HornBlock {
    private static final Map<Direction, VoxelShape> OUTLINE = HornShapes.allDirections(Shapes.or(
            box(5, 3, 15, 11, 9, 16), // plate
            box(7, 5, 11, 9, 7, 15), // stem and arms also enclose the internal axle
            box(3, 5, 11, 13, 7, 13),
            box(6.5, 7, 13, 9.5, 9, 15), // relay
            box(7.5, 9, 13.5, 8.5, 10, 14.5),
            box(1, 7, 8, 6, 11, 13), // low shell and brass hub
            box(1, 11, 8, 6, 12, 12),
            box(0, 8, 9, 1, 11, 12),
            box(1.5, 5, 6, 5.5, 9, 8),
            rim(1, 4.5, 4, 5),
            box(10, 7, 9, 14, 10, 13), // high shell and brass hub
            box(10, 10, 9, 14, 11, 12),
            box(14, 8, 10, 15, 10, 12),
            box(10.5, 6, 7, 13.5, 9, 9),
            rim(10, 5.5, 5, 4)));

    private static VoxelShape rim(double x, double y, double z, double size) {
        return Shapes.or(
                box(x, y, z, x + size, y + 1, z + 2),
                box(x, y + size - 1, z, x + size, y + size, z + 2),
                box(x, y + 1, z, x + 1, y + size - 1, z + 2),
                box(x + size - 1, y + 1, z, x + size, y + size - 1, z + 2));
    }

    public CarDualHornPreviewBlock(HornDefinition definition, Properties properties) {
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
