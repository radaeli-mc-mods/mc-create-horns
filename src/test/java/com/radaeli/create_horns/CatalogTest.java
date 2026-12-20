package com.radaeli.create_horns;

import com.radaeli.create_horns.api.*;
import com.radaeli.create_horns.client.sound.HornRolloff;
import com.radaeli.create_horns.content.*;
import com.radaeli.create_horns.registry.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.neoforged.fml.ModList;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.*;

class CatalogTest {
    @Test
    void expectedProfileAndRegistry() {
        assertEquals(Boolean.getBoolean("horns.sable"), ModList.get().isLoaded("sable"));
        assertEquals(Boolean.getBoolean("horns.loconautics"), ModList.get().isLoaded("loconautics"));
        assertTrue(ModList.get().isLoaded("create"));
        assertEquals(12, HornRegistry.all().size());
        assertEquals(12, ModItems.hornItems().size());
        assertEquals(CreateHorns.id("main"), BuiltInRegistries.CREATIVE_MODE_TAB.getKey(ModCreativeTabs.MAIN.get()));
        assertNotSame(ModItems.INCOMPLETE_SUBMARINE_KLAXON.get(), ModItems.INCOMPLETE_TRUCK_AIRHORN.get());
    }

    @ParameterizedTest
    @CsvSource({
        "bike_bell,1,24,0.80,1,0.89 1 1.12,19 9",
        "bulb_horn,1,28,0.85,1,0.84 1 1.19,10 10",
        "scooter_beep,1,32,0.85,1,0.89 1 1.12,6 6 8",
        "klaxon_horn,2,64,0.90,1,0.89 1 1.12,7 8 14",
        "car_dual_horn,2,72,0.92,1,0.89 1 1.12 1.26,5 8 8",
        "brass_bugle,2,80,0.95,1,0.84 1 1.19 1.33,10 8 15",
        "truck_airhorn,3,160,1,2,0.79 0.89 1 1.12,8 10 19",
        "diesel_train_horn,3,200,1,2,0.79 0.89 1 1.12 1.26,9 12 31",
        "steam_chime_whistle,3,192,1,2,0.75 0.89 1 1.19,14 12 45",
        "ship_foghorn,4,384,1,1,0.84 1 1.19,16 24 39",
        "airship_tyfon,4,448,1,1,0.84 1 1.19,9 24 53",
        "submarine_klaxon,4,320,1,1,0.84 1 1.19,10 16 25"
    })
    void catalog(String id, int tier, int range, float volume, int note, String pitches, String timing) {
        var key = CreateHorns.id(id);
        var h = HornRegistry.get(key);
        assertNotNull(h);
        assertEquals(HornTier.byLevel(tier), h.tier());
        assertEquals(range, h.maxDistance());
        assertEquals(volume, h.volume());
        assertEquals(note, h.defaultNote());
        var expected = pitches.split(" ");
        assertEquals(expected.length, h.notes().size());
        for (int i = 0; i < expected.length; i++) assertEquals(Float.parseFloat(expected[i]), h.note(i).pitch());
        assertTrue(h.supportsTrainWhistle());
        assertEquals(id.equals("submarine_klaxon"), h.hasMuffledVariant());
        boolean large = id.equals("ship_foghorn") || id.equals("airship_tyfon");
        assertEquals(large, h.multiblock() == HornMultiblock.TWO_BLOCK);
        var block = BuiltInRegistries.BLOCK.get(key);
        assertEquals(large, block instanceof LargeHornBlock);
        assertSame(h, assertInstanceOf(HornDefinitionHolder.class, block).hornDefinition());
        assertSame(block.asItem(), BuiltInRegistries.ITEM.get(key));
        assertTrue(ModItems.hornItems().stream().anyMatch(item -> item.get() == block.asItem()));
        boolean handheld = id.equals("bike_bell") || id.equals("bulb_horn");
        assertEquals(handheld, h.handheld());
        assertEquals(handheld, block.asItem() instanceof HandheldHornItem);
        assertEquals(handheld ? AudioMode.ONESHOT : AudioMode.THREE_PART, h.audioMode());
        assertEquals(timing, handheld ? h.oneshotTicks() + " " + h.oneshotRepeatTicks()
                : h.startTicks() + " " + h.minSustainTicks() + " " + h.endTicks());
        assertEquals(1f, HornRolloff.gain(0, range));
        assertEquals(1f, HornRolloff.gain(1, range));
        assertEquals(.4f, HornRolloff.gain(Math.sqrt(range), range), .00001);
        for (int d = 2; d <= range; d++) assertTrue(HornRolloff.gain(d, range) < HornRolloff.gain(d - 1, range));
        assertEquals(0f, HornRolloff.gain(range, range));
        assertEquals(0f, HornRolloff.gain(range + 1, range));
    }
}
