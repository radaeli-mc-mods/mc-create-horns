package com.radaeli.create_horns.content;

import java.util.Map;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import com.simibubi.create.api.contraption.transformable.TransformableBlock;
import com.simibubi.create.content.contraptions.StructureTransform;
import com.simibubi.create.content.equipment.wrench.IWrenchable;

import com.radaeli.create_horns.CreateHorns;
import com.radaeli.create_horns.api.HornDefinition;
import com.radaeli.create_horns.api.HornsApi;

/**
 * Tier 1–3 horn: one block, 6-way {@code facing} (the mouth points out of the face it was placed on),
 * {@code heading} (where the player looked, on a floor or ceiling only) and {@code waterlogged}.
 * Right-click sounds it, the Wrench tunes it, sneak-Wrench keeps Create's dismantle.
 * Rendered as the baked {@code block/<id>/block} model; moving parts are drawn by the render module.
 */
public class HornBlock extends HornBlockBase implements EntityBlock, SimpleWaterloggedBlock, IWrenchable, TransformableBlock {
    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    /** Always north on a wall. North is also how every horn stood before this property existed. */
    public static final DirectionProperty HEADING = DirectionProperty.create("heading", Direction.Plane.HORIZONTAL);
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    public static final TagKey<Item> WRENCHES = TagKey.create(Registries.ITEM, CreateHorns.id("wrenches"));

    /** By heading, then by facing. */
    private final Map<Direction, Map<Direction, VoxelShape>> shapes;
    private final Map<Direction, Map<Direction, VoxelShape>> outlines;

    public HornBlock(HornDefinition definition, Properties properties) {
        super(definition, properties);
        this.shapes = HornShapes.allHeadings(definition.shapeNorth());
        this.outlines = HornShapes.allHeadings(definition.outlineNorth());
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(HEADING, Direction.NORTH)
                .setValue(WATERLOGGED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, HEADING, WATERLOGGED);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        boolean water = context.getLevel().getFluidState(context.getClickedPos()).getType() == Fluids.WATER;
        Direction facing = context.getClickedFace();
        return defaultBlockState().setValue(FACING, facing)
                .setValue(HEADING, facing.getAxis().isVertical() ? context.getHorizontalDirection() : Direction.NORTH)
                .setValue(WATERLOGGED, water);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return outlines.get(HornOrientation.heading(state)).get(state.getValue(FACING));
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapes.get(HornOrientation.heading(state)).get(state.getValue(FACING));
    }

    @Override
    public FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override
    public BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level,
                                     BlockPos pos, BlockPos neighborPos) {
        if (state.getValue(WATERLOGGED)) level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return pointing(state, rotation.rotate(state.getValue(FACING)), rotation.rotate(HornOrientation.top(state)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        Direction facing = state.getValue(FACING);
        return state.rotate(mirror.getRotation(facing.getAxis().isVertical() ? HornOrientation.heading(state) : facing));
    }

    /** A contraption that stopped may have turned the horn around any axis. */
    @Override
    public BlockState transform(BlockState state, StructureTransform transform) {
        if (transform.mirror != null) state = mirror(state, transform.mirror);
        return pointing(state, transform.rotateFacing(state.getValue(FACING)), transform.rotateFacing(HornOrientation.top(state)));
    }

    private static BlockState pointing(BlockState state, Direction mouth, Direction top) {
        return state.setValue(FACING, mouth).setValue(HEADING, HornOrientation.heading(mouth, top));
    }

    // --- interaction ---

    @Override
    protected void press(BlockState state, Level level, BlockPos pos, Player player) {
        if (level.getBlockEntity(pos) instanceof HornBlockEntity be) {
            HornBlockEntity controller = be.controller();
            if (controller != null) controller.click(player);
        }
    }

    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        Level level = context.getLevel();
        if (level.getBlockEntity(context.getClickedPos()) instanceof HornBlockEntity be) {
            HornBlockEntity controller = be.controller();
            if (controller != null) controller.useWrench();
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    // --- redstone ---

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock, BlockPos neighborPos,
                                   boolean movedByPiston) {
        super.neighborChanged(state, level, pos, neighborBlock, neighborPos, movedByPiston);
        if (!level.isClientSide) updateRedstone(state, level, pos);
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!level.isClientSide && !oldState.is(this)) level.scheduleTick(pos, this, 1);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, net.minecraft.util.RandomSource random) {
        updateRedstone(state, level, pos);
    }

    protected void updateRedstone(BlockState state, Level level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof HornBlockEntity be) be.updateRedstone(level.hasNeighborSignal(pos));
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level instanceof ServerLevel server) {
            HornsApi.stop(server, com.radaeli.create_horns.api.PositionResolvers.blockSource(level, pos));
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    // --- block entity ---

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new HornBlockEntity(pos, state);
    }
}
