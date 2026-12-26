package com.radaeli.create_horns.neoforge;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import com.radaeli.create_horns.CreateHorns;
import com.radaeli.create_horns.api.HornRegistry;
import com.radaeli.create_horns.compat.create.CreateCompat;
import com.radaeli.create_horns.compat.loconautics.LoconauticsCompat;
import com.radaeli.create_horns.compat.sable.SableCompat;
import com.radaeli.create_horns.config.HornsClientConfig;
import com.radaeli.create_horns.config.HornsServerConfig;
import com.radaeli.create_horns.network.HornNetwork;
import com.radaeli.create_horns.platform.HornPlatform;
import com.radaeli.create_horns.registry.HornPrototypes;
import com.radaeli.create_horns.registry.ModContent;
import com.radaeli.create_horns.server.HornServerHooks;

/** NeoForge mod entry point. The client has its own, {@code HornRenderSetup}. */
@Mod(CreateHorns.MOD_ID)
public final class CreateHornsMod {
    public static final String MOD_ID = CreateHorns.MOD_ID;
    private static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public CreateHornsMod(IEventBus modBus, ModContainer container) {
        HornPlatform.install(new NeoForgePlatform());
        HornPrototypes.register();
        ModContent.register(new NeoForgeRegistrar(modBus));

        modBus.addListener(HornNetwork::register);
        modBus.addListener(CreateHornsMod::commonSetup);
        NeoForge.EVENT_BUS.addListener(LevelTickEvent.Post.class, e -> {
            if (e.getLevel() instanceof ServerLevel level) HornServerHooks.tick(level);
        });
        NeoForge.EVENT_BUS.addListener(ServerTickEvent.Post.class, e -> HornServerHooks.tick(e.getServer()));
        NeoForge.EVENT_BUS.addListener(ServerStoppedEvent.class, e -> HornServerHooks.stopped());

        container.registerConfig(ModConfig.Type.SERVER, HornsServerConfig.SPEC.spec());
        container.registerConfig(ModConfig.Type.CLIENT, HornsClientConfig.SPEC.spec());
    }

    /** Create is always there; Sable and Loconautics have classes that only load with them. */
    private static void commonSetup(FMLCommonSetupEvent event) {
        CreateCompat.registerResolvers();
        if (HornPlatform.get().isModLoaded("sable")) SableCompat.init();
        if (HornPlatform.get().isModLoaded("loconautics")) LoconauticsCompat.init();
        event.enqueueWork(CreateCompat::registerBehaviours);
        LOGGER.info("{} ready with {} horns", MOD_ID, HornRegistry.all().size());
    }
}
