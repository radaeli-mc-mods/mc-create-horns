package com.radaeli.create_horns.client;

import net.neoforged.neoforge.client.event.ViewportEvent;

/** Package bridge exposing package-private client tick and camera-shake hooks to tests. */
public final class ClientTickBridge {
    private ClientTickBridge() {}

    public static void tickAll() {
        ClientHornManager.tick();
    }

    public static float shakeStrength(long now) {
        return ClientHornManager.shakeStrength(now);
    }

    public static void applyCameraShake(ViewportEvent.ComputeCameraAngles event) {
        CameraShake.apply(event);
    }
}
