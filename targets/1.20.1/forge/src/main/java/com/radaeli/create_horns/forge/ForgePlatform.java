package com.radaeli.create_horns.forge;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.network.PacketDistributor;

import com.radaeli.create_horns.network.HornNetwork;
import com.radaeli.create_horns.network.HornPacket;
import com.radaeli.create_horns.platform.HornPlatform;

final class ForgePlatform implements HornPlatform {
    @Override
    public boolean isModLoaded(String modId) {
        return ModList.get().isLoaded(modId);
    }

    @Override
    public void sendToPlayer(ServerPlayer player, HornPacket packet) {
        HornNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
    }

    @Override
    public void sendToTrackingAndSelf(Entity entity, HornPacket packet) {
        HornNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> entity), packet);
    }

    @Override
    public CreativeModeTab.Builder creativeTab() {
        return CreativeModeTab.builder();
    }
}
