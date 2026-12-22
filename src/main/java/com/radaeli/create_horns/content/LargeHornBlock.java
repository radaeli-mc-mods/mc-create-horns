package com.radaeli.create_horns.content;

import java.util.Map;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import com.simibubi.create.api.equipment.goggles.IProxyHoveringInformation;
import com.simibubi.create.content.equipment.wrench.IWrenchable;

import com.radaeli.create_horns.api.HornDefinition;
import com.radaeli.create_horns.api.HornsApi;

/**
 * Tier 4 two-block horn: {@code horizontal_facing} + {@code part=back|front}. The back part sits where the
 * player clicked; the front (mouth) is one block further along {@code facing}, i.e. away from the player.
 * Breaking either part breaks both and drops one item (the back part's loot table).
 */
public class LargeHornBlock extends Block implements EntityBlock, IWrenchable, HornDefinitionHolder, IProxyHoveringInformation {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final EnumProperty<HornPart> PART = EnumProperty.create("part", HornPart.class);

    private final HornDefinition definition;
    private final Map<Direction, VoxelShape> backShapes;
    private final Map<Direction, VoxelShape> frontShapes;
    private final Map<Direction, VoxelShape> backOutlines;
    private final Map<Direction, VoxelShape> frontOutlines;

    public LargeHornBlock(HornDefinition definition, Properties properties) {
        super(properties);
        this.definition = definition;
        this.backShapes = HornShapes.allDirections(definition.shapeNorth());
        this.frontShapes = HornShapes.allDirections(definition.frontShapeNorth());
        this.backOutlines = HornShapes.allDirections(definition.outlineNorth());
        this.frontOutlines = HornShapes.allDirections(definition.frontOutlineNorth());
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(PART, HornPart.BACK));
    }

    @Override
    public HornDefinition hornDefinition() {
        return definition;
    }

    public static BlockPos backPos(BlockPos pos, BlockState state) {
        return state.getValue(PART) == HornPart.BACK ? pos : pos.relative(state.getValue(FACING).getOpposite());
    }

    public static Direction partnerDirection(BlockState state) {
        Direction facing = state.getValue(FACING);
        return state.getValue(PART) == HornPart.BACK ? facing : facing.getOpposite();
    }

    public static BlockPos partnerPos(BlockPos pos, BlockState state) {
        return pos.relative(partnerDirection(state));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PART);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection();
        BlockPos front = context.getClickedPos().relative(facing);
        Level level = context.getLevel();
        if (!level.getWorldBorder().isWithinBounds(front) || !level.getBlockState(front).canBeReplaced(context)) return null;
        return defaultBlockState().setValue(FACING, facing).setValue(PART, HornPart.BACK);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide) {
            level.setBlock(pos.relative(state.getValue(FACING)), state.setValue(PART, HornPart.FRONT), Block.UPDATE_ALL);
        }
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level,
                                     BlockPos pos, BlockPos neighborPos) {
        Direction facing = state.getValue(FACING);
        Direction towardsPartner = partnerDirection(state);
        if (direction == towardsPartner) {
            boolean intact = neighborState.is(this) && neighborState.getValue(FACING) == facing
                    && neighborState.getValue(PART) != state.getValue(PART);
            if (!intact) return Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && state.getValue(PART) == HornPart.FRONT) {
            // The item drops from the back part: break it as if the player did (no drop in creative).
            BlockPos back = backPos(pos, state);
            BlockState backState = level.getBlockState(back);
            if (backState.is(this)) {
                if (player.isCreative()) {
                    level.setBlock(back, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
                    level.levelEvent(player, 2001, back, Block.getId(backState));
                } else {
                    level.destroyBlock(back, true, player);
                }
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return (state.getValue(PART) == HornPart.BACK ? backOutlines : frontOutlines).get(state.getValue(FACING));
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return (state.getValue(PART) == HornPart.BACK ? backShapes : frontShapes).get(state.getValue(FACING));
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    // --- interaction ---

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        if (stack.is(HornBlock.WRENCHES)) return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(backPos(pos, state)) instanceof HornBlockEntity be) be.click(player);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        Level level = context.getLevel();
        if (!level.isClientSide && level.getBlockEntity(backPos(context.getClickedPos(), state)) instanceof HornBlockEntity be) {
            be.cycleNote(context.getPlayer());
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public InteractionResult onSneakWrenched(BlockState state, UseOnContext context) {
        // Dismantle through the back part so the item (back loot table) is returned.
        if (state.getValue(PART) == HornPart.FRONT && context.getPlayer() != null) {
            BlockPos back = backPos(context.getClickedPos(), state);
            BlockState backState = context.getLevel().getBlockState(back);
            if (backState.is(this)) {
                BlockHitResult hit = new BlockHitResult(context.getClickLocation(), context.getClickedFace(), back, context.isInside());
                return IWrenchable.super.onSneakWrenched(backState, new UseOnContext(context.getPlayer(), context.getHand(), hit));
            }
        }
        return IWrenchable.super.onSneakWrenched(state, context);
    }

    @Override
    public BlockState getRotatedBlockState(BlockState original, Direction targetedFace) {
        return original; // rotating would tear the pair apart
    }

    // --- redstone: either part powers the horn ---

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock, BlockPos neighborPos,
                                   boolean movedByPiston) {
        super.neighborChanged(state, level, pos, neighborBlock, neighborPos, movedByPiston);
        if (!level.isClientSide) updateRedstone(state, level, pos);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!level.isClientSide && !oldState.is(this)) level.scheduleTick(pos, this, 1);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        updateRedstone(state, level, pos);
    }

    private void updateRedstone(BlockState state, Level level, BlockPos pos) {
        BlockPos back = backPos(pos, state);
        BlockPos front = back.relative(state.getValue(FACING));
        if (level.getBlockEntity(back) instanceof HornBlockEntity be) {
            be.updateRedstone(level.hasNeighborSignal(back) || level.hasNeighborSignal(front));
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && state.getValue(PART) == HornPart.BACK && level instanceof ServerLevel server) {
            HornsApi.stop(server, com.radaeli.create_horns.api.PositionResolvers.blockSource(level, pos));
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public BlockPos getInformationSource(Level level, BlockPos pos, BlockState state) {
        return backPos(pos, state);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new HornBlockEntity(pos, state);
    }
}
