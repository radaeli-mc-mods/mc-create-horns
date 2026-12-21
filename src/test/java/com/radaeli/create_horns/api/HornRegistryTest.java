package com.radaeli.create_horns.api;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.radaeli.create_horns.CreateHorns;
import com.radaeli.create_horns.testutil.TestWorldHarness;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Covers matrix ID CAT-02: isolated registry duplicate/freeze guards and unknown ID lookup.
 */
class HornRegistryTest {
    @AfterEach
    void cleanup() {
        TestWorldHarness.resetGlobalState();
    }

    @Test
    @DisplayName("CAT-02: Duplicate IDs and post-freeze registrations fail without mutating prior entries")
    void cat02DuplicateAndFrozenRegistryRejections() {
        HornRegistry.Store store = new HornRegistry.Store();
        ResourceLocation id = CreateHorns.id("test_horn");
        HornDefinition first = HornDefinition.builder(id).tier(HornTier.LIGHT).maxDistance(20).build();
        HornDefinition duplicate = HornDefinition.builder(id).tier(HornTier.HEAVY).maxDistance(99).build();
        HornDefinition afterFreeze = HornDefinition.builder(CreateHorns.id("late_horn")).tier(HornTier.LIGHT).build();

        assertSame(first, store.register(first));
        assertThrows(IllegalArgumentException.class, () -> store.register(duplicate));
        assertSame(first, store.get(id));
        assertEquals(1, store.all().size());

        store.freeze();
        assertThrows(IllegalStateException.class, () -> store.register(afterFreeze));
        assertNull(store.get(afterFreeze.id()));
        assertEquals(1, store.all().size());

        // Live registry is already frozen after mod construction
        assertThrows(IllegalStateException.class, () -> HornRegistry.register(afterFreeze));
    }

    @Test
    @DisplayName("CAT-02: Unknown horn ID lookup returns null and does not start a sound")
    void cat02UnknownHornDoesNotStart() {
        TestWorldHarness world = new TestWorldHarness();
        ResourceLocation unknown = CreateHorns.id("nonexistent_horn");
        assertNull(HornsApi.definition(unknown));

        HornSource source = HornSource.fixed(java.util.UUID.randomUUID());
        assertFalse(HornsApi.start(world.level(), source, Vec3.ZERO, unknown, 0, HornTrigger.CLICK));
        assertEquals(HornPhase.IDLE, HornsApi.phase(world.level(), source));
        assertFalse(HornsApi.isActive(world.level(), source));
    }
}
