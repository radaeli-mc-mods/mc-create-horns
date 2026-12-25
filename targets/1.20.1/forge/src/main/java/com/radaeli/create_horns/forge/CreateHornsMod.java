package com.radaeli.create_horns.forge;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;

import com.radaeli.create_horns.CreateHorns;
import com.radaeli.create_horns.api.HornRegistry;
import com.radaeli.create_horns.client.render.HornRenderSetup;
import com.radaeli.create_horns.compat.create.CreateCompat;
import com.radaeli.create_horns.config.HornsClientConfig;
import com.radaeli.create_horns.config.HornsServerConfig;
import com.radaeli.create_horns.network.HornNetwork;
import com.radaeli.create_horns.platform.HornPlatform;
import com.radaeli.create_horns.registry.ModContent;
import com.radaeli.create_horns.server.HornServerHooks;

/** Forge mod entry point. */
@Mod(CreateHorns.MOD_ID)
public final class CreateHornsMod {
    private static final Logger LOGGER = LoggerFactory.getLogger(CreateHorns.MOD_ID);

    public CreateHornsMod() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        HornPlatform.install(new ForgePlatform());
        ModContent.register(new ForgeRegistrar(modBus));
        HornNetwork.register();

        modBus.addListener(CreateHornsMod::commonSetup);
        IEventBus bus = MinecraftForge.EVENT_BUS;
        bus.addListener((TickEvent.LevelTickEvent e) -> {
            if (e.phase == TickEvent.Phase.END && e.level instanceof ServerLevel level) HornServerHooks.tick(level);
        });
        bus.addListener((TickEvent.ServerTickEvent e) -> {
            if (e.phase == TickEvent.Phase.END) HornServerHooks.tick(e.getServer());
        });
        bus.addListener((ServerStoppedEvent e) -> HornServerHooks.stopped());

        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, HornsServerConfig.SPEC.spec());
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, HornsClientConfig.SPEC.spec());
        if (FMLEnvironment.dist == Dist.CLIENT) HornRenderSetup.init(modBus);
    }

    private static void commonSetup(FMLCommonSetupEvent event) {
        CreateCompat.registerResolvers();
        event.enqueueWork(CreateCompat::registerBehaviours);
        LOGGER.info("{} ready with {} horns", CreateHorns.MOD_ID, HornRegistry.all().size());
    }
}
