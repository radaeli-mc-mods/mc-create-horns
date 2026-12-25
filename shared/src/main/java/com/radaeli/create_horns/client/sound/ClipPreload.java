package com.radaeli.create_horns.client.sound;

import net.minecraft.client.sounds.SoundManager;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;

/** Reads a clip into memory before it is played. The game keeps it there, so playing it later starts at once. */
public final class ClipPreload {
    private ClipPreload() {}

    public static void load(SoundManager sounds, SoundEvent event) {
        WeighedSoundEvents clips = sounds.getSoundEvent(event.getLocation());
        if (clips == null || sounds.soundEngine == null || !sounds.soundEngine.loaded) return;
        sounds.soundEngine.soundBuffers.getCompleteBuffer(clips.getSound(RandomSource.create()).getPath());
    }
}
