package com.radaeli.create_horns.client.render;

import org.jetbrains.annotations.Nullable;

import net.minecraft.world.entity.Entity;

/** Entity whose model is being drawn, so that third-person held items know who holds them. */
public final class RenderedEntity {
    private static final ThreadLocal<Entity> CURRENT = new ThreadLocal<>();

    private RenderedEntity() {}

    public static void begin(Entity entity) {
        CURRENT.set(entity);
    }

    public static void end() {
        CURRENT.remove();
    }

    static @Nullable Entity get() {
        return CURRENT.get();
    }
}
