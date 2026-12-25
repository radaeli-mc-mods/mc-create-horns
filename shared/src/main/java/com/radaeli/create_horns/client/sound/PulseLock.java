package com.radaeli.create_horns.client.sound;

import org.lwjgl.openal.AL10;
import org.lwjgl.openal.AL11;

import com.mojang.blaze3d.audio.Channel;

import net.minecraft.client.resources.sounds.SoundInstance;


/**
 * Starts a clip at the same point of the horn's pulse as the clip it replaces. Two channels start whenever the sound
 * thread gets to them, so without this a horn that is almost a pure tone swells or drops out during the crossfade,
 * depending on the moment it is let go.
 */
public final class PulseLock {
    private static final int ATTEMPTS = 4;

    private PulseLock() {}

    /** Called on the sound thread, right after the clip's channel was told to play. */
    public static void onPlay(SoundInstance played, Channel source) {
        if (!(played instanceof HornSoundInstance sound)) return;
        int channel = source.source;
        sound.setChannel(channel);
        HornSoundInstance previous = sound.follows();
        if (previous != null && previous.channel() != 0) align(previous.channel(), channel, sound.pulse());
    }

    /**
     * Every clip starts at the beginning of a pulse, and the start and loop clips also end with a whole one, so the point
     * of the pulse is counted back from the end of the playing clip.
     *
     * @return whether the new channel was moved
     */
    static boolean align(int playing, int next, double pulse) {
        int buffer = AL10.alGetSourcei(playing, AL10.AL_BUFFER);
        if (pulse <= 0 || buffer == 0 || AL10.alGetSourcei(playing, AL10.AL_SOURCE_STATE) != AL10.AL_PLAYING) return false;
        int length = AL10.alGetBufferi(buffer, AL10.AL_SIZE) * 8
                / (AL10.alGetBufferi(buffer, AL10.AL_BITS) * AL10.alGetBufferi(buffer, AL10.AL_CHANNELS));
        double beats = length * pulse / AL10.alGetBufferi(buffer, AL10.AL_FREQUENCY);
        // A loop holds whole pulses, and the notes of a tunable horn are rounded to that.
        double period = length / (AL10.alGetSourcei(playing, AL10.AL_LOOPING) == AL10.AL_TRUE ? Math.rint(beats) : beats);
        int offset = AL10.alGetSourcei(playing, AL11.AL_SAMPLE_OFFSET);
        for (int i = 0; i < ATTEMPTS; i++) {
            AL10.alSourcei(next, AL11.AL_SAMPLE_OFFSET, offsetInPulse(offset, length, period));
            int now = AL10.alGetSourcei(playing, AL11.AL_SAMPLE_OFFSET);
            if (now == offset) break; // the mixer did not run in between
            offset = now;
        }
        return true;
    }

    static int offsetInPulse(int offset, int length, double period) {
        double behind = (length - offset) % period;
        return (int) Math.round(behind == 0 ? 0 : period - behind);
    }
}
