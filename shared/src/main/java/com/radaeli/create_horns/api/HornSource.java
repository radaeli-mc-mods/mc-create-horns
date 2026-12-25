package com.radaeli.create_horns.api;

import java.util.Optional;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;

/**
 * Identity of something that sounds a horn. A source is the key of the active-horn registry on both sides and
 * is turned into a world position every tick by the {@link PositionResolver} registered for its {@code kind}.
 *
 * <p>Fields are interpreted by the resolver: a plain block uses {@code pos}; an entity uses {@code entityId};
 * a compat resolver (Sable sublevel, Create carriage) can combine {@code container} (sublevel/contraption UUID),
 * {@code entityId} and {@code pos} (local block position).
 */
public record HornSource(ResourceLocation kind, BlockPos pos, int entityId, Optional<UUID> container) {
    public static final ResourceLocation BLOCK = ResourceLocation.fromNamespaceAndPath("create_horns", "block");
    public static final ResourceLocation ENTITY = ResourceLocation.fromNamespaceAndPath("create_horns", "entity");
    public static final ResourceLocation FIXED = ResourceLocation.fromNamespaceAndPath("create_horns", "fixed");

    public static final StreamCodec<FriendlyByteBuf, HornSource> STREAM_CODEC = StreamCodec.composite(
            ResourceLocation.STREAM_CODEC, HornSource::kind,
            BlockPos.STREAM_CODEC, HornSource::pos,
            ByteBufCodecs.VAR_INT, HornSource::entityId,
            ByteBufCodecs.optional(UUIDUtil.STREAM_CODEC), HornSource::container,
            HornSource::new);

    /** A horn block placed in the level. */
    public static HornSource block(BlockPos pos) {
        return new HornSource(BLOCK, pos.immutable(), -1, Optional.empty());
    }

    /** A horn carried by an entity (handheld item); follows the entity. */
    public static HornSource entity(int entityId) {
        return new HornSource(ENTITY, BlockPos.ZERO, entityId, Optional.empty());
    }

    /** Entity resolution ignores pos, so use it as a channel key for independent offhand audio. */
    public static HornSource handheld(int entityId, InteractionHand hand) {
        return hand == InteractionHand.MAIN_HAND ? entity(entityId)
                : new HornSource(ENTITY, BlockPos.ZERO.above(), entityId, Optional.empty());
    }

    /**
     * A horn at a fixed point given by the anchor passed to {@link HornsApi#start}; {@code key} only needs to
     * be unique among fixed sources.
     */
    public static HornSource fixed(UUID key) {
        return new HornSource(FIXED, BlockPos.ZERO, -1, Optional.of(key));
    }

    public static HornSource of(ResourceLocation kind, BlockPos pos, int entityId, UUID container) {
        return new HornSource(kind, pos.immutable(), entityId, Optional.ofNullable(container));
    }
}
