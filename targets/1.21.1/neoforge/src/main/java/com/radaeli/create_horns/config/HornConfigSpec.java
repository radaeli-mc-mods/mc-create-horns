package com.radaeli.create_horns.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/** A finished configuration. {@code spec} is what the loader registers. */
public record HornConfigSpec(ModConfigSpec spec) {
    public boolean isLoaded() {
        return spec.isLoaded();
    }
}
