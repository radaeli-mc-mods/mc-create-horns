package com.radaeli.create_horns.client;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

import com.radaeli.create_horns.client.render.BikeBellPose;
import com.radaeli.create_horns.client.render.BulbHornPose;
import com.radaeli.create_horns.network.BikeBellGesturePayload;
import com.radaeli.create_horns.network.BulbHonkPayload;
import com.radaeli.create_horns.network.HornPacket;
import com.radaeli.create_horns.network.HornPhasePayload;
import com.radaeli.create_horns.network.HornPositionsPayload;
import com.radaeli.create_horns.network.HornStartPayload;
import com.radaeli.create_horns.network.HornStopPayload;

/** What the client does with each packet from the server. */
public final class HornClientPackets {
    private static final Map<Class<?>, Consumer<HornPacket>> HANDLERS = new HashMap<>();

    static {
        on(BikeBellGesturePayload.class, BikeBellPose::receive);
        on(BulbHonkPayload.class, BulbHornPose::start);
        on(HornStartPayload.class, ClientHornManager::onStart);
        on(HornPhasePayload.class, ClientHornManager::onPhase);
        on(HornStopPayload.class, ClientHornManager::onStop);
        on(HornPositionsPayload.class, ClientHornManager::onPositions);
    }

    private HornClientPackets() {}

    private static <P extends HornPacket> void on(Class<P> type, Consumer<P> handler) {
        HANDLERS.put(type, packet -> handler.accept(type.cast(packet)));
    }

    public static boolean handles(Class<? extends HornPacket> type) {
        return HANDLERS.containsKey(type);
    }

    /** Client thread only. */
    public static void handle(HornPacket packet) {
        HANDLERS.get(packet.getClass()).accept(packet);
    }
}
