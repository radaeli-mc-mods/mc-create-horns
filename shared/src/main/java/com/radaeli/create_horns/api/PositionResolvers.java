package com.radaeli.create_horns.api;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/** Registration hook for {@link PositionResolver}s, keyed by {@link HornSource#kind()}. */
public final class PositionResolvers {
    private static final Map<ResourceLocation, PositionResolver> RESOLVERS = new ConcurrentHashMap<>();

    private PositionResolvers() {}

    /** Registers (or replaces) the resolver for a source kind. Call from mod construction or common setup. */
    public static void register(ResourceLocation kind, PositionResolver resolver) {
        RESOLVERS.put(kind, resolver);
    }

    public static @Nullable PositionResolver get(ResourceLocation kind) {
        return RESOLVERS.get(kind);
    }

    /**
     * Maps a horn block position to its source. Compat modules use it to give blocks that live inside a
     * moving structure (e.g. a Sable sublevel plot) their own source kind; the result must depend only on
     * the level and position so start, release and stop always agree.
     */
    @FunctionalInterface
    public interface BlockSourceMapper {
        @Nullable HornSource map(Level level, BlockPos pos);
    }

    private static final List<BlockSourceMapper> BLOCK_SOURCE_MAPPERS = new CopyOnWriteArrayList<>();

    public static void registerBlockSourceMapper(BlockSourceMapper mapper) {
        BLOCK_SOURCE_MAPPERS.add(mapper);
    }

    /** Whether blocks can be part of a moving vehicle, which takes a mod that keeps them in the world, such as Sable. */
    public static boolean hasBlockVehicles() {
        return !BLOCK_SOURCE_MAPPERS.isEmpty();
    }

    /** Source of the horn block at {@code pos}: a compat kind if a mapper claims it, else {@link HornSource#block}. */
    public static HornSource blockSource(@Nullable Level level, BlockPos pos) {
        if (level != null) {
            for (BlockSourceMapper mapper : BLOCK_SOURCE_MAPPERS) {
                HornSource mapped = mapper.map(level, pos);
                if (mapped != null) return mapped;
            }
        }
        return HornSource.block(pos);
    }

    public static @Nullable Vec3 resolve(Level level, HornSource source) {
        PositionResolver resolver = RESOLVERS.get(source.kind());
        return resolver == null ? null : resolver.resolve(level, source);
    }

    static {
        register(HornSource.BLOCK, new BlockResolver());
        register(HornSource.ENTITY, new EntityResolver());
        register(HornSource.FIXED, (level, source) -> null);
    }

    /** Vanilla block: the block centre (works without the chunk being loaded). */
    private static final class BlockResolver implements PositionResolver {
        @Override
        public Vec3 resolve(Level level, HornSource source) {
            return Vec3.atCenterOf(source.pos());
        }

        @Override
        public Vec3 previousPosition(Level level, HornSource source) {
            return resolve(level, source);
        }

        @Override
        public boolean isValid(Level level, HornSource source) {
            if (!level.isLoaded(source.pos())) return true;
            BlockEntity be = level.getBlockEntity(source.pos());
            return be instanceof HornStateHolder;
        }

        @Override
        public @Nullable Vec3 forward(Level level, HornSource source) {
            if (!level.isLoaded(source.pos())) return null;
            BlockState state = level.getBlockState(source.pos());
            Direction facing = state.hasProperty(BlockStateProperties.FACING) ? state.getValue(BlockStateProperties.FACING)
                    : state.hasProperty(BlockStateProperties.HORIZONTAL_FACING) ? state.getValue(BlockStateProperties.HORIZONTAL_FACING) : null;
            return facing == null ? null : Vec3.atLowerCornerOf(facing.getNormal());
        }

        @Override
        public boolean isSubmerged(Level level, HornSource source) {
            if (!level.isLoaded(source.pos())) return false;
            BlockState state = level.getBlockState(source.pos());
            return state.hasProperty(BlockStateProperties.WATERLOGGED) && state.getValue(BlockStateProperties.WATERLOGGED);
        }

        @Override
        public @Nullable HornClientState clientState(Level level, HornSource source) {
            if (!level.isLoaded(source.pos())) return null;
            return level.getBlockEntity(source.pos()) instanceof HornStateHolder holder ? holder.hornClientState() : null;
        }
    }

    /** Entity (handheld): a bit below the eyes, following the entity. */
    private static final class EntityResolver implements PositionResolver {
        @Override
        public @Nullable Vec3 resolve(Level level, HornSource source) {
            Entity entity = level.getEntity(source.entityId());
            return entity == null ? null : entity.position().add(0, entity.getBbHeight() * 0.6, 0);
        }

        @Override
        public @Nullable Vec3 previousPosition(Level level, HornSource source) {
            Entity entity = level.getEntity(source.entityId());
            return entity == null ? null : new Vec3(entity.xo, entity.yo + entity.getBbHeight() * 0.6, entity.zo);
        }

        /** The holder itself, or someone riding along with the holder. */
        @Override
        public boolean sharesVehicle(Level level, HornSource source, Entity listener) {
            if (listener.getId() == source.entityId()) return true;
            Entity holder = listener.getVehicle() == null ? null : level.getEntity(source.entityId());
            return holder != null && holder.getVehicle() != null && holder.getRootVehicle() == listener.getRootVehicle();
        }

        @Override
        public boolean isValid(Level level, HornSource source) {
            Entity entity = level.getEntity(source.entityId());
            return entity != null && entity.isAlive();
        }

        @Override
        public @Nullable Vec3 forward(Level level, HornSource source) {
            Entity entity = level.getEntity(source.entityId());
            return entity == null ? null : entity.getLookAngle();
        }
    }
}
