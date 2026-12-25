package com.radaeli.create_horns.neoforge;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

import com.radaeli.create_horns.CreateHorns;
import com.radaeli.create_horns.platform.HornRegistrar;

final class NeoForgeRegistrar implements HornRegistrar {
    private final Map<ResourceKey<?>, DeferredRegister<?>> registers = new HashMap<>();
    private final IEventBus modBus;

    NeoForgeRegistrar(IEventBus modBus) {
        this.modBus = modBus;
    }

    @Override
    @SuppressWarnings("unchecked")
    public <R, T extends R> Supplier<T> register(ResourceKey<Registry<R>> registry, String name, Supplier<T> factory) {
        DeferredRegister<R> register = (DeferredRegister<R>) registers.computeIfAbsent(registry, key -> {
            DeferredRegister<R> created = DeferredRegister.create(registry, CreateHorns.MOD_ID);
            created.register(modBus);
            return created;
        });
        return register.register(name, factory);
    }
}
