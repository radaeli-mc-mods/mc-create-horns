package com.radaeli.create_horns;

import java.util.Objects;

import net.minecraft.resources.ResourceLocation;

/** Shared constants. */
public final class CreateHorns {
    public static final String MOD_ID = "create_horns";

    private CreateHorns() {}

    public static ResourceLocation id(String path) {
        return id(MOD_ID, path);
    }

    /** The one way to build an id that every supported version of the game has. */
    public static ResourceLocation id(String namespace, String path) {
        return Objects.requireNonNull(ResourceLocation.tryBuild(namespace, path), () -> "Invalid id " + namespace + ":" + path);
    }
}
