package com.radaeli.create_horns.registry;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

import com.simibubi.create.content.processing.sequenced.SequencedAssemblyItem;

import com.radaeli.create_horns.api.HornDefinition;
import com.radaeli.create_horns.api.HornRegistry;
import com.radaeli.create_horns.content.BikeBellItem;
import com.radaeli.create_horns.content.HandheldHornItem;
import com.radaeli.create_horns.platform.HornRegistrar;

/** Block items for every horn (handheld horns ring when used in the air) plus sequenced-assembly intermediates. */
public final class ModItems {
    private static final List<Supplier<? extends Item>> HORN_ITEMS = new ArrayList<>();

    private ModItems() {}

    public static void register(HornRegistrar registrar) {
        for (HornDefinition def : HornRegistry.all()) {
            HORN_ITEMS.add(registrar.register(Registries.ITEM, def.name(), () -> create(def)));
        }
        // Transitional items of the sequenced assemblies
        for (HornDefinition def : List.of(HornDefinitions.TRUCK_AIRHORN, HornDefinitions.SUBMARINE_KLAXON)) {
            registrar.register(Registries.ITEM, "incomplete_" + def.name(),
                    () -> new SequencedAssemblyItem(new Item.Properties().stacksTo(1)));
        }
    }

    private static Item create(HornDefinition def) {
        Block block = ModBlocks.all().get(def.id()).get();
        Item.Properties properties = new Item.Properties().stacksTo(def.handheld() || def.tier().level() >= 4 ? 16 : 64);
        if (def == HornDefinitions.BIKE_BELL) return new BikeBellItem(block, def, properties);
        return def.handheld() ? new HandheldHornItem(block, def, properties) : new BlockItem(block, properties);
    }

    public static List<Supplier<? extends Item>> hornItems() {
        return HORN_ITEMS;
    }
}
