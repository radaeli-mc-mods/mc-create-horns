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

/** Selection and collision share the rest mesh. The spigot is entirely inside the ring and neck. */
public final class BulbHornPreviewBlock extends HornBlock {
    private static final Map<Direction, VoxelShape> SHAPE = HornShapes.allDirections(Shapes.or(
            box(6, 4, 15, 10, 8, 16), // mount_plate
            box(7, 5, 8, 9, 6, 15), // bracket_arm
            box(7, 6, 8.5, 9, 8, 9.5), // bracket_post
            box(6.5, 7.5, 8, 9.5, 10.5, 10), // throat_clamp
            box(6.5, 7.5, 10, 9.5, 10.5, 11), // bulb_ring
            box(7, 8, 6, 9, 10, 8), // horn_throat
            box(6.5, 7.5, 5, 9.5, 10.5, 6), // horn_collar
            box(6, 7, 4, 10, 11, 5), // horn_flare
            box(5, 11, 2, 11, 12, 4), // horn_mouth_top
            box(5, 6, 2, 11, 7, 4), // horn_mouth_bottom
            box(5, 7, 2, 6, 11, 4), // horn_mouth_west
            box(10, 7, 2, 11, 11, 4), // horn_mouth_east
            box(6, 7, 11, 10, 11, 12), // bulb_neck
            box(5.5, 6.5, 12, 10.5, 11.5, 14), // bulb_body
            box(6.5, 7.5, 14, 9.5, 10.5, 15))); // bulb_rear

    public BulbHornPreviewBlock(HornDefinition definition, Properties properties) {
        super(definition, properties.noLootTable());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE.get(state.getValue(FACING));
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return getShape(state, level, pos, context);
    }

    @Override
    public ItemStack getCloneItemStack(BlockState state, HitResult target, LevelReader level, BlockPos pos, Player player) {
        return ItemStack.EMPTY;
    }
}
