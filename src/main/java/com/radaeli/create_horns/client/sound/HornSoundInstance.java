package com.radaeli.create_horns.client.sound;

import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/**
 * One playing clip of a horn. Vanilla attenuation is off ({@link SoundInstance.Attenuation#NONE}); gain and
 * position are pulled from the owning {@link GainSource} every tick, so the sound follows moving sources and
 * uses the mod's own rolloff.
 */
public class HornSoundInstance extends AbstractTickableSoundInstance {
    /** Supplies the per-tick gain (already rolled off and capped) and the world position. */
    public interface GainSource {
        float gain();

        Vec3 position();
    }

    private final GainSource owner;
    private float fade = 1f;
    private float fadeStep;

    public HornSoundInstance(SoundEvent event, SoundSource category, GainSource owner, float pitch, boolean looping) {
        super(event, category, RandomSource.create());
        this.owner = owner;
        this.pitch = pitch;
        this.looping = looping;
        this.delay = 0;
        this.attenuation = Attenuation.NONE;
        this.relative = false;
        apply();
    }

    @Override
    public void tick() {
        if (fadeStep > 0) {
            fade -= fadeStep;
            if (fade <= 0f) {
                fade = 0f;
                stop();
                return;
            }
        }
        apply();
    }

    private void apply() {
        Vec3 pos = owner.position();
        this.x = pos.x;
        this.y = pos.y;
        this.z = pos.z;
        this.volume = Math.max(0f, owner.gain() * fade);
    }

    /** Fades to silence over {@code ticks} and stops (2–3 ticks gives a click-free cross-fade). */
    public void fadeOut(int ticks) {
        if (ticks <= 0) {
            stop();
        } else if (fadeStep == 0) {
            fadeStep = 1f / ticks;
        }
    }

    public boolean isFading() {
        return fadeStep > 0;
    }

    public void stopNow() {
        stop();
    }

    @Override
    public boolean canStartSilent() {
        return true; // far horns start silent and fade in as the listener approaches
    }
}
