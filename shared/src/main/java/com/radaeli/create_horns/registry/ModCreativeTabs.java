package com.radaeli.create_horns.registry;

import java.util.function.Supplier;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

import com.radaeli.create_horns.CreateHorns;

public final class ModCreativeTabs {
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, CreateHorns.MOD_ID);

    public static final Supplier<CreativeModeTab> MAIN = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.create_horns"))
            .icon(() -> {
                Item klaxon = BuiltInRegistries.ITEM.get(CreateHorns.id("klaxon_horn"));
                return klaxon != Items.AIR ? new ItemStack(klaxon) : new ItemStack(Items.BELL);
            })
            .displayItems((params, output) -> ModItems.hornItems().forEach(item -> output.accept(item.get())))
            .build());

    private ModCreativeTabs() {}

    public static void register(IEventBus modBus) {
        TABS.register(modBus);
    }
}
