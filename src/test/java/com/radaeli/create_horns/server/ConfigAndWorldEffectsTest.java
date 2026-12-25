package com.radaeli.create_horns.server;

import java.util.List;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.control.LookControl;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.MockedStatic;

import com.radaeli.create_horns.api.HornDefinition;
import com.radaeli.create_horns.api.HornPhase;
import com.radaeli.create_horns.api.HornSource;
import com.radaeli.create_horns.api.HornTier;
import com.radaeli.create_horns.api.HornTrigger;
import com.radaeli.create_horns.api.HornsApi;
import com.radaeli.create_horns.compat.VehicleHornKeyHandler;
import com.radaeli.create_horns.compat.network.VehicleHornPayload;
import com.radaeli.create_horns.config.HornsServerConfig;
import com.radaeli.create_horns.config.HornsServerConfig.Effect;
import com.radaeli.create_horns.content.HandheldHornItem;
import com.radaeli.create_horns.content.HornBlock;
import com.radaeli.create_horns.content.HornBlockEntity;
import com.radaeli.create_horns.registry.HornDefinitions;
import com.radaeli.create_horns.registry.ModBlocks;
import com.radaeli.create_horns.registry.ModItems;
import com.radaeli.create_horns.testutil.ConfigTestSupport;
import com.radaeli.create_horns.testutil.PacketCapture;
import com.radaeli.create_horns.testutil.TestWorldHarness;
import com.radaeli.create_horns.tuning.HornTuning;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;

/**
 * Covers matrix IDs CFG-01, CFG-02, FX-01, FX-02, and FX-03.
 */
class ConfigAndWorldEffectsTest {
    private TestWorldHarness world;
    private PacketCapture packets;
    private MockedStatic<DefaultRandomPos> randomPosMock;
    private int entityId = 500;

    @BeforeEach
    void setup() {
        ConfigTestSupport.loadDefaults();
        world = new TestWorldHarness();
        packets = new PacketCapture();
        randomPosMock = mockStatic(DefaultRandomPos.class);
        randomPosMock.when(() -> DefaultRandomPos.getPosAway(any(), anyInt(), anyInt(), any()))
                .thenReturn(new Vec3(100, 64, 100));
    }

    @AfterEach
    void teardown() {
        randomPosMock.close();
        packets.close();
        TestWorldHarness.resetGlobalState();
        ConfigTestSupport.resetAll();
    }

    @Test
    @DisplayName("CFG-01: Global, per-tier, and per-ID overrides (short/qualified/invalid) and reload cache invalidation")
    void cfg01ScalingOverridesAndReload() {
        HornDefinition ship = HornDefinitions.SHIP_FOGHORN; // base 384, vol 1.0, tier 4
        HornDefinition klaxon = HornDefinitions.KLAXON_HORN; // base 64, vol 0.54, tier 2

        ConfigTestSupport.setServer("sound.rangeMultiplier", 1.5);
        ConfigTestSupport.setServer("sound.volumeMultiplier", 0.5);
        ConfigTestSupport.setServer("tier2.maxDistance", 2.0);
        ConfigTestSupport.setServer("tier2.volume", 0.8);
        ConfigTestSupport.setServer("overrides.horns", List.of(
                "ship_foghorn maxDistance=300,volume=0.6,animalsLook=20",
                "create_horns:klaxon_horn wakeVillagers=10",
                "bad_entry_without_kv",
                "ship_foghorn volume=notanumber"
        ));

        // Override replaces tier multiplier, global multiplier applies on top
        assertEquals(450f, HornsServerConfig.maxDistance(ship), 0.01f); // 300 * 1.5
        assertEquals(0.30f, HornsServerConfig.volume(ship), 0.001f); // 0.6 * 0.5
        assertEquals(20, HornsServerConfig.effectRadius(ship, Effect.ANIMALS_LOOK));

        assertEquals(192f, HornsServerConfig.maxDistance(klaxon), 0.01f); // 64 * 2.0 * 1.5
        assertEquals(0.216f, HornsServerConfig.volume(klaxon), 0.001f); // 0.54 * 0.8 * 0.5
        assertEquals(10, HornsServerConfig.effectRadius(klaxon, Effect.WAKE_VILLAGERS));

        // Clamp bounds: maxDistance >= 1, volume >= 0
        ConfigTestSupport.setServer("sound.rangeMultiplier", 0.0);
        ConfigTestSupport.setServer("sound.volumeMultiplier", 0.0);
        assertEquals(1f, HornsServerConfig.maxDistance(klaxon));
        assertEquals(0f, HornsServerConfig.volume(klaxon));

        // Reload with new list instance invalidates parsed override cache
        ConfigTestSupport.reloadServer(cfg -> {
            cfg.set("sound.rangeMultiplier", 1.0);
            cfg.set("overrides.horns", List.of("ship_foghorn maxDistance=100"));
        });
        assertEquals(100f, HornsServerConfig.maxDistance(ship), 0.01f);
    }

    @Test
    @DisplayName("CFG-02: Disabling by tier and ID blocks click, preview, redstone, handheld, vehicle key, and bypass")
    void cfg02DisabledTiersAndHorns() {
        BlockPos pos = new BlockPos(2, 64, 2);
        HornBlock block = (HornBlock) ModBlocks.get(HornDefinitions.SCOOTER_BEEP);
        HornBlockEntity be = world.placeHorn(pos, block.defaultBlockState());
        ServerPlayer player = world.addPlayer(UUID.randomUUID(), Vec3.ZERO);
        HandheldHornItem bell = (HandheldHornItem) ModItems.hornItems().stream()
                .map(h -> h.get()).filter(i -> i instanceof HandheldHornItem h && h.hornDefinition() == HornDefinitions.BIKE_BELL)
                .findFirst().orElseThrow();
        when(player.getItemInHand(InteractionHand.MAIN_HAND)).thenReturn(new ItemStack(bell));

        // Disable Tier 1 (affects Scooter & Bike Bell) and specific ID Klaxon
        ConfigTestSupport.setServer("antispam.disabledTiers", List.of(1));
        ConfigTestSupport.setServer("antispam.disabledHorns", List.of("klaxon_horn", "create_horns:brass_bugle"));

        assertFalse(be.click(player));
        be.cycleNote(player); // no preview
        be.updateRedstone(true);
        bell.use(world.level(), player, InteractionHand.MAIN_HAND);
        VehicleHornKeyHandler.handle(player, new VehicleHornPayload(true, -1));
        assertFalse(HornsApi.start(world.level(), HornSource.fixed(UUID.randomUUID()), Vec3.ZERO,
                HornDefinitions.KLAXON_HORN.id(), HornTuning.DEFAULT.encode(), HornTrigger.CLICK, true));
        assertFalse(HornsApi.start(world.level(), HornSource.fixed(UUID.randomUUID()), Vec3.ZERO,
                HornDefinitions.BRASS_BUGLE.id(), HornTuning.DEFAULT.encode(), HornTrigger.CLICK, true));

        assertTrue(packets.all().isEmpty());
        assertEquals(HornPhase.IDLE, HornsApi.phase(world.level(), HornSource.block(pos)));

        // Re-enable restores activation
        be.updateRedstone(false);
        ConfigTestSupport.setServer("antispam.disabledTiers", List.of());
        ConfigTestSupport.setServer("antispam.disabledHorns", List.of());
        assertTrue(be.click(player));
        assertEquals(HornPhase.ATTACK, HornsApi.phase(world.level(), HornSource.block(pos)));
    }

    @ParameterizedTest
    @CsvSource({
            "bike_bell, 6, 0, 0, 0",
            "klaxon_horn, 12, 8, 6, 0",
            "truck_airhorn, 24, 16, 16, 12",
            "ship_foghorn, 48, 32, 32, 24"
    })
    @DisplayName("FX-01: Progressive sphere radii per tier (inside, exact diagonal boundary, and outside)")
    void fx01ProgressiveWorldEffectRadii(String hornId, int lookR, int fleeR, int villagerR, int playerR) {
        HornDefinition def = HornDefinitions.BIKE_BELL;
        for (HornDefinition d : com.radaeli.create_horns.api.HornRegistry.all()) {
            if (d.name().equals(hornId)) def = d;
        }
        Vec3 origin = Vec3.ZERO;

        // Animal at look boundary vs outside
        Animal lookEdge = mockAnimal(diagonalPoint(lookR), false, false);
        Animal lookOut = mockAnimal(diagonalPoint(lookR + 0.2), false, false);
        Animal fleeEdge = fleeR > 0 ? mockAnimal(diagonalPoint(fleeR), false, false) : null;
        Villager vEdge = villagerR > 0 ? mockVillager(diagonalPoint(villagerR), true) : null;
        Villager vOut = villagerR > 0 ? mockVillager(diagonalPoint(villagerR + 0.2), true) : null;
        ServerPlayer pEdge = playerR > 0 ? world.addPlayer(UUID.randomUUID(), diagonalPoint(playerR)) : null;
        ServerPlayer pOut = playerR > 0 ? world.addPlayer(UUID.randomUUID(), diagonalPoint(playerR + 0.2)) : null;
        if (pEdge != null) when(pEdge.isSleeping()).thenReturn(true);
        if (pOut != null) when(pOut.isSleeping()).thenReturn(true);

        HornWorldEffects.apply(world.level(), def, origin);

        if (fleeR > 0) {
            verify(fleeEdge.getNavigation()).moveTo(anyDouble(), anyDouble(), anyDouble(), anyDouble());
            verify(lookEdge.getLookControl()).setLookAt(0, 0, 0);
        } else {
            verify(lookEdge.getLookControl()).setLookAt(0, 0, 0);
            verify(lookEdge.getNavigation(), never()).moveTo(anyDouble(), anyDouble(), anyDouble(), anyDouble());
        }
        verify(lookOut.getLookControl(), never()).setLookAt(anyDouble(), anyDouble(), anyDouble());

        if (villagerR > 0) {
            verify(vEdge).stopSleeping();
            verify(vOut, never()).stopSleeping();
        }
        if (playerR > 0) {
            verify(pEdge).stopSleepInBed(true, true);
            verify(pOut, never()).stopSleepInBed(anyBoolean(), anyBoolean());
        }
    }

    @Test
    @DisplayName("FX-02: Animal state filters (free flees, tamed/sitting ignored, leashed/vehicle only look)")
    void fx02AnimalFiltering() {
        Animal free = mockAnimal(new Vec3(3, 0, 0), false, false);
        TamableAnimal tamed = mockTamable(new Vec3(3, 0, 0), true, false);
        TamableAnimal sitting = mockTamable(new Vec3(3, 0, 0), false, true);
        Animal leashed = mockAnimal(new Vec3(3, 0, 0), true, false);
        Animal mounted = mockAnimal(new Vec3(3, 0, 0), false, true);

        HornWorldEffects.apply(world.level(), HornDefinitions.KLAXON_HORN, Vec3.ZERO);

        verify(free.getNavigation()).moveTo(anyDouble(), anyDouble(), anyDouble(), anyDouble());
        verify(tamed.getNavigation(), never()).moveTo(anyDouble(), anyDouble(), anyDouble(), anyDouble());
        verify(tamed.getLookControl(), never()).setLookAt(anyDouble(), anyDouble(), anyDouble());
        verify(sitting.getNavigation(), never()).moveTo(anyDouble(), anyDouble(), anyDouble(), anyDouble());
        verify(sitting.getLookControl(), never()).setLookAt(anyDouble(), anyDouble(), anyDouble());
        verify(leashed.getNavigation(), never()).moveTo(anyDouble(), anyDouble(), anyDouble(), anyDouble());
        verify(leashed.getLookControl()).setLookAt(0, 0, 0);
        verify(mounted.getNavigation(), never()).moveTo(anyDouble(), anyDouble(), anyDouble(), anyDouble());
        verify(mounted.getLookControl()).setLookAt(0, 0, 0);
    }

    @Test
    @DisplayName("FX-03: Preview skips effects, retrigger at 60 ticks, wakePlayers=false, and per-ID override")
    void fx03PreviewRetriggerAndConfigToggles() {
        Villager villager = mockVillager(new Vec3(4, 0, 0), true);
        ServerPlayer sleeper = world.addPlayer(UUID.randomUUID(), new Vec3(4, 0, 0));
        when(sleeper.isSleeping()).thenReturn(true);

        // Preview does not trigger world effects
        HornSource src = HornSource.fixed(UUID.randomUUID());
        HornsApi.start(world.level(), src, Vec3.ZERO, HornDefinitions.TRUCK_AIRHORN.id(), HornTuning.DEFAULT.encode(), HornTrigger.PREVIEW);
        verify(villager, never()).stopSleeping();
        verify(sleeper, never()).stopSleepInBed(anyBoolean(), anyBoolean());
        HornsApi.stop(world.level(), src);

        // HELD triggers at 0, not at 59, retriggers at 60, not at 61
        ConfigTestSupport.setServer("effects.wakePlayers", false);
        HornsApi.start(world.level(), src, Vec3.ZERO, HornDefinitions.TRUCK_AIRHORN.id(), HornTuning.DEFAULT.encode(), HornTrigger.HELD);
        verify(villager, times(1)).stopSleeping();
        verify(sleeper, never()).stopSleepInBed(anyBoolean(), anyBoolean());

        world.advance(59);
        verify(villager, times(1)).stopSleeping();
        world.advance(1); // t=60
        verify(villager, times(2)).stopSleeping();
        world.advance(1); // t=61
        verify(villager, times(2)).stopSleeping();
        HornsApi.stop(world.level(), src);

        // Per-ID override wakePlayers=0 blocks waking even when global wakePlayers=true
        ConfigTestSupport.setServer("effects.wakePlayers", true);
        ConfigTestSupport.setServer("overrides.horns", List.of("truck_airhorn wakePlayers=0"));
        HornsApi.start(world.level(), src, Vec3.ZERO, HornDefinitions.TRUCK_AIRHORN.id(), HornTuning.DEFAULT.encode(), HornTrigger.CLICK);
        verify(sleeper, never()).stopSleepInBed(anyBoolean(), anyBoolean());
    }

    private static Vec3 diagonalPoint(double radius) {
        double c = (radius - 0.001) / Math.sqrt(3.0);
        return new Vec3(c, c, c);
    }

    private Animal mockAnimal(Vec3 pos, boolean leashed, boolean vehicle) {
        Animal a = mock(Animal.class);
        PathNavigation nav = mock(PathNavigation.class);
        LookControl look = mock(LookControl.class);
        when(a.isAlive()).thenReturn(true);
        when(a.position()).thenReturn(pos);
        when(a.getBoundingBox()).thenReturn(new AABB(pos.x - 0.5, pos.y - 0.5, pos.z - 0.5, pos.x + 0.5, pos.y + 0.5, pos.z + 0.5));
        when(a.isLeashed()).thenReturn(leashed);
        when(a.isVehicle()).thenReturn(vehicle);
        when(a.getNavigation()).thenReturn(nav);
        when(a.getLookControl()).thenReturn(look);
        world.registerEntity(a, entityId++, UUID.randomUUID());
        return a;
    }

    private TamableAnimal mockTamable(Vec3 pos, boolean tame, boolean sitting) {
        TamableAnimal a = mock(TamableAnimal.class);
        PathNavigation nav = mock(PathNavigation.class);
        LookControl look = mock(LookControl.class);
        when(a.isAlive()).thenReturn(true);
        when(a.position()).thenReturn(pos);
        when(a.getBoundingBox()).thenReturn(new AABB(pos.x - 0.5, pos.y - 0.5, pos.z - 0.5, pos.x + 0.5, pos.y + 0.5, pos.z + 0.5));
        when(a.isTame()).thenReturn(tame);
        when(a.isOrderedToSit()).thenReturn(sitting);
        when(a.getNavigation()).thenReturn(nav);
        when(a.getLookControl()).thenReturn(look);
        world.registerEntity(a, entityId++, UUID.randomUUID());
        return a;
    }

    private Villager mockVillager(Vec3 pos, boolean sleeping) {
        Villager v = mock(Villager.class);
        when(v.isAlive()).thenReturn(true);
        when(v.position()).thenReturn(pos);
        when(v.getBoundingBox()).thenReturn(new AABB(pos.x - 0.5, pos.y - 0.5, pos.z - 0.5, pos.x + 0.5, pos.y + 0.5, pos.z + 0.5));
        when(v.isSleeping()).thenReturn(sleeping);
        world.registerEntity(v, entityId++, UUID.randomUUID());
        return v;
    }
}
