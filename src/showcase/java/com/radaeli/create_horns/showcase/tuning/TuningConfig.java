package com.radaeli.create_horns.showcase.tuning;

import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.ModConfigSpec;

/** Each player's own panel style. Read every time a panel opens, so a change needs no restart. */
public final class TuningConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue ADVANCED;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        ADVANCED = b.comment("Show musical names in the tuning panel (Major, C#5) instead of the simple ones (Happy, C#).")
                .translation("create_horns_showcase.configuration.advancedTuningPanel")
                .define("advancedTuningPanel", false);
        SPEC = b.build();
    }

    private TuningConfig() {}

    public static boolean advanced() {
        return SPEC.isLoaded() && ADVANCED.get();
    }

    public static void register(ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT, SPEC);
    }

    /** Adds the Config button in the mod list. Kept apart: these classes only exist on the client. */
    public static final class Screen {
        private Screen() {}

        public static void register(ModContainer container) {
            container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        }
    }
}
