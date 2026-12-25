package com.radaeli.create_horns.neoforge;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.network.PacketDistributor;

import com.radaeli.create_horns.network.HornNetwork;
import com.radaeli.create_horns.network.HornPacket;
import com.radaeli.create_horns.platform.HornPlatform;

final class NeoForgePlatform implements HornPlatform {
    @Override
    public boolean isModLoaded(String modId) {
        return ModList.get().isLoaded(modId);
    }

    @Override
    public void sendToPlayer(ServerPlayer player, HornPacket packet) {
        PacketDistributor.sendToPlayer(player, HornNetwork.payload(packet));
    }

    @Override
    public void sendToTrackingAndSelf(Entity entity, HornPacket packet) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(entity, HornNetwork.payload(packet));
    }

    @Override
    public CreativeModeTab.Builder creativeTab() {
        return CreativeModeTab.builder();
    }
}
