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
    private int fadeInTicks;
    private int fadeInProgress;
    private int fadeOutTicks;
    private int fadeOutProgress;
    private float fadeOutStart = 1f;

    public HornSoundInstance(SoundEvent event, SoundSource category, GainSource owner, float pitch, boolean looping) {
        this(event, category, owner, pitch, looping, 0);
    }

    public HornSoundInstance(SoundEvent event, SoundSource category, GainSource owner, float pitch, boolean looping,
                             int fadeInTicks) {
        super(event, category, RandomSource.create());
        this.owner = owner;
        this.pitch = pitch;
        this.looping = looping;
        this.delay = 0;
        this.attenuation = Attenuation.NONE;
        this.relative = false;
        if (fadeInTicks > 0) {
            this.fadeInTicks = fadeInTicks;
            this.fade = 0f;
        }
        apply();
    }

    @Override
    public void tick() {
        if (fadeOutTicks > 0) {
            fadeOutProgress++;
            if (fadeOutProgress >= fadeOutTicks) {
                fade = 0f;
                stop();
                return;
            }
            float t = fadeOutProgress / (float) fadeOutTicks;
            fade = fadeOutStart * (float) Math.cos(0.5 * Math.PI * t);
        } else if (fadeInTicks > 0) {
            fadeInProgress++;
            if (fadeInProgress >= fadeInTicks) {
                fade = 1f;
                fadeInTicks = 0;
            } else {
                float t = fadeInProgress / (float) fadeInTicks;
                fade = (float) Math.sin(0.5 * Math.PI * t);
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

    /** Equal-power fade to silence over {@code ticks} and stops (pairs with {@code fadeInTicks} on the incoming clip). */
    public void fadeOut(int ticks) {
        if (ticks <= 0) {
            stop();
        } else if (fadeOutTicks == 0) {
            fadeInTicks = 0;
            fadeOutStart = fade;
            fadeOutTicks = ticks;
            fadeOutProgress = 0;
        }
    }

    public boolean isFading() {
        return fadeOutTicks > 0;
    }

    public void stopNow() {
        stop();
    }

    @Override
    public boolean canStartSilent() {
        return true; // far horns start silent and fade in as the listener approaches
    }
}
