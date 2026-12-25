package com.radaeli.create_horns.client;

/** Package bridge exposing package-private client tick and camera-shake hooks to tests. */
public final class ClientTickBridge {
    private ClientTickBridge() {}

    public static void tickAll() {
        ClientHornManager.tick();
    }

    public static float shakeStrength(long now) {
        return ClientHornManager.shakeStrength(now);
    }

    public static CameraShake.Angles cameraShake() {
        return CameraShake.angles(0);
    }
}
