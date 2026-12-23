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
 * Sound events {@code create_horns:horn.<id>.<part>} for every definition (PRD §6.1). The clips and
 * {@code sounds.json} come from the audio pipeline.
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
     * Clip of a tunable horn at one note. Only the client knows these events, through the {@code sounds.json} that
     * {@code tools/audio/synth} generates.
     */
    public static SoundEvent synthesized(HornDefinition def, int note, String part) {
        return SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(CreateHorns.MOD_ID + "_synth",
                def.base().name() + "." + note + "." + part));
    }

    public static @Nullable SoundEvent get(HornDefinition def, String part) {
        DeferredHolder<SoundEvent, SoundEvent> holder = BY_ID.get(def.soundId(part));
        return holder == null ? null : holder.get();
    }
}
