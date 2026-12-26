package com.radaeli.create_horns.api;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.jetbrains.annotations.Nullable;

import net.minecraft.resources.ResourceLocation;

/**
 * All known horn definitions, in registration order. Definitions must be registered during mod construction
 * (before NeoForge's registry events), since blocks, items and sound events are created from this list.
 */
public final class HornRegistry {
    private static final Store DEFAULT = new Store();

    private HornRegistry() {}

    static final class Store {
        private final Map<ResourceLocation, HornDefinition> definitions = new LinkedHashMap<>();
        private boolean frozen;

        synchronized HornDefinition register(HornDefinition definition) {
            if (frozen) throw new IllegalStateException("Horn registry is frozen; register " + definition.id() + " during mod construction");
            if (get(definition.id()) != null) throw new IllegalArgumentException("Duplicate horn " + definition.id());
            definitions.put(definition.id(), definition);
            return definition;
        }

        @Nullable HornDefinition get(ResourceLocation id) {
            return definitions.get(id);
        }

        Collection<HornDefinition> all() {
            return Collections.unmodifiableCollection(definitions.values());
        }

        synchronized void freeze() {
            frozen = true;
        }
    }

    public static HornDefinition register(HornDefinition definition) {
        return DEFAULT.register(definition);
    }

    public static @Nullable HornDefinition get(ResourceLocation id) {
        return DEFAULT.get(id);
    }

    public static Collection<HornDefinition> all() {
        return DEFAULT.all();
    }

    /** The horns the mod is released with: {@link #all()} without prototypes. */
    public static List<HornDefinition> catalog() {
        return all().stream().filter(horn -> !horn.prototype()).toList();
    }

    /** Called once the content registries have been built from the list. */
    public static void freeze() {
        DEFAULT.freeze();
    }
}
