package com.radaeli.create_horns.gametest;

import org.jetbrains.annotations.Nullable;

import com.simibubi.create.AllPackets;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueSettingsPacket;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.game.ServerboundCustomPayloadPacket;
import net.minecraftforge.network.NetworkDirection;

import com.radaeli.create_horns.CreateHorns;
import com.radaeli.create_horns.network.HornNetwork;
import com.radaeli.create_horns.network.HornPacket;
import com.radaeli.create_horns.network.HornPackets;

/** The bytes Forge puts on the network: one channel, where the first byte tells the packets apart. */
final class Wire {
    private Wire() {}

    static ServerboundCustomPayloadPacket toServer(HornPacket packet) {
        return (ServerboundCustomPayloadPacket) HornNetwork.CHANNEL.toVanillaPacket(packet, NetworkDirection.PLAY_TO_SERVER);
    }

    static ServerboundCustomPayloadPacket toServer(ValueSettingsPacket packet) {
        return (ServerboundCustomPayloadPacket) AllPackets.getChannel().toVanillaPacket(packet, NetworkDirection.PLAY_TO_SERVER);
    }

    static @Nullable HornPacket read(ClientboundCustomPayloadPacket packet) {
        if (!packet.getIdentifier().equals(CreateHorns.id("main"))) return null;
        FriendlyByteBuf data = packet.getData();
        return HornPackets.CLIENTBOUND.get(data.readUnsignedByte()).reader().apply(data);
    }
}
