package com.radaeli.create_horns.registry;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;

import com.radaeli.create_horns.api.HornDefinition;
import com.radaeli.create_horns.api.HornRegistry;
import com.radaeli.create_horns.platform.HornRegistrar;

/**
 * Sound events {@code create_horns:horn.<id>.<part>} for every definition (PRD §6.1); for a tunable horn they are its
 * middle note. The clips and {@code sounds.json} come from {@code tools/audio/synth}.
 */
public final class ModSounds {
    private static final Map<ResourceLocation, Supplier<SoundEvent>> BY_ID = new HashMap<>();

    private ModSounds() {}

    public static void register(HornRegistrar registrar) {
        for (HornDefinition def : HornRegistry.all()) {
            for (String part : def.soundParts()) {
                ResourceLocation id = def.soundId(part);
                if (BY_ID.containsKey(id)) continue; // clips of another horn
                BY_ID.put(id, registrar.register(Registries.SOUND_EVENT, id.getPath(), () -> SoundEvent.createVariableRangeEvent(id)));
            }
        }
    }

    /**
     * Clip of a tunable horn at one note. These events are not registered, since only the client that plays them needs them.
     */
    public static SoundEvent get(HornDefinition def, int note, String part) {
        return SoundEvent.createVariableRangeEvent(def.soundId(note, part));
    }

    public static @Nullable SoundEvent get(HornDefinition def, String part) {
        Supplier<SoundEvent> holder = BY_ID.get(def.soundId(part));
        return holder == null ? null : holder.get();
    }
}
