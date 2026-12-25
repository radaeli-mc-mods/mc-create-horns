package com.radaeli.create_horns.showcase;

import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import com.radaeli.create_horns.showcase.tuning.BellComparison;
import com.radaeli.create_horns.showcase.tuning.TuningBell;
import com.radaeli.create_horns.showcase.tuning.TuningConfig;

/** Dev-only entry point: showcase recording automation and prototypes (never packaged in the published mod JAR). */
@Mod(CreateHornsShowcaseMod.MOD_ID)
public final class CreateHornsShowcaseMod {
    public static final String MOD_ID = "create_horns_showcase";

    public CreateHornsShowcaseMod(IEventBus modBus, ModContainer container) {
        modBus.addListener(ShowcaseNetwork::register);
        TuningBell.register(modBus);
        TuningConfig.register(container);
        NeoForge.EVENT_BUS.register(ShowcaseServerController.class);
        NeoForge.EVENT_BUS.register(BenchController.class);
        NeoForge.EVENT_BUS.register(BellComparison.class);
        NeoForge.EVENT_BUS.addListener(CreateHornsShowcaseMod::registerWaterTankCommand);
        if (FMLEnvironment.dist == Dist.CLIENT) {
            modBus.addListener(ShowcaseClientDirector::registerKeys);
            TuningConfig.Screen.register(container);
        }
    }

    private static void registerWaterTankCommand(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("showcase")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("water_tank").executes(ctx -> {
                    var source = ctx.getSource();
                    WaterTankBuilder.build(source.getLevel());
                    var origin = WaterTankBuilder.ORIGIN;
                    source.sendSuccess(() -> Component.literal("[Showcase] Water tank built at "
                            + origin.getX() + " " + origin.getY() + " " + origin.getZ() + "."), false);
                    return 1;
                })));
    }
}
