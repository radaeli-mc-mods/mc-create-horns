package com.radaeli.create_horns;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.radaeli.create_horns.client.HornClientPackets;
import com.radaeli.create_horns.network.HornPackets;
import com.radaeli.create_horns.testutil.PacketSamples;

import static org.junit.jupiter.api.Assertions.*;

/** Covers matrix ID NET-11. */
class PacketFormatTest {
    @Test
    @DisplayName("NET-11: Every packet keeps the bytes of version 3 of the protocol and reads them back")
    void bytesDoNotChange() {
        assertEquals("3", HornPackets.VERSION, "record the samples again for a new version");
        assertEquals(List.of(), PacketSamples.problems());
    }

    @Test
    @DisplayName("NET-11: Every registered packet has a sample, and every clientbound one a handler")
    void everyPacketIsCovered() {
        Set<Class<?>> registered = new HashSet<>();
        HornPackets.CLIENTBOUND.forEach(packet -> {
            assertTrue(registered.add(packet.type()));
            assertTrue(HornClientPackets.handles(packet.type()), packet.id() + " has no handler");
        });
        HornPackets.SERVERBOUND.forEach(packet -> assertTrue(registered.add(packet.type())));
        Set<Class<?>> sampled = new HashSet<>();
        PacketSamples.all().keySet().forEach(packet -> sampled.add(packet.getClass()));
        assertEquals(registered, sampled);
    }
}
