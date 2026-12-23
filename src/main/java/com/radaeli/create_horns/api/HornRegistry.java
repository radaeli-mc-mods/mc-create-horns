package com.radaeli.create_horns.api;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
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
        private final Map<ResourceLocation, HornDefinition> commandOnly = new LinkedHashMap<>();
        private boolean frozen;

        synchronized HornDefinition register(HornDefinition definition) {
            return put(definitions, definition);
        }

        synchronized HornDefinition registerCommandOnly(HornDefinition definition) {
            return put(commandOnly, definition);
        }

        private HornDefinition put(Map<ResourceLocation, HornDefinition> map, HornDefinition definition) {
            if (frozen) throw new IllegalStateException("Horn registry is frozen; register " + definition.id() + " during mod construction");
            if (get(definition.id()) != null) throw new IllegalArgumentException("Duplicate horn " + definition.id());
            map.put(definition.id(), definition);
            return definition;
        }

        @Nullable HornDefinition get(ResourceLocation id) {
            HornDefinition definition = definitions.get(id);
            return definition != null ? definition : commandOnly.get(id);
        }

        Collection<HornDefinition> all() {
            return Collections.unmodifiableCollection(definitions.values());
        }

        Collection<HornDefinition> commandOnly() {
            return Collections.unmodifiableCollection(commandOnly.values());
        }

        synchronized void freeze() {
            frozen = true;
        }
    }

    public static HornDefinition register(HornDefinition definition) {
        return DEFAULT.register(definition);
    }

    /** Registers a horn that only {@code /give} hands out: it stays out of {@link #all()} and the creative tab. */
    public static HornDefinition registerCommandOnly(HornDefinition definition) {
        return DEFAULT.registerCommandOnly(definition);
    }

    public static @Nullable HornDefinition get(ResourceLocation id) {
        return DEFAULT.get(id);
    }

    public static Collection<HornDefinition> all() {
        return DEFAULT.all();
    }

    public static Collection<HornDefinition> commandOnly() {
        return DEFAULT.commandOnly();
    }

    /** Called once the content registries have been built from the list. */
    public static void freeze() {
        DEFAULT.freeze();
    }
}
