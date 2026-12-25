package com.radaeli.create_horns.testutil;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

import org.jetbrains.annotations.Nullable;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.CreativeModeTab;

import com.simibubi.create.foundation.blockEntity.behaviour.ValueSettingsPacket;

import com.radaeli.create_horns.client.platform.HornClientPlatform;
import com.radaeli.create_horns.network.HornPacket;
import com.radaeli.create_horns.platform.HornPlatform;

/** Takes the place of the loader while open, and keeps what would go over the network. */
public final class PacketCapture implements AutoCloseable, HornPlatform, HornClientPlatform {
    private enum Route { PLAYER, TRACKING_AND_SELF, SERVER }

    /** @param packet a {@link HornPacket}, or Create's {@link ValueSettingsPacket} */
    private record Sent(Route route, @Nullable Entity target, Object packet) {}

    private final List<Sent> sent = new ArrayList<>();
    private final HornPlatform platform = HornPlatform.install(this);
    private final HornClientPlatform clientPlatform = HornClientPlatform.install(this);

    @Override
    public boolean isModLoaded(String modId) {
        return platform.isModLoaded(modId);
    }

    @Override
    public CreativeModeTab.Builder creativeTab() {
        return platform.creativeTab();
    }

    @Override
    public void sendToPlayer(ServerPlayer player, HornPacket packet) {
        sent.add(new Sent(Route.PLAYER, player, packet));
    }

    @Override
    public void sendToTrackingAndSelf(Entity entity, HornPacket packet) {
        sent.add(new Sent(Route.TRACKING_AND_SELF, entity, packet));
    }

    @Override
    public void sendToServer(HornPacket packet) {
        sent.add(new Sent(Route.SERVER, null, packet));
    }

    @Override
    public void sendValueSettings(ValueSettingsPacket packet) {
        sent.add(new Sent(Route.SERVER, null, packet));
    }

    private <T> List<T> list(Predicate<Sent> which, Class<T> type) {
        return sent.stream().filter(which).map(Sent::packet).filter(type::isInstance).map(type::cast).toList();
    }

    public List<Object> all() {
        return list(s -> true, Object.class);
    }

    public List<Object> sentTo(ServerPlayer player) {
        return list(s -> s.target == player, Object.class);
    }

    public List<Object> serverbound() {
        return list(s -> s.route == Route.SERVER, Object.class);
    }

    /** Sent to whoever sees the entity and to itself. */
    public <T> List<T> trackingAndSelf(Entity entity, Class<T> type) {
        return list(s -> s.route == Route.TRACKING_AND_SELF && s.target == entity, type);
    }

    public <T> List<T> ofType(Class<T> type) {
        return list(s -> true, type);
    }

    public <T> List<T> ofTypeFor(ServerPlayer player, Class<T> type) {
        return list(s -> s.target == player, type);
    }

    public void clear() {
        sent.clear();
    }

    @Override
    public void close() {
        HornPlatform.install(platform);
        HornClientPlatform.install(clientPlatform);
    }
}
