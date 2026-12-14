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
    private static final Map<ResourceLocation, HornDefinition> DEFINITIONS = new LinkedHashMap<>();
    private static boolean frozen;

    private HornRegistry() {}

    public static synchronized HornDefinition register(HornDefinition definition) {
        if (frozen) throw new IllegalStateException("Horn registry is frozen; register " + definition.id() + " during mod construction");
        if (DEFINITIONS.putIfAbsent(definition.id(), definition) != null)
            throw new IllegalArgumentException("Duplicate horn " + definition.id());
        return definition;
    }

    public static @Nullable HornDefinition get(ResourceLocation id) {
        return DEFINITIONS.get(id);
    }

    public static Collection<HornDefinition> all() {
        return Collections.unmodifiableCollection(DEFINITIONS.values());
    }

    /** Called once the content registries have been built from the list. */
    public static synchronized void freeze() {
        frozen = true;
    }
}
