package com.radaeli.create_horns.client.sound.doppler;

import org.jetbrains.annotations.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;

import com.radaeli.create_horns.client.McVersion;
import com.radaeli.create_horns.config.HornsClientConfig;

/**
 * The listener's side of the Doppler effect, shared by every voice and updated once per tick only while a horn
 * sounds. It follows the camera entity's tick position: the camera itself is interpolated per frame, which would
 * read as movement relative to a vehicle the listener is riding.
 */
public final class ListenerMotion {
    private final MotionSampler motion = new MotionSampler();
    private @Nullable Entity entity;
    private double ticksPerSecond = 20;
    private double strength;
    private boolean paused;

    /** Takes a first sample if there is none yet, for a horn that starts between ticks. */
    public void prepare(Minecraft mc, ClientLevel level) {
        if (entity == null) tick(mc, level);
    }

    public void tick(Minecraft mc, ClientLevel level) {
        paused = mc.isPaused();
        if (paused) return;
        strength = HornsClientConfig.dopplerStrength();
        Entity current = strength > 0 ? mc.getCameraEntity() : null;
        if (current == null) {
            reset();
            return;
        }
        ticksPerSecond = McVersion.tickRate(level);
        if (current != entity) {
            entity = current;
            motion.seed(current.xo, current.yo, current.zo);
        }
        motion.sample(current.getX(), current.getY(), current.getZ(), ticksPerSecond);
    }

    public void reset() {
        entity = null;
        motion.reset();
    }

    public MotionSampler motion() { return motion; }
    /** The entity listening, or {@code null} while the effect is off. */
    public @Nullable Entity entity() { return entity; }
    public double ticksPerSecond() { return ticksPerSecond; }
    public double strength() { return strength; }
    /** Time is stopped: every voice keeps its current factor. */
    public boolean paused() { return paused; }
}
