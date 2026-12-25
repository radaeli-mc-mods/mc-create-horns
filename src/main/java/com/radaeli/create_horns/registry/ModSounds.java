package com.radaeli.create_horns.registry;

import java.util.HashMap;
import java.util.Map;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import com.radaeli.create_horns.CreateHorns;
import com.radaeli.create_horns.api.HornDefinition;
import com.radaeli.create_horns.api.HornRegistry;

/**
 * Sound events {@code create_horns:horn.<id>.<part>} for every definition (PRD §6.1); for a tunable horn they are its
 * middle note. The clips and {@code sounds.json} come from {@code tools/audio/synth}.
 */
public final class ModSounds {
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, CreateHorns.MOD_ID);
    private static final Map<ResourceLocation, DeferredHolder<SoundEvent, SoundEvent>> BY_ID = new HashMap<>();

    private ModSounds() {}

    public static void register(IEventBus modBus) {
        for (HornDefinition def : HornRegistry.all()) {
            for (String part : def.soundParts()) {
                ResourceLocation id = def.soundId(part);
                BY_ID.put(id, SOUNDS.register(id.getPath(), () -> SoundEvent.createVariableRangeEvent(id)));
            }
        }
        SOUNDS.register(modBus);
    }

    /**
     * Clip of a tunable horn at one note. These events are not registered, since only the client that plays them needs them.
     */
    public static SoundEvent get(HornDefinition def, int note, String part) {
        return SoundEvent.createVariableRangeEvent(def.soundId(note, part));
    }

    public static @Nullable SoundEvent get(HornDefinition def, String part) {
        DeferredHolder<SoundEvent, SoundEvent> holder = BY_ID.get(def.soundId(part));
        return holder == null ? null : holder.get();
    }
}
