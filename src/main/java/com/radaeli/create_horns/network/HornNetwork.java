package com.radaeli.create_horns.network;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import com.radaeli.create_horns.client.ClientHornManager;
import com.radaeli.create_horns.client.render.BikeBellPose;
import com.radaeli.create_horns.client.render.BulbHornPose;
import com.radaeli.create_horns.server.BulbHornCycle;

/** Registers the horn payloads (mod event bus). Client handlers run on the main thread. */
public final class HornNetwork {
    public static final String VERSION = "3";

    private HornNetwork() {}

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(VERSION);
        registrar.playToClient(BikeBellGesturePayload.TYPE, BikeBellGesturePayload.STREAM_CODEC,
                (payload, context) -> BikeBellPose.receive(payload));
        registrar.playToServer(BulbReleasePayload.TYPE, BulbReleasePayload.STREAM_CODEC,
                (payload, context) -> BulbHornCycle.release(context.player()));
        registrar.playToClient(BulbHonkPayload.TYPE, BulbHonkPayload.STREAM_CODEC,
                (payload, context) -> BulbHornPose.start(payload));
        registrar.playToClient(HornStartPayload.TYPE, HornStartPayload.STREAM_CODEC,
                (payload, context) -> ClientHornManager.onStart(payload));
        registrar.playToClient(HornPhasePayload.TYPE, HornPhasePayload.STREAM_CODEC,
                (payload, context) -> ClientHornManager.onPhase(payload));
        registrar.playToClient(HornStopPayload.TYPE, HornStopPayload.STREAM_CODEC,
                (payload, context) -> ClientHornManager.onStop(payload));
        registrar.playToClient(HornPositionsPayload.TYPE, HornPositionsPayload.STREAM_CODEC,
                (payload, context) -> ClientHornManager.onPositions(payload));
    }
}
