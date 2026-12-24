package com.radaeli.create_horns.client;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.event.sound.PlaySoundSourceEvent;

import com.radaeli.create_horns.CreateHorns;
import com.radaeli.create_horns.client.sound.PulseLock;

/** Client game-bus hooks. */
@EventBusSubscriber(modid = CreateHorns.MOD_ID, value = Dist.CLIENT)
public final class CreateHornsClient {
    private CreateHornsClient() {}

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        ClientHornManager.tick();
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientHornManager.clear();
    }

    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        CameraShake.apply(event);
    }

    /** Runs on the sound thread. */
    @SubscribeEvent
    public static void onPlaySound(PlaySoundSourceEvent event) {
        PulseLock.onPlay(event);
    }
}
