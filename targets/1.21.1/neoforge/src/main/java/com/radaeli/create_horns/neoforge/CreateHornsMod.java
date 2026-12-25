package com.radaeli.create_horns.neoforge;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;

import com.radaeli.create_horns.CreateHorns;
import com.radaeli.create_horns.api.HornRegistry;
import com.radaeli.create_horns.config.HornsClientConfig;
import com.radaeli.create_horns.config.HornsServerConfig;
import com.radaeli.create_horns.network.HornNetwork;
import com.radaeli.create_horns.registry.HornDefinitions;
import com.radaeli.create_horns.registry.ModBlockEntities;
import com.radaeli.create_horns.registry.ModBlocks;
import com.radaeli.create_horns.registry.ModCreativeTabs;
import com.radaeli.create_horns.registry.ModItems;
import com.radaeli.create_horns.registry.ModSounds;
import com.radaeli.create_horns.server.HornService;

/** NeoForge mod entry point. */
@Mod(CreateHorns.MOD_ID)
public final class CreateHornsMod {
    public static final String MOD_ID = CreateHorns.MOD_ID;
    private static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public CreateHornsMod(IEventBus modBus, ModContainer container) {
        HornDefinitions.bootstrap();

        ModSounds.register(modBus);
        ModBlocks.register(modBus);
        ModItems.register(modBus);
        ModBlockEntities.register(modBus);
        ModCreativeTabs.register(modBus);
        HornRegistry.freeze();

        modBus.addListener(HornNetwork::register);
        modBus.addListener(FMLCommonSetupEvent.class, e -> LOGGER.info("{} ready with {} horns", MOD_ID, HornRegistry.all().size()));
        NeoForge.EVENT_BUS.register(HornService.class);

        container.registerConfig(ModConfig.Type.SERVER, HornsServerConfig.SPEC);
        container.registerConfig(ModConfig.Type.CLIENT, HornsClientConfig.SPEC);
    }
}
