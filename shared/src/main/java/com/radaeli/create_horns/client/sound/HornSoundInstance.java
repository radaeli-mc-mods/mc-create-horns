package com.radaeli.create_horns.client.sound;

import org.jetbrains.annotations.Nullable;

import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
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

        /** Multiplies the note pitch this tick (Doppler). */
        default float pitchFactor() {
            return 1f;
        }
    }

    /** Pitch range the sound engine accepts. */
    private static final float MIN_PITCH = 0.5f;
    private static final float MAX_PITCH = 2.0f;

    private final GainSource owner;
    private final float notePitch;
    private float fade = 1f;
    private int fadeInTicks;
    private int fadeInProgress;
    private boolean fadeInLinear;
    private int fadeOutTicks;
    private int fadeOutProgress;
    private float fadeOutStart = 1f;
    private boolean fadeOutLinear;
    private @Nullable HornSoundInstance follows;
    private double pulse;
    /** OpenAL name of the channel this clip plays on; 0 until it starts. Only the sound thread uses it. */
    private int channel;

    public HornSoundInstance(SoundEvent event, SoundSource category, GainSource owner, float pitch, boolean looping) {
        this(event, category, owner, pitch, looping, 0, false);
    }

    public HornSoundInstance(SoundEvent event, SoundSource category, GainSource owner, float pitch, boolean looping,
                             int fadeInTicks) {
        this(event, category, owner, pitch, looping, fadeInTicks, false);
    }

    public HornSoundInstance(SoundEvent event, SoundSource category, GainSource owner, float pitch, boolean looping,
                             int fadeInTicks, boolean linearFadeIn) {
        super(event, category, RandomSource.create());
        this.owner = owner;
        this.notePitch = pitch;
        this.looping = looping;
        this.delay = 0;
        this.attenuation = Attenuation.NONE;
        this.relative = false;
        if (fadeInTicks > 0) {
            this.fadeInTicks = fadeInTicks;
            this.fadeInLinear = linearFadeIn;
            this.fade = 0f;
        }
        apply();
    }

    @Override
    public void tick() {
        if (fadeOutTicks > 0) {
            fadeOutProgress++;
            if (fadeOutProgress > fadeOutTicks) {
                stop();
                return;
            }
            if (fadeOutProgress == fadeOutTicks) {
                fade = 0f;
            } else {
                float t = fadeOutProgress / (float) fadeOutTicks;
                fade = fadeOutStart * (fadeOutLinear ? (1f - t) : (float) Math.cos(0.5 * Math.PI * t));
            }
        } else if (fadeInTicks > 0) {
            fadeInProgress++;
            if (fadeInProgress >= fadeInTicks) {
                fade = 1f;
                fadeInTicks = 0;
            } else {
                float t = fadeInProgress / (float) fadeInTicks;
                fade = fadeInLinear ? t : (float) Math.sin(0.5 * Math.PI * t);
            }
        }
        apply();
    }

    /** Takes up the owner's position between ticks; {@code null} if it has not moved. */
    public @Nullable Vec3 reposition() {
        Vec3 pos = owner.position();
        if (pos.x == x && pos.y == y && pos.z == z) return null;
        this.x = pos.x;
        this.y = pos.y;
        this.z = pos.z;
        return pos;
    }

    private void apply() {
        Vec3 pos = owner.position();
        this.x = pos.x;
        this.y = pos.y;
        this.z = pos.z;
        this.volume = Math.max(0f, owner.gain() * fade);
        this.pitch = Mth.clamp(notePitch * owner.pitchFactor(), MIN_PITCH, MAX_PITCH);
    }

    /** Equal-power fade to silence over {@code ticks} and stops (pairs with {@code fadeInTicks} on the incoming clip). */
    public void fadeOut(int ticks) {
        fadeOut(ticks, false);
    }

    /** Fade to silence over {@code ticks} (linear equal-gain for phase-matched start->loop, equal-power otherwise). */
    public void fadeOut(int ticks, boolean linear) {
        if (ticks <= 0) {
            stop();
        } else if (fadeOutTicks == 0) {
            fadeInTicks = 0;
            fadeOutStart = fade;
            fadeOutTicks = ticks;
            fadeOutProgress = 0;
            fadeOutLinear = linear;
        }
    }

    /** Starts this clip in step with {@code previous}, a clip of a horn with {@code pulse} beats per second. */
    public void follow(HornSoundInstance previous, double pulse) {
        this.follows = previous;
        this.pulse = pulse;
    }

    @Nullable HornSoundInstance follows() {
        return follows;
    }

    double pulse() {
        return pulse;
    }

    int channel() {
        return channel;
    }

    void setChannel(int channel) {
        this.channel = channel;
        // the clip before the previous one is no longer needed
        if (follows != null) follows.follows = null;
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
