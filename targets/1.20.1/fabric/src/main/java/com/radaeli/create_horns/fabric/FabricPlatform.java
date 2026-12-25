package com.radaeli.create_horns.fabric;

import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.CreativeModeTab;

import com.radaeli.create_horns.network.HornNetwork;
import com.radaeli.create_horns.network.HornPacket;
import com.radaeli.create_horns.platform.HornPlatform;

final class FabricPlatform implements HornPlatform {
    @Override
    public boolean isModLoaded(String modId) {
        return FabricLoader.getInstance().isModLoaded(modId);
    }

    @Override
    public void sendToPlayer(ServerPlayer player, HornPacket packet) {
        ServerPlayNetworking.send(player, packet.id(), HornNetwork.buffer(packet));
    }

    @Override
    public void sendToTrackingAndSelf(Entity entity, HornPacket packet) {
        for (ServerPlayer player : PlayerLookup.tracking(entity)) {
            if (player != entity) sendToPlayer(player, packet);
        }
        if (entity instanceof ServerPlayer player) sendToPlayer(player, packet);
    }

    @Override
    public CreativeModeTab.Builder creativeTab() {
        return FabricItemGroup.builder();
    }
}
