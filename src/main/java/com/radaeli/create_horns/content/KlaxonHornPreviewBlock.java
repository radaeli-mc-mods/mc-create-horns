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

/** Static outline of the command-only Classic Klaxon at rest, in north-facing model pixels. */
public final class KlaxonHornPreviewBlock extends HornBlock {
    private static final Map<Direction, VoxelShape> OUTLINE = HornShapes.allDirections(Shapes.or(
            box(5, 2, 15, 11, 14, 16), // wall plate
            box(3.5, 7, 13.75, 12.5, 9, 14.75), // strap
            box(6.5, 12, 12.5, 9.5, 13, 14.5), // terminal
            box(7.5, 13, 13, 8.5, 14, 14),
            // Enclose the swept rotor between the two plates. Keep the four corner bars selectable.
            box(4, 5, 10, 12, 11, 15),
            box(5, 4, 10, 11, 12, 15),
            box(4.5, 4.5, 11, 11.5, 11.5, 13.5),
            box(7, 7, 7, 9, 9, 10), // throat and collar
            box(6.5, 6.5, 8, 9.5, 9.5, 9),
            box(6.5, 6.5, 6, 9.5, 9.5, 7), // flare
            box(6, 6, 5, 10, 10, 6),
            box(5, 5, 4, 11, 11, 5),
            box(4, 11, 2, 12, 12, 4), // open lip
            box(4, 4, 2, 12, 5, 4),
            box(4, 5, 2, 5, 11, 4),
            box(11, 5, 2, 12, 11, 4)));

    public KlaxonHornPreviewBlock(HornDefinition definition, Properties properties) {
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
