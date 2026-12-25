package com.radaeli.create_horns.config;

import net.minecraftforge.common.ForgeConfigSpec;

/** A finished configuration. {@code spec} is what the loader registers; on Fabric it comes from Forge Config API Port. */
public record HornConfigSpec(ForgeConfigSpec spec) {
    public boolean isLoaded() {
        return spec.isLoaded();
    }
}
