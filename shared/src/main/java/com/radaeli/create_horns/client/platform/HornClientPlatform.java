package com.radaeli.create_horns.client.platform;

import java.util.Objects;

import com.simibubi.create.foundation.blockEntity.behaviour.ValueSettingsPacket;

import com.radaeli.create_horns.network.HornPacket;

/** What the mod needs from its loader on the client. A dedicated server never loads it. */
public interface HornClientPlatform {
    void sendToServer(HornPacket packet);

    /** Create's own packet, through Create's own channel. */
    void sendValueSettings(ValueSettingsPacket packet);

    static HornClientPlatform get() {
        return Objects.requireNonNull(Installed.platform, "No HornClientPlatform installed");
    }

    /** @return the one it replaces */
    static HornClientPlatform install(HornClientPlatform platform) {
        HornClientPlatform previous = Installed.platform;
        Installed.platform = platform;
        return previous;
    }

    final class Installed {
        private static HornClientPlatform platform;

        private Installed() {}
    }
}
