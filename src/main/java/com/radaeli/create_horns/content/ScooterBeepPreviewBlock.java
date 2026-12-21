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

/** Static outline of the command-only Scooter Horn at rest, in north-facing model pixels. */
public final class ScooterBeepPreviewBlock extends HornBlock {
    private static final Map<Direction, VoxelShape> OUTLINE = HornShapes.allDirections(Shapes.or(
            box(6, 3, 15, 10, 7, 16), // plate
            box(7, 4, 12, 9, 6, 15), // foot
            box(7, 6, 12, 9, 10, 14), // stem
            box(7.5, 8.5, 14, 8.5, 9.5, 15), // nut
            box(6, 7, 11, 10, 11, 13), // coil
            box(5, 7, 9, 11, 11, 11), // disc
            box(6, 11, 8, 10, 12, 11),
            box(6, 6, 8, 10, 7, 11),
            box(5, 7, 8, 6, 11, 9), // rim
            box(10, 7, 8, 11, 11, 9),
            box(6, 7, 8.1875, 10, 11, 9), // recessed grille
            box(7, 8, 7, 9, 10, 9))); // cap

    public ScooterBeepPreviewBlock(HornDefinition definition, Properties properties) {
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
