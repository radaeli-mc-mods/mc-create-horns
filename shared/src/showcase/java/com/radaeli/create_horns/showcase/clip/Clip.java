package com.radaeli.create_horns.showcase.clip;

import java.util.function.BiConsumer;
import java.util.function.Consumer;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/**
 * One recorded shot that plays from beginning to end by itself.
 *
 * @param scene     number of the scene in the video script it belongs to
 * @param set       builds what is in the shot around the origin of its {@link ClipStage}, on the server
 * @param direction writes everything that happens in it, before it starts
 */
public record Clip(String id, String title, int scene, BiConsumer<ServerLevel, BlockPos> set, Consumer<Take> direction) {
    /** The direction, for a stage at the given place. */
    public Take take(BlockPos origin) {
        Take take = new Take(origin);
        direction.accept(take);
        return take;
    }
}
