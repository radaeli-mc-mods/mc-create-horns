package com.radaeli.create_horns.platform;

import java.util.function.Supplier;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;

/**
 * Registers under the id of the mod. Some loaders create the object at once and others later, so a factory may only use
 * what was registered before it, and the result only after registration is over.
 */
public interface HornRegistrar {
    <R, T extends R> Supplier<T> register(ResourceKey<Registry<R>> registry, String name, Supplier<T> factory);
}
