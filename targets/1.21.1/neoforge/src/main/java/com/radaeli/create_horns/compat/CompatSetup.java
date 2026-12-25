package com.radaeli.create_horns.compat;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import com.radaeli.create_horns.CreateHorns;
import com.radaeli.create_horns.compat.create.CreateCompat;
import com.radaeli.create_horns.compat.create.TrainHornEvents;
import com.radaeli.create_horns.compat.network.TrainWhistlePayload;
import com.radaeli.create_horns.compat.network.VehicleHornPayload;
import com.radaeli.create_horns.compat.sable.SableCompat;
import com.radaeli.create_horns.compat.loconautics.LoconauticsCompat;
import com.radaeli.create_horns.network.HornNetwork;

/**
 * Vehicle compatibility bootstrap (PRD phase 3): Create contraptions/trains always (hard dependency), Sable
 * sublevels only when Sable is installed. Mod event bus.
 */
@EventBusSubscriber(modid = CreateHorns.MOD_ID)
public final class CompatSetup {
    private CompatSetup() {}

    @SubscribeEvent
    public static void onCommonSetup(FMLCommonSetupEvent event) {
        CreateCompat.registerResolvers();
        if (ModList.get().isLoaded("sable")) SableCompat.init();
        if (ModList.get().isLoaded("loconautics")) LoconauticsCompat.init();
        event.enqueueWork(CreateCompat::registerBehaviours);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.register(VehicleHornSessions.class);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.register(TrainHornEvents.class);
    }

    @SubscribeEvent
    public static void onRegisterPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(HornNetwork.VERSION);
        registrar.playToServer(VehicleHornPayload.TYPE, VehicleHornPayload.STREAM_CODEC,
                (payload, context) -> VehicleHornKeyHandler.handle((net.minecraft.server.level.ServerPlayer) context.player(), payload));
        registrar.playToServer(TrainWhistlePayload.TYPE, TrainWhistlePayload.STREAM_CODEC,
                (payload, context) -> TrainHornEvents.onWhistle((net.minecraft.server.level.ServerPlayer) context.player(),
                        payload.trainId(), payload.honk()));
    }
}
