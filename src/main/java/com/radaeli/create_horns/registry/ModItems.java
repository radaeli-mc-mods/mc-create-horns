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
import com.radaeli.create_horns.content.BikeBellPreviewItem;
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
        for (HornDefinition def : HornRegistry.all()) {
            var block = ModBlocks.all().get(def.id());
            HORN_ITEMS.add(ITEMS.register(def.name(), () -> def.handheld()
                    ? new HandheldHornItem(block.get(), def, new Item.Properties().stacksTo(16))
                    : new BlockItem(block.get(), new Item.Properties().stacksTo(def.tier().level() >= 4 ? 16 : 64))));
        }
        // Command-only previews. Keep them out of HORN_ITEMS and the creative tab.
        var bell = ModBlocks.all().get(ModBlocks.NEW_BIKE_BELL);
        ITEMS.register(ModBlocks.NEW_BIKE_BELL.getPath(),
                () -> new BikeBellPreviewItem(bell.get(), new Item.Properties().stacksTo(16)));
        var bulb = ModBlocks.all().get(ModBlocks.NEW_BULB_HORN);
        ITEMS.register(ModBlocks.NEW_BULB_HORN.getPath(),
                () -> new HandheldHornItem(bulb.get(), HornDefinitions.BULB_HORN, new Item.Properties().stacksTo(16)));
        var dual = ModBlocks.all().get(ModBlocks.NEW_CAR_DUAL_HORN);
        ITEMS.register(ModBlocks.NEW_CAR_DUAL_HORN.getPath(),
                () -> new BlockItem(dual.get(), new Item.Properties()));
        var klaxon = ModBlocks.all().get(ModBlocks.NEW_KLAXON_HORN);
        ITEMS.register(ModBlocks.NEW_KLAXON_HORN.getPath(),
                () -> new BlockItem(klaxon.get(), new Item.Properties()));
        var scooter = ModBlocks.all().get(ModBlocks.NEW_SCOOTER_BEEP);
        ITEMS.register(ModBlocks.NEW_SCOOTER_BEEP.getPath(),
                () -> new BlockItem(scooter.get(), new Item.Properties()));
        var preview = ModBlocks.all().get(ModBlocks.NEW_SHIP_FOGHORN);
        ITEMS.register(ModBlocks.NEW_SHIP_FOGHORN.getPath(),
                () -> new BlockItem(preview.get(), new Item.Properties().stacksTo(16)));
        ITEMS.register(modBus);
    }

    public static List<DeferredItem<? extends Item>> hornItems() {
        return HORN_ITEMS;
    }
}
