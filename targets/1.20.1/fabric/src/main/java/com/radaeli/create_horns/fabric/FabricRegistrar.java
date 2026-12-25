package com.radaeli.create_horns.fabric;

import java.util.function.Supplier;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;

import com.radaeli.create_horns.CreateHorns;
import com.radaeli.create_horns.platform.HornRegistrar;

/** Registers at once. */
final class FabricRegistrar implements HornRegistrar {
    @Override
    @SuppressWarnings("unchecked")
    public <R, T extends R> Supplier<T> register(ResourceKey<Registry<R>> registry, String name, Supplier<T> factory) {
        T value = Registry.register((Registry<R>) BuiltInRegistries.REGISTRY.get(registry.location()), CreateHorns.id(name), factory.get());
        return () -> value;
    }
}
