package com.radaeli.create_horns.platform;

import java.util.Objects;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.CreativeModeTab;

import com.radaeli.create_horns.network.HornPacket;

/** What the mod needs from its loader on both sides. The entry point installs it before registering anything. */
public interface HornPlatform {
    boolean isModLoaded(String modId);

    void sendToPlayer(ServerPlayer player, HornPacket packet);

    /** To whoever sees the entity and, when it is a player, to them too. */
    void sendToTrackingAndSelf(Entity entity, HornPacket packet);

    CreativeModeTab.Builder creativeTab();

    static HornPlatform get() {
        return Objects.requireNonNull(Installed.platform, "No HornPlatform installed");
    }

    /** @return the one it replaces */
    static HornPlatform install(HornPlatform platform) {
        HornPlatform previous = Installed.platform;
        Installed.platform = platform;
        return previous;
    }

    final class Installed {
        private static HornPlatform platform;

        private Installed() {}
    }
}
