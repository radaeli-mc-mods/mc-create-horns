package com.radaeli.create_horns.testutil;

import java.util.List;

import com.radaeli.create_horns.api.PositionResolvers;
import com.radaeli.create_horns.api.PositionResolvers.BlockSourceMapper;

/** Whether a mod that makes vehicles of blocks is there, whichever ones this run has. Close it to go back. */
public final class BlockVehicles implements AutoCloseable {
    private final List<BlockSourceMapper> before = List.copyOf(mappers());

    public BlockVehicles(boolean present) {
        if (!present) mappers().clear();
        else if (before.isEmpty()) PositionResolvers.registerBlockSourceMapper((level, pos) -> null);
    }

    @Override
    public void close() {
        mappers().clear();
        mappers().addAll(before);
    }

    @SuppressWarnings("unchecked")
    private static List<BlockSourceMapper> mappers() {
        try {
            var field = PositionResolvers.class.getDeclaredField("BLOCK_SOURCE_MAPPERS");
            field.setAccessible(true);
            return (List<BlockSourceMapper>) field.get(null);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }
}
