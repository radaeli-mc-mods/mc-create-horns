package com.radaeli.create_horns.fabric;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import fuzs.forgeconfigapiport.api.config.v2.ForgeConfigRegistry;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraftforge.fml.config.ModConfig;

import com.radaeli.create_horns.CreateHorns;
import com.radaeli.create_horns.api.HornRegistry;
import com.radaeli.create_horns.compat.create.CreateCompat;
import com.radaeli.create_horns.config.HornsServerConfig;
import com.radaeli.create_horns.network.HornNetwork;
import com.radaeli.create_horns.platform.HornPlatform;
import com.radaeli.create_horns.registry.ModContent;
import com.radaeli.create_horns.server.HornServerHooks;

/** Fabric mod entry point. The client has its own, {@code HornRenderSetup}. */
public final class CreateHornsFabric implements ModInitializer {
    private static final Logger LOGGER = LoggerFactory.getLogger(CreateHorns.MOD_ID);

    @Override
    public void onInitialize() {
        HornPlatform.install(new FabricPlatform());
        ModContent.register(new FabricRegistrar());
        HornNetwork.registerServer();
        CreateCompat.registerResolvers();
        CreateCompat.registerBehaviours();

        ServerTickEvents.END_WORLD_TICK.register(HornServerHooks::tick);
        ServerTickEvents.END_SERVER_TICK.register(HornServerHooks::tick);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> HornServerHooks.stopped());

        ForgeConfigRegistry.INSTANCE.register(CreateHorns.MOD_ID, ModConfig.Type.SERVER, HornsServerConfig.SPEC.spec());
        LOGGER.info("{} ready with {} horns", CreateHorns.MOD_ID, HornRegistry.all().size());
    }
}
