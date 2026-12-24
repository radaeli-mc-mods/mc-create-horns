package com.radaeli.create_horns;

import java.util.Map;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.radaeli.create_horns.api.HornDefinition;
import com.radaeli.create_horns.api.HornPhase;
import com.radaeli.create_horns.api.HornRegistry;
import com.radaeli.create_horns.api.HornSource;
import com.radaeli.create_horns.api.HornTier;
import com.radaeli.create_horns.client.ClientHornManager;
import com.radaeli.create_horns.network.HornPhasePayload;
import com.radaeli.create_horns.network.HornStartPayload;
import com.radaeli.create_horns.registry.HornDefinitions;
import com.radaeli.create_horns.registry.ModBlocks;
import com.radaeli.create_horns.testutil.ClientTestHarness;
import com.radaeli.create_horns.testutil.ConfigTestSupport;

import static org.junit.jupiter.api.Assertions.*;

/** SOM-07: horns whose clips do not exist yet animate through every phase without touching the sound engine. */
class SilentHornTest {
    private ClientTestHarness client;

    @BeforeEach
    void setup() throws ReflectiveOperationException {
        ConfigTestSupport.loadDefaults();
        client = new ClientTestHarness();
        catalog().put(MUTE.id(), MUTE);
    }

    @AfterEach
    void teardown() throws ReflectiveOperationException {
        catalog().put(MUTE.id(), HornDefinitions.JERICHO_SIREN);
        client.close();
        ConfigTestSupport.resetAll();
    }

    /** The Jericho Siren as it was before it had clips. Every horn of the catalog has them now. */
    private static final HornDefinition MUTE = HornDefinition.builder(HornDefinitions.JERICHO_SIREN.id())
            .tier(HornTier.HEAVY).timing(24, 20, 40).silent().build();

    /** The frozen registry, opened to swap one horn for its mute version. */
    @SuppressWarnings("unchecked")
    private static Map<ResourceLocation, HornDefinition> catalog() throws ReflectiveOperationException {
        var store = HornRegistry.class.getDeclaredField("DEFAULT");
        store.setAccessible(true);
        var definitions = store.getType().getDeclaredField("definitions");
        definitions.setAccessible(true);
        return (Map<ResourceLocation, HornDefinition>) definitions.get(store.get(null));
    }

    private static HornStartPayload start(HornSource source, HornDefinition def, Vec3 pos, HornPhase phase) {
        return new HornStartPayload(source, def.id(), pos, 0, 1f, phase, 0, def.maxDistance(), 1f, false);
    }

    @Test
    @DisplayName("SOM-07: Full cycle with particles and animation state, no sound event and no sound played")
    void fullCyclePlaysNothing() {
        HornDefinition def = MUTE;
        assertTrue(def.soundParts().isEmpty());

        BlockPos pos = new BlockPos(2, 64, 2);
        client.setBlock(pos, ModBlocks.get(HornDefinitions.JERICHO_SIREN).defaultBlockState());
        client.setCameraPos(pos.getCenter());
        HornSource source = HornSource.block(pos);
        ClientHornManager.onStart(start(source, def, pos.getCenter(), HornPhase.ATTACK));
        client.advance(1);
        assertEquals(HornPhase.ATTACK, ClientHornManager.stateFor(source).phase());
        client.advance(def.startTicks() + 7);
        assertEquals(HornPhase.SUSTAIN, ClientHornManager.stateFor(source).phase());
        assertFalse(client.particles().isEmpty());
        ClientHornManager.onPhase(new HornPhasePayload(source, HornPhase.RELEASE));
        client.advance(1);
        assertEquals(HornPhase.RELEASE, ClientHornManager.stateFor(source).phase());
        client.advance(def.endTicks() + 4);
        assertNull(ClientHornManager.stateFor(source));
        assertTrue(client.playedSounds().isEmpty());
    }

    @Test
    @DisplayName("SOM-07: Silent horns never take an audio slot from an audible one")
    void silentHornsDoNotUseSlots() {
        ConfigTestSupport.setClient("sound.maxInstances", 1);
        for (int i = 0; i < 3; i++) {
            ClientHornManager.onStart(start(HornSource.fixed(UUID.randomUUID()), MUTE,
                    Vec3.ZERO, HornPhase.SUSTAIN));
        }
        HornSource foghorn = HornSource.fixed(UUID.randomUUID());
        ClientHornManager.onStart(start(foghorn, HornDefinitions.SHIP_FOGHORN, new Vec3(50, 0, 0), HornPhase.SUSTAIN));
        assertEquals(1, client.playedSounds().size());
        client.advance(5);
        assertTrue(client.activeSounds().containsAll(client.playedSounds()), "The foghorn lost its slot");
        assertEquals(1, client.playedSounds().size());
    }

    @Test
    @DisplayName("SOM-07: silent() removes clips and the train whistle, also with a muffled variant")
    void builderFlag() {
        var def = HornDefinition.builder(CreateHorns.id("silent_probe")).tier(HornTier.LIGHT).muffledVariant().silent().build();
        assertTrue(def.silent());
        assertTrue(def.soundParts().isEmpty());
        assertFalse(def.supportsTrainWhistle());
        assertFalse(HornDefinition.builder(CreateHorns.id("loud_probe")).tier(HornTier.LIGHT).build().silent());
    }
}
