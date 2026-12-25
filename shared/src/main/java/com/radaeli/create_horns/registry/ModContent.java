package com.radaeli.create_horns.registry;

import com.radaeli.create_horns.api.HornRegistry;
import com.radaeli.create_horns.platform.HornRegistrar;

/** Everything the mod registers, in an order that also works where objects are created at once. */
public final class ModContent {
    private ModContent() {}

    public static void register(HornRegistrar registrar) {
        HornDefinitions.bootstrap();
        ModSounds.register(registrar);
        ModBlocks.register(registrar);
        ModItems.register(registrar);
        ModBlockEntities.register(registrar);
        ModCreativeTabs.register(registrar);
        HornRegistry.freeze();
    }
}
