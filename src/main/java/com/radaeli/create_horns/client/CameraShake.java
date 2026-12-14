package com.radaeli.create_horns.client;

import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.ViewportEvent;

import com.radaeli.create_horns.config.HornsClientConfig;

/** Gentle camera shake near tier-4 horns (PRD §4.8), scaled by envelope and distance. */
final class CameraShake {
    /** Peak angle in degrees at intensity 1, point blank, full envelope. */
    private static final float MAX_DEGREES = 0.35f;

    private CameraShake() {}

    static void apply(ViewportEvent.ComputeCameraAngles event) {
        if (!HornsClientConfig.SPEC.isLoaded() || !HornsClientConfig.CAMERA_SHAKE.get()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.isPaused()) return;
        float strength = ClientHornManager.shakeStrength(mc.level.getGameTime());
        if (strength <= 0.001f) return;
        float amplitude = strength * MAX_DEGREES * HornsClientConfig.CAMERA_SHAKE_INTENSITY.get().floatValue();
        double t = (mc.level.getGameTime() + event.getPartialTick()) * 0.9;
        event.setYaw(event.getYaw() + amplitude * (float) (Math.sin(t * 2.3) * 0.6 + Math.sin(t * 5.1) * 0.4));
        event.setPitch(event.getPitch() + amplitude * (float) (Math.sin(t * 2.9 + 1.3) * 0.6 + Math.sin(t * 6.7) * 0.4));
        event.setRoll(event.getRoll() + amplitude * 0.5f * (float) Math.sin(t * 3.7 + 0.5));
    }
}
