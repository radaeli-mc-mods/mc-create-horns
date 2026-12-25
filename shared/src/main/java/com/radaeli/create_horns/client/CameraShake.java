package com.radaeli.create_horns.client;

import net.minecraft.client.Minecraft;

import com.radaeli.create_horns.config.HornsClientConfig;

/** Gentle camera shake near tier-4 horns (PRD §4.8), scaled by envelope and distance. */
public final class CameraShake {
    /** Peak angle in degrees at intensity 1, point blank, full envelope. */
    private static final float MAX_DEGREES = 0.35f;

    /** Degrees to add to the camera. */
    public record Angles(float yaw, float pitch, float roll) {
        public static final Angles NONE = new Angles(0, 0, 0);
    }

    private CameraShake() {}

    public static Angles angles(double partialTick) {
        if (!HornsClientConfig.SPEC.isLoaded() || !HornsClientConfig.CAMERA_SHAKE.get()) return Angles.NONE;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.isPaused()) return Angles.NONE;
        float strength = ClientHornManager.shakeStrength(mc.level.getGameTime());
        if (strength <= 0.001f) return Angles.NONE;
        float amplitude = strength * MAX_DEGREES * HornsClientConfig.CAMERA_SHAKE_INTENSITY.get().floatValue();
        double t = (mc.level.getGameTime() + partialTick) * 0.9;
        return new Angles(amplitude * (float) (Math.sin(t * 2.3) * 0.6 + Math.sin(t * 5.1) * 0.4),
                amplitude * (float) (Math.sin(t * 2.9 + 1.3) * 0.6 + Math.sin(t * 6.7) * 0.4),
                amplitude * 0.5f * (float) Math.sin(t * 3.7 + 0.5));
    }
}
