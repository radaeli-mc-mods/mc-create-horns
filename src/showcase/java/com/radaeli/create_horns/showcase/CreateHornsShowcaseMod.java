package com.radaeli.create_horns.showcase;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;

/** Dev-only showcase recording automation entry point (never packaged in the published mod JAR). */
@Mod(CreateHornsShowcaseMod.MOD_ID)
public final class CreateHornsShowcaseMod {
    public static final String MOD_ID = "create_horns_showcase";

    public CreateHornsShowcaseMod(IEventBus modBus) {
        modBus.addListener(ShowcaseNetwork::register);
        NeoForge.EVENT_BUS.register(ShowcaseServerController.class);
        NeoForge.EVENT_BUS.register(BenchController.class);
        if (FMLEnvironment.dist == Dist.CLIENT) {
            modBus.addListener(ShowcaseClientDirector::registerKeys);
        }
    }
}
