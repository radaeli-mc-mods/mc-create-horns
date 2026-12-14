package com.radaeli.create_horns;

import net.minecraft.resources.ResourceLocation;

/** Shared constants. */
public final class CreateHorns {
    public static final String MOD_ID = "create_horns";

    private CreateHorns() {}

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
