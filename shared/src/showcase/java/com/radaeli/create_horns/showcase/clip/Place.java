package com.radaeli.create_horns.showcase.clip;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/**
 * Where a {@link Clip} is filmed.
 *
 * @param from  one end of the space it takes
 * @param to    the other end
 * @param marks solid blocks in every chunk of it, which tell when all of them reached the client
 * @param time  of the day
 * @param build on the server, before the horns of the clip
 * @param leave on the server, when the clip ends or is stopped
 */
public record Place(BlockPos origin, BlockPos from, BlockPos to, List<BlockPos> marks, int time,
                    BiConsumer<ServerLevel, BlockPos> build, Consumer<ServerLevel> leave) {}
