package com.radaeli.create_horns.registry;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import com.simibubi.create.content.processing.sequenced.SequencedAssemblyItem;

import com.radaeli.create_horns.CreateHorns;
import com.radaeli.create_horns.api.HornDefinition;
import com.radaeli.create_horns.api.HornRegistry;
import com.radaeli.create_horns.content.BikeBellItem;
import com.radaeli.create_horns.content.HandheldHornItem;

/** Block items for every horn (handheld horns ring when used in the air) plus sequenced-assembly intermediates. */
public final class ModItems {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(CreateHorns.MOD_ID);
    private static final List<DeferredItem<? extends Item>> HORN_ITEMS = new ArrayList<>();

    /** Transitional item of the truck_airhorn sequenced assembly. */
    public static final DeferredItem<SequencedAssemblyItem> INCOMPLETE_TRUCK_AIRHORN = ITEMS.register("incomplete_truck_airhorn",
            () -> new SequencedAssemblyItem(new Item.Properties().stacksTo(1)));

    /** Transitional item of the submarine_klaxon sequenced assembly. */
    public static final DeferredItem<SequencedAssemblyItem> INCOMPLETE_SUBMARINE_KLAXON = ITEMS.register("incomplete_submarine_klaxon",
            () -> new SequencedAssemblyItem(new Item.Properties().stacksTo(1)));

    private ModItems() {}

    public static void register(IEventBus modBus) {
        HornRegistry.all().forEach(def -> HORN_ITEMS.add(register(def)));
        HornRegistry.commandOnly().forEach(ModItems::register); // keep them out of HORN_ITEMS and the creative tab
        ITEMS.register(modBus);
    }

    private static DeferredItem<? extends Item> register(HornDefinition def) {
        var block = ModBlocks.all().get(def.id());
        return ITEMS.register(def.name(), () -> {
            var properties = new Item.Properties().stacksTo(def.handheld() || def.tier().level() >= 4 ? 16 : 64);
            if (def.base() == HornDefinitions.BIKE_BELL) return new BikeBellItem(block.get(), def, properties);
            return def.handheld() ? new HandheldHornItem(block.get(), def, properties)
                    : new BlockItem(block.get(), properties);
        });
    }

    public static List<DeferredItem<? extends Item>> hornItems() {
        return HORN_ITEMS;
    }
}
