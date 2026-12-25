package com.radaeli.create_horns.registry;

import java.util.function.Supplier;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import com.radaeli.create_horns.CreateHorns;
import com.radaeli.create_horns.platform.HornPlatform;
import com.radaeli.create_horns.platform.HornRegistrar;

public final class ModCreativeTabs {
    /** Set by {@link #register}. */
    public static Supplier<CreativeModeTab> MAIN;

    private ModCreativeTabs() {}

    public static void register(HornRegistrar registrar) {
        MAIN = registrar.register(Registries.CREATIVE_MODE_TAB, "main", () -> HornPlatform.get().creativeTab()
                .title(Component.translatable("itemGroup.create_horns"))
                .icon(() -> {
                    Item klaxon = BuiltInRegistries.ITEM.get(CreateHorns.id("klaxon_horn"));
                    return klaxon != Items.AIR ? new ItemStack(klaxon) : new ItemStack(Items.BELL);
                })
                .displayItems((params, output) -> ModItems.hornItems().forEach(item -> output.accept(item.get())))
                .build());
    }
}
