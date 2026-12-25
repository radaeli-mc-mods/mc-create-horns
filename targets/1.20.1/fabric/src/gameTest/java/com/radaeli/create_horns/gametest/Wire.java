package com.radaeli.create_horns.gametest;

import org.jetbrains.annotations.Nullable;

import com.simibubi.create.AllPackets;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueSettingsPacket;

import me.pepperbell.simplenetworking.C2SPacket;

import net.minecraft.network.protocol.game.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.game.ServerboundCustomPayloadPacket;

import com.radaeli.create_horns.network.HornNetwork;
import com.radaeli.create_horns.network.HornPacket;
import com.radaeli.create_horns.network.HornPackets;

/** The bytes Fabric puts on the network: one channel for each packet. */
final class Wire {
    private Wire() {}

    static ServerboundCustomPayloadPacket toServer(HornPacket packet) {
        return new ServerboundCustomPayloadPacket(packet.id(), HornNetwork.buffer(packet));
    }

    static ServerboundCustomPayloadPacket toServer(ValueSettingsPacket packet) {
        var channel = AllPackets.getChannel();
        return new ServerboundCustomPayloadPacket(channel.getChannelName(), channel.createBuf((C2SPacket) packet));
    }

    static @Nullable HornPacket read(ClientboundCustomPayloadPacket packet) {
        for (HornPackets.Clientbound<?> known : HornPackets.CLIENTBOUND) {
            if (known.id().equals(packet.getIdentifier())) return known.reader().apply(packet.getData());
        }
        return null;
    }
}
