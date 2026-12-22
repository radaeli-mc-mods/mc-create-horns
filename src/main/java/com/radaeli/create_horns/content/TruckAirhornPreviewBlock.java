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

/** Static outline of the command-only truck airhorn at rest, in north-facing model pixels. */
public final class TruckAirhornPreviewBlock extends HornBlock {
    private static final Map<Direction, VoxelShape> OUTLINE = HornShapes.allDirections(Shapes.or(
            box(1, 4, 15, 15, 13, 16), // plate and distributor
            box(2, 6, 12, 14, 12, 15),
            box(6, 12, 12.5, 10, 14, 14.5), // valve and cap
            box(7, 14, 13, 9, 15, 14),
            box(7, 3, 12.5, 9, 6, 14.5), // inlet and flange
            box(6, 2, 12, 10, 3, 15),
            trumpet(4, 1), trumpet(12, 4)));

    private static VoxelShape trumpet(int x, int z) {
        return Shapes.or(
                box(x - 3, 7, z - 1, x + 3, 13, z + 2), // closed cap and lip
                box(x - 3, 13, z - 1, x + 3, 14, z), // knuckles
                box(x - 1, 13, z, x + 1, 14, z + 1), // lug
                box(x - 2, 8, z + 2, x + 2, 12, z + 3),
                box(x - 1.5, 8.5, z + 3, x + 1.5, 11.5, z + 5),
                box(x - 1, 9, z + 5, x + 1, 11, 11),
                box(x - 1.5, 8.5, 11, x + 1.5, 11.5, 12));
    }

    public TruckAirhornPreviewBlock(HornDefinition definition, Properties properties) {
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
