package com.radaeli.create_horns;

import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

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
import com.radaeli.create_horns.registry.ModSounds;
import com.radaeli.create_horns.testutil.ClientTestHarness;
import com.radaeli.create_horns.testutil.ConfigTestSupport;

import static org.junit.jupiter.api.Assertions.*;

/** SOM-07: horns whose clips do not exist yet animate through every phase without touching the sound engine. */
class SilentHornTest {
    private ClientTestHarness client;

    @BeforeEach
    void setup() {
        ConfigTestSupport.loadDefaults();
        client = new ClientTestHarness();
    }

    @AfterEach
    void teardown() {
        client.close();
        ConfigTestSupport.resetAll();
    }

    static Stream<HornDefinition> silentHorns() {
        return HornRegistry.all().stream().filter(HornDefinition::silent);
    }

    private static HornStartPayload start(HornSource source, HornDefinition def, Vec3 pos, HornPhase phase) {
        return new HornStartPayload(source, def.id(), pos, 0, 1f, phase, 0, def.maxDistance(), 1f, false);
    }

    @ParameterizedTest
    @MethodSource("silentHorns")
    @DisplayName("SOM-07: Full cycle with particles and animation state, no sound event and no sound played")
    void fullCyclePlaysNothing(HornDefinition def) {
        assertTrue(def.soundParts().isEmpty());
        for (String part : List.of("start", "loop", "end", "oneshot")) assertNull(ModSounds.get(def, part));

        BlockPos pos = new BlockPos(2, 64, 2);
        client.setBlock(pos, ModBlocks.get(def).defaultBlockState());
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
            ClientHornManager.onStart(start(HornSource.fixed(UUID.randomUUID()), HornDefinitions.JERICHO_SIREN,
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
