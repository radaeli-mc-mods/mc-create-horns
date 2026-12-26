package com.radaeli.create_horns.client;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.IntConsumer;

import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundBufferLibrary;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import com.radaeli.create_horns.CreateHorns;
import com.radaeli.create_horns.api.HornDefinition;
import com.radaeli.create_horns.api.HornPhase;
import com.radaeli.create_horns.api.HornRegistry;
import com.radaeli.create_horns.api.HornSource;
import com.radaeli.create_horns.api.HornTier;
import com.radaeli.create_horns.api.PositionResolver;
import com.radaeli.create_horns.api.PositionResolvers;
import com.radaeli.create_horns.client.anim.EnvelopeProgress;
import com.radaeli.create_horns.client.anim.HornAnimator;
import com.radaeli.create_horns.client.anim.HornAnimators;
import com.radaeli.create_horns.client.anim.SubmarineKlaxonAnimator;
import com.radaeli.create_horns.client.render.HornPartials;
import com.radaeli.create_horns.client.render.HornParticles;
import com.radaeli.create_horns.client.sound.HornRolloff;
import com.radaeli.create_horns.client.sound.HornSoundInstance;
import com.radaeli.create_horns.content.HornBlock;
import com.radaeli.create_horns.content.HornPart;
import com.radaeli.create_horns.content.LargeHornBlock;
import com.radaeli.create_horns.network.HornPhasePayload;
import com.radaeli.create_horns.network.HornPositionsPayload;
import com.radaeli.create_horns.network.HornStartPayload;
import com.radaeli.create_horns.network.HornStopPayload;
import com.radaeli.create_horns.registry.HornDefinitions;
import com.radaeli.create_horns.registry.ModBlocks;
import com.radaeli.create_horns.testutil.ClientTestHarness;
import com.radaeli.create_horns.testutil.ConfigTestSupport;
import com.radaeli.create_horns.tuning.BlastStyle;
import com.radaeli.create_horns.tuning.HornTuning;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Covers matrix IDs NET-07, CLI-01 through CLI-05, and VIS-01 through VIS-04.
 */
class ClientAudioAndVisualTest {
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

    @Test
    @DisplayName("NET-07: Orphan phase/position/stop, duplicate stop, and re-start over active source leave no ghost voices")
    void net07OrphanPacketsAndRestartSafety() {
        HornSource ghost = HornSource.fixed(UUID.randomUUID());
        ClientHornManager.onPhase(new HornPhasePayload(ghost, HornPhase.RELEASE));
        ClientHornManager.onPositions(new HornPositionsPayload(List.of(new HornPositionsPayload.Update(ghost, Vec3.ZERO, Vec3.ZERO))));
        ClientHornManager.onStop(new HornStopPayload(ghost));
        assertNull(ClientHornManager.stateFor(ghost));
        assertTrue(client.playedSounds().isEmpty());

        HornSource src = HornSource.fixed(UUID.randomUUID());
        ClientHornManager.onStart(new HornStartPayload(src, HornDefinitions.SCOOTER_BEEP.id(),
                Vec3.ZERO, HornTuning.DEFAULT.encode(), 1f, HornPhase.SUSTAIN, 0, 32f, 0.85f, false));
        ClientHornManager.onStart(new HornStartPayload(src, HornDefinitions.SCOOTER_BEEP.id(),
                Vec3.ZERO, HornTuning.DEFAULT.encode(), 1f, HornPhase.ATTACK, 0, 32f, 0.85f, false));
        // Old voice detached to TAILS; duplicate stops are safe
        ClientHornManager.onStop(new HornStopPayload(src));
        ClientHornManager.onStop(new HornStopPayload(src));
        client.advance(10);
        assertNull(ClientHornManager.stateFor(src));
    }

    @Test
    @DisplayName("CLI-01: HornRolloff monotonicity, master volume 0, and gain hard cap 0.85")
    void cli01RolloffMasterVolumeAndHardCap() {
        assertEquals(1f, HornRolloff.gain(0, 64));
        assertEquals(1f, HornRolloff.gain(1, 64));
        float prev = HornRolloff.gain(1, 64);
        for (int d : new int[]{2, 8, 16, 32, 48, 63}) {
            float g = HornRolloff.gain(d, 64);
            assertTrue(g < prev && g > 0f, "Expected strict monotonic decay at " + d);
            prev = g;
        }
        assertEquals(0f, HornRolloff.gain(64, 64));
        assertEquals(0f, HornRolloff.gain(100, 64));
        assertEquals(1f, HornRolloff.gain(0.5, 0.5f));
        assertEquals(0f, HornRolloff.gain(1.5, 0.5f));

        // Hard cap 0.85 on point-blank source
        HornSource src = HornSource.fixed(UUID.randomUUID());
        ClientHornManager.onStart(new HornStartPayload(src, HornDefinitions.TRUCK_AIRHORN.id(),
                Vec3.ZERO, HornTuning.DEFAULT.encode(), 1f, HornPhase.SUSTAIN, 0, 384f, 1.0f, false));
        client.tickClient();
        assertEquals(0.85f, ClientHornManager.stateFor(src).audibleGain(), 0.001f);

        // Master volume 0 silences gain
        ConfigTestSupport.setClient("sound.masterVolume", 0.0);
        client.tickClient();
        assertEquals(0f, ClientHornManager.stateFor(src).audibleGain(), 0.001f);
    }

    @Test
    @DisplayName("NET-12: A sync for a horn that sounds takes over its signal and nothing else; one for a stopped horn starts it")
    void net12SignalFromTheServer() {
        HornSource src = HornSource.fixed(UUID.randomUUID());
        HornDefinition siren = HornDefinitions.JERICHO_SIREN;
        int expressive = HornTuning.DEFAULT.with(BlastStyle.EXPRESSIVE).encode();
        IntConsumer sync = signal -> ClientHornManager.onStart(new HornStartPayload(src, siren.id(), new Vec3(400, 0, 0),
                HornTuning.withSignal(expressive, signal), 1f, HornPhase.SUSTAIN, 0, siren.maxDistance(), siren.volume(), true));
        sync.accept(1);
        client.advance(20);
        int played = client.playedSounds().size();
        assertTrue(ClientHornManager.stateFor(src).audibleGain() > 0, "heard at 400 blocks");
        assertEquals(1 / 15f, ClientHornManager.stateFor(src).pressure(), 0.01f);
        sync.accept(15);
        client.advance(20);
        assertEquals(played, client.playedSounds().size());
        assertEquals(1, ClientHornManager.stateFor(src).pressure(), 0.01f);
        ClientHornManager.onStop(new HornStopPayload(src));
        sync.accept(15);
        assertTrue(client.playedSounds().size() > played);
    }

    /** Gain of a horn sounding {@code blocks} away from the camera, with the volume and range of its definition. */
    private float gainAt(HornDefinition def, double blocks) {
        ClientHornManager.clear(); // one at a time: only 24 horns sound at once
        HornSource src = HornSource.fixed(UUID.randomUUID());
        ClientHornManager.onStart(new HornStartPayload(src, def.id(), new Vec3(blocks, 0, 0), def.defaultNote(), 1f,
                HornPhase.SUSTAIN, 0, def.maxDistance(), def.volume(), false));
        client.tickClient();
        return ClientHornManager.stateFor(src).audibleGain();
    }

    @Test
    @DisplayName("CLI-01b: Colossal horns keep full volume for 8 blocks and stay above every other horn")
    void cli01bColossalHornsOverpower() {
        // a longer full range never cuts a short range off, and 1 block is the plain curve
        assertEquals(HornRolloff.gain(20, 64), HornRolloff.gain(20, 64, 1f));
        assertEquals(1f, HornRolloff.gain(8, 384, 8f));
        assertTrue(HornRolloff.gain(9, 384, 8f) < 1f);
        assertEquals(0f, HornRolloff.gain(384, 384, 8f));
        assertTrue(HornRolloff.gain(5, 6, 8f) < 1f);
        assertEquals(0f, HornRolloff.gain(6, 6, 8f));

        for (double blocks : new double[]{0.5, 2, 5, 8, 16}) {
            float quietestColossal = 1f;
            float loudestOther = 0f;
            for (HornDefinition def : HornRegistry.all()) {
                float gain = gainAt(def, blocks);
                if (def.tier() == HornTier.COLOSSAL) quietestColossal = Math.min(quietestColossal, gain);
                else loudestOther = Math.max(loudestOther, gain);
            }
            if (blocks <= 8) assertEquals(1f, quietestColossal, 0.001f, blocks + " blocks");
            assertTrue(quietestColossal > loudestOther * 1.35f, blocks + " blocks: " + quietestColossal + " vs " + loudestOther);
        }

        // lowering the cap still protects the ears
        ConfigTestSupport.setClient("sound.gainHardCap", 0.425);
        assertEquals(0.5f, gainAt(HornDefinitions.SHIP_FOGHORN, 0.5), 0.001f);
    }

    @Test
    @DisplayName("CLI-02: Crossfade fade-in/out math and handheld Bulb Horn tail preservation")
    void cli02CrossfadeAndBulbTail() {
        HornSoundInstance inst = new HornSoundInstance(SoundEvents.BELL_BLOCK, SoundSource.BLOCKS,
                new HornSoundInstance.GainSource() {
                    @Override public float gain() { return 1f; }
                    @Override public Vec3 position() { return Vec3.ZERO; }
                }, 1f, false, 3, false);
        inst.resolve(client.soundManager());
        assertEquals(0f, inst.getVolume(), 0.001f);
        inst.tick(); // 1/3
        assertEquals((float) Math.sin(0.5 * Math.PI / 3.0), inst.getVolume(), 0.001f);
        inst.tick(); // 2/3
        inst.tick(); // 3/3 -> 1.0
        assertEquals(1f, inst.getVolume(), 0.001f);

        inst.fadeOut(3);
        inst.tick(); // 1/3
        inst.tick(); // 2/3
        inst.tick(); // 3/3 -> 0
        assertEquals(0f, inst.getVolume(), 0.001f);
        assertFalse(inst.isStopped());
        inst.tick(); // 4th tick stops
        assertTrue(inst.isStopped());

        // Handheld Bulb Horn re-trigger lets previous voice finish without stop()
        HornSource bulbHand = HornSource.handheld(10, InteractionHand.MAIN_HAND);
        ClientHornManager.onStart(new HornStartPayload(bulbHand, HornDefinitions.BULB_HORN.id(),
                Vec3.ZERO, HornTuning.DEFAULT.encode(), 1f, HornPhase.ONESHOT, 0, 28f, 0.85f, false));
        SoundInstance first = client.playedSounds().get(0);
        ClientHornManager.onStart(new HornStartPayload(bulbHand, HornDefinitions.BULB_HORN.id(),
                Vec3.ZERO, HornTuning.DEFAULT.encode(), 1f, HornPhase.ONESHOT, 0, 28f, 0.85f, false));
        assertFalse(client.stoppedSounds().contains(first));
    }

    @Test
    @DisplayName("CLI-03 (R2): 2x2 submerged/dry matrix for Submarine Klaxon vs Scooter, plus moving-source parity")
    void cli03SubmergedMufflingMatrixAndMovingParity() {
        BlockPos subPos = new BlockPos(2, 64, 2);
        BlockPos scooterPos = new BlockPos(4, 64, 2);
        HornSource subSrc = HornSource.block(subPos);
        HornSource scooterSrc = HornSource.block(scooterPos);

        // 1. Submerged source + dry camera -> muffled variant for Submarine, 0.45x gain for Scooter
        client.setBlock(subPos, ModBlocks.get(HornDefinitions.SUBMARINE_KLAXON).defaultBlockState().setValue(HornBlock.WATERLOGGED, true));
        client.setBlock(scooterPos, ModBlocks.get(HornDefinitions.SCOOTER_BEEP).defaultBlockState().setValue(HornBlock.WATERLOGGED, true));
        client.setCameraPos(new Vec3(10, 64, 2));
        client.setCameraFluid(FogType.NONE);

        ClientHornManager.onStart(new HornStartPayload(subSrc, HornDefinitions.SUBMARINE_KLAXON.id(),
                subPos.getCenter(), HornTuning.DEFAULT.encode(), 1f, HornPhase.SUSTAIN, 0, 320f, 1.0f, false));
        SoundInstance subSound = client.playedSounds().get(client.playedSounds().size() - 1);
        assertTrue(subSound.getLocation().getPath().endsWith("_muffled"));

        ClientHornManager.onStart(new HornStartPayload(scooterSrc, HornDefinitions.SCOOTER_BEEP.id(),
                scooterPos.getCenter(), HornTuning.DEFAULT.encode(), 1f, HornPhase.SUSTAIN, 0, 32f, 0.85f, false));
        client.tickClient();
        float muffledScooterGain = ClientHornManager.stateFor(scooterSrc).audibleGain();

        // 2. Submerged source + water camera -> unmuffled (full gain)
        client.setCameraFluid(FogType.WATER);
        client.tickClient();
        float underwaterScooterGain = ClientHornManager.stateFor(scooterSrc).audibleGain();
        assertTrue(underwaterScooterGain > muffledScooterGain * 1.8f);

        // 3. Dry source + dry camera -> unmuffled normal event for Submarine
        ClientHornManager.clear();
        client.setCameraFluid(FogType.NONE);
        client.setBlock(subPos, ModBlocks.get(HornDefinitions.SUBMARINE_KLAXON).defaultBlockState().setValue(HornBlock.WATERLOGGED, false));
        ClientHornManager.onStart(new HornStartPayload(subSrc, HornDefinitions.SUBMARINE_KLAXON.id(),
                subPos.getCenter(), HornTuning.DEFAULT.encode(), 1f, HornPhase.SUSTAIN, 0, 320f, 1.0f, false));
        SoundInstance drySub = client.playedSounds().get(client.playedSounds().size() - 1);
        assertFalse(drySub.getLocation().getPath().endsWith("_muffled"));

        // 4. R2 parity: custom moving resolver reporting isSubmerged() = true triggers muffled variant
        ResourceLocation movingSubKind = CreateHorns.id("test_moving_sub");
        PositionResolvers.register(movingSubKind, new PositionResolver() {
            @Override public Vec3 resolve(Level l, HornSource s) { return new Vec3(10, 64, 10); }
            @Override public boolean isSubmerged(Level l, HornSource s) { return true; }
        });
        HornSource movingSrc = HornSource.of(movingSubKind, BlockPos.ZERO, 1, null);
        ClientHornManager.onStart(new HornStartPayload(movingSrc, HornDefinitions.SUBMARINE_KLAXON.id(),
                new Vec3(10, 64, 10), HornTuning.DEFAULT.encode(), 1f, HornPhase.SUSTAIN, 0, 320f, 1.0f, false));
        assertTrue(client.playedSounds().get(client.playedSounds().size() - 1).getLocation().getPath().endsWith("_muffled"));
    }

    @Test
    @DisplayName("CLI-04: Max 24 audible instances culls farthest, recovers on camera move/stop, and respects limit 1")
    void cli04InstanceCullingAndRecovery() {
        List<HornSource> sources = new ArrayList<>();
        for (int i = 0; i < 25; i++) {
            HornSource s = HornSource.fixed(UUID.randomUUID());
            sources.add(s);
            ClientHornManager.onStart(new HornStartPayload(s, HornDefinitions.SHIP_FOGHORN.id(),
                    new Vec3(i * 5, 0, 0), HornTuning.DEFAULT.encode(), 1f, HornPhase.SUSTAIN, 0, 384f, 1f, false));
        }
        client.tickClient();
        client.tickClient();
        for (int i = 0; i < 24; i++) assertTrue(ClientHornManager.stateFor(sources.get(i)).audibleGain() > 0f);
        assertEquals(0f, ClientHornManager.stateFor(sources.get(24)).audibleGain());

        // Move camera near source 24 -> source 24 recovers, source 0 gets culled
        client.setCameraPos(new Vec3(24 * 5, 0, 0));
        client.tickClient();
        client.tickClient();
        assertTrue(ClientHornManager.stateFor(sources.get(24)).audibleGain() > 0f);
        assertEquals(0f, ClientHornManager.stateFor(sources.get(0)).audibleGain());

        // Limit 1 keeps only the closest voice
        ConfigTestSupport.setClient("sound.maxInstances", 1);
        client.tickClient();
        client.tickClient();
        assertTrue(ClientHornManager.stateFor(sources.get(24)).audibleGain() > 0f);
        assertEquals(0f, ClientHornManager.stateFor(sources.get(23)).audibleGain());
    }

    @Test
    @DisplayName("CLI-06: Voices over the limit hold no channel, follow their phases and rejoin without restarting old clips")
    void cli06VoicesOverLimitUseNoChannel() {
        ConfigTestSupport.setClient("sound.maxInstances", 4);
        List<HornSource> sources = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            HornSource s = HornSource.fixed(UUID.randomUUID());
            sources.add(s);
            // farthest first, so the closest ones arrive with every slot already taken
            ClientHornManager.onStart(new HornStartPayload(s, HornDefinitions.SHIP_FOGHORN.id(),
                    new Vec3((20 - i) * 10, 0, 0), HornTuning.DEFAULT.encode(), 1f, HornPhase.ATTACK, 0, 384f, 1f, false));
        }
        assertEquals(4, client.activeSounds().size());
        client.advance(6);
        assertEquals(4, client.activeSounds().size());
        for (int i = 0; i < 20; i++) {
            assertEquals(i >= 16, ClientHornManager.stateFor(sources.get(i)).audibleGain() > 0f, "voice " + i);
            assertEquals(HornPhase.ATTACK, ClientHornManager.stateFor(sources.get(i)).phase());
        }
        // The closest ones took over within the tick, so they still played their start clip
        assertTrue(client.activeSounds().stream().allMatch(s -> s.getLocation().getPath().contains("start")));

        // A voice regaining its slot mid-attack stays quiet until the loop instead of starting the clip late
        client.setCameraPos(new Vec3(200, 0, 0));
        client.advance(1);
        int played = client.playedSounds().size();
        client.advance(4);
        assertEquals(played, client.playedSounds().size());
        assertEquals(0, client.activeSounds().size());
        client.advance(20);
        assertEquals(HornPhase.SUSTAIN, ClientHornManager.stateFor(sources.get(0)).phase());
        assertEquals(4, client.activeSounds().size());
        assertTrue(client.activeSounds().stream().allMatch(s -> s.getLocation().getPath().contains("loop")));

        // Release while silent plays no tail and leaves nothing behind
        sources.forEach(s -> ClientHornManager.onPhase(new HornPhasePayload(s, HornPhase.RELEASE)));
        client.advance(5);
        assertEquals(4, client.activeSounds().size());
        sources.forEach(s -> ClientHornManager.onStop(new HornStopPayload(s)));
        client.advance(10);
        assertEquals(0, client.activeSounds().size());
        sources.forEach(s -> assertNull(ClientHornManager.stateFor(s)));
    }

    @Test
    @DisplayName("CLI-09: The next clips are read while the one before them plays, once for every voice of a chord")
    void cli09NextClipsArePreloaded() throws ReflectiveOperationException {
        var engine = mock(SoundEngine.class);
        var buffers = mock(SoundBufferLibrary.class);
        set(SoundManager.class, client.soundManager(), "soundEngine", engine);
        set(SoundEngine.class, engine, "soundBuffers", buffers);
        var asked = new ArrayList<String>();
        var clips = client.soundManager().getSoundEvent(null);
        when(client.soundManager().getSoundEvent(any())).thenAnswer(inv -> {
            asked.add(inv.<ResourceLocation>getArgument(0).getPath());
            return clips;
        });
        HornDefinition siren = HornDefinitions.JERICHO_SIREN;
        int chord = new HornTuning(HornTuning.Mood.HAPPY, 12, BlastStyle.NORMAL).encode();
        HornSource source = HornSource.fixed(UUID.randomUUID());

        // nothing to load into before the sound engine is up
        ClientHornManager.onStart(new HornStartPayload(source, siren.id(), Vec3.ZERO, chord, 1f, HornPhase.ATTACK, 0, 192f, 1f, false));
        verify(buffers, never()).getCompleteBuffer(any());
        ClientHornManager.clear();

        engine.loaded = true;
        asked.clear();
        ClientHornManager.onStart(new HornStartPayload(source, siren.id(), Vec3.ZERO, chord, 1f, HornPhase.ATTACK, 0, 192f, 1f, false));
        int[] notes = HornTuning.decode(chord).notes();
        for (String part : new String[] {"loop", "end"}) {
            for (int note : notes) assertTrue(asked.contains("horn.jericho_siren." + note + "." + part), part + " of note " + note + " in " + asked);
        }
        verify(buffers, times(2 * notes.length)).getCompleteBuffer(any());
        assertTrue(client.playedSounds().stream().allMatch(s -> s.getLocation().getPath().endsWith(".start")));
    }

    private static void set(Class<?> type, Object target, String name, Object value) throws ReflectiveOperationException {
        var field = type.getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }

    @Test
    @DisplayName("CLI-07: Voices at nearly the same distance do not trade slots every tick")
    void cli07SlotHysteresis() {
        ConfigTestSupport.setClient("sound.maxInstances", 1);
        for (int i = 0; i < 2; i++) {
            ClientHornManager.onStart(new HornStartPayload(HornSource.fixed(UUID.randomUUID()), HornDefinitions.SHIP_FOGHORN.id(),
                    new Vec3(i * 100, 0, 0), HornTuning.DEFAULT.encode(), 1f, HornPhase.SUSTAIN, 0, 384f, 1f, false));
        }
        for (int t = 0; t < 40; t++) {
            client.setCameraPos(new Vec3(t % 2 == 0 ? 49 : 51, 0, 0));
            client.tickClient();
        }
        assertEquals(1, client.playedSounds().size());
    }

    @Test
    @DisplayName("CLI-05: Failed loop retries after 20 ticks, stops retrying on HornStop, and clear() silences all")
    void cli05FailedLoopRetryAndClear() {
        HornSource src = HornSource.fixed(UUID.randomUUID());
        client.setFailNextPlay(true);
        ClientHornManager.onStart(new HornStartPayload(src, HornDefinitions.SCOOTER_BEEP.id(),
                Vec3.ZERO, HornTuning.DEFAULT.encode(), 1f, HornPhase.SUSTAIN, 0, 32f, 0.85f, false));
        assertEquals(1, client.playedSounds().size());
        assertFalse(client.activeSounds().contains(client.playedSounds().get(0)));

        // Retries at elapsed % 20 == 19
        client.advance(19);
        assertEquals(2, client.playedSounds().size());

        // Stop prevents further retries and clear() stops everything immediately
        ClientHornManager.onStop(new HornStopPayload(src));
        client.advance(5);
        assertNull(ClientHornManager.stateFor(src));
        ClientHornManager.onStart(new HornStartPayload(src, HornDefinitions.SCOOTER_BEEP.id(),
                Vec3.ZERO, HornTuning.DEFAULT.encode(), 1f, HornPhase.SUSTAIN, 0, 32f, 0.85f, false));
        SoundInstance active = client.playedSounds().get(client.playedSounds().size() - 1);
        ClientHornManager.clear();
        assertTrue(client.stoppedSounds().contains(active));
    }

    static List<HornDefinition> allHorns() {
        return List.copyOf(HornRegistry.all());
    }

    @ParameterizedTest
    @MethodSource("allHorns")
    @DisplayName("VIS-01: Every horn animator has valid hierarchy, emitters, finite matrices across phases, and settles to rest")
    void vis01AllHornAnimators(HornDefinition def) {
        HornAnimator anim = HornAnimators.create(def);
        assertNotNull(anim, def.name());
        assertFalse(anim.parts().isEmpty(), def.name() + " parts");
        assertFalse(anim.emitters().isEmpty(), def.name() + " emitters");

        EnvelopeProgress env = new EnvelopeProgress();
        env.phase = def.audioMode() == com.radaeli.create_horns.api.AudioMode.ONESHOT ? HornPhase.ONESHOT : HornPhase.ATTACK;
        env.phaseStart = 10;
        env.envelope = 1f;
        env.progress = 0.5f;
        env.seconds = 0.5f;

        for (int t = 0; t < 5; t++) {
            anim.tick(env);
            for (float pt : new float[]{0f, 0.5f, 1f}) {
                Matrix4f[] mats = anim.pose(env, pt);
                assertEquals(anim.parts().size(), mats.length);
                for (Matrix4f m : mats) {
                    assertTrue(m.isFinite(), def.name() + " non-finite matrix");
                }
            }
        }
        if (anim instanceof SubmarineKlaxonAnimator sub) {
            assertTrue(sub.hasEmissiveParts());
            assertTrue(sub.isPartEmissive(SubmarineKlaxonAnimator.LAMP));
        }

        // Return to IDLE and settle
        env.phase = HornPhase.IDLE;
        env.envelope = 0f;
        env.progress = 0f;
        for (int t = 0; t < 200; t++) anim.tick(env);
        assertTrue(anim.isAtRest(), def.name() + " did not settle to rest");
    }

    @Test
    @DisplayName("VIS-02 & VIS-03: Partial helpers, rotated emitters, underwater submarine bubbles, and density 0")
    void vis02And03PartialsAndParticles() {
        LargeHornBlock foghorn = (LargeHornBlock) ModBlocks.get(HornDefinitions.SHIP_FOGHORN);
        assertTrue(HornPartials.drawsParts(foghorn.defaultBlockState().setValue(LargeHornBlock.PART, HornPart.BACK)));
        assertFalse(HornPartials.drawsParts(foghorn.defaultBlockState().setValue(LargeHornBlock.PART, HornPart.FRONT)));
        for (Direction d : Direction.values()) {
            assertTrue(HornPartials.facing(ModBlocks.get(HornDefinitions.SCOOTER_BEEP).defaultBlockState()
                    .setValue(HornBlock.FACING, d), new Matrix4f()).isFinite());
        }

        // Underwater submarine emits BUBBLE particles
        BlockPos subPos = new BlockPos(2, 64, 2);
        client.setBlock(subPos, ModBlocks.get(HornDefinitions.SUBMARINE_KLAXON).defaultBlockState().setValue(HornBlock.WATERLOGGED, true));
        HornParticles.emit(client.level(), HornDefinitions.SUBMARINE_KLAXON, HornSource.block(subPos),
                subPos.getCenter(), HornPhase.ATTACK, 0, true, 1f, 4.0);
        assertTrue(client.particles().stream().anyMatch(p -> p.type() == ParticleTypes.BUBBLE));

        // Particle density 0 emits nothing
        client.particles().clear();
        ConfigTestSupport.setClient("effects.particleDensity", 0.0);
        HornParticles.emit(client.level(), HornDefinitions.SUBMARINE_KLAXON, HornSource.block(subPos),
                subPos.getCenter(), HornPhase.ATTACK, 0, true, 1f, 4.0);
        assertTrue(client.particles().isEmpty());
    }

    @Test
    @DisplayName("VIS-04: Camera shake only on Tier 4 without the Jericho Siren, quadratic falloff (0/5/10 blocks), max of multiple, and pause/config")
    void vis04CameraShake() {
        HornSource t3 = HornSource.fixed(UUID.randomUUID());
        ClientHornManager.onStart(new HornStartPayload(t3, HornDefinitions.TRUCK_AIRHORN.id(),
                Vec3.ZERO, HornTuning.DEFAULT.encode(), 1f, HornPhase.SUSTAIN, 0, 160f, 1f, false));
        client.tickClient();
        assertEquals(0f, ClientTickBridge.shakeStrength(client.level().getGameTime()));

        ClientHornManager.onStart(new HornStartPayload(HornSource.fixed(UUID.randomUUID()), HornDefinitions.JERICHO_SIREN.id(),
                Vec3.ZERO, HornTuning.DEFAULT.encode(), 1f, HornPhase.SUSTAIN, 0, 448f, 1f, false));
        client.setCameraPos(Vec3.ZERO);
        client.tickClient();
        assertEquals(0f, ClientTickBridge.shakeStrength(client.level().getGameTime()));

        HornSource t4a = HornSource.fixed(UUID.randomUUID());
        ClientHornManager.onStart(new HornStartPayload(t4a, HornDefinitions.SHIP_FOGHORN.id(),
                Vec3.ZERO, HornTuning.DEFAULT.encode(), 1f, HornPhase.SUSTAIN, 0, 384f, 1f, false));
        client.setCameraPos(Vec3.ZERO);
        client.tickClient();
        assertEquals(1.0f, ClientTickBridge.shakeStrength(client.level().getGameTime()), 0.001f);

        client.setCameraPos(new Vec3(5, 0, 0));
        client.tickClient();
        assertEquals(0.25f, ClientTickBridge.shakeStrength(client.level().getGameTime()), 0.001f);

        client.setCameraPos(new Vec3(10, 0, 0));
        client.tickClient();
        assertEquals(0.0f, ClientTickBridge.shakeStrength(client.level().getGameTime()), 0.001f);

        // Multiple Tier-4 sources take max
        HornSource t4b = HornSource.fixed(UUID.randomUUID());
        ClientHornManager.onStart(new HornStartPayload(t4b, HornDefinitions.AIRSHIP_TYFON.id(),
                new Vec3(10, 0, 0), HornTuning.DEFAULT.encode(), 1f, HornPhase.SUSTAIN, 0, 448f, 1f, false));
        client.tickClient();
        assertEquals(1.0f, ClientTickBridge.shakeStrength(client.level().getGameTime()), 0.001f);

        // Config off or paused leaves camera angles untouched
        assertNotEquals(CameraShake.Angles.NONE, ClientTickBridge.cameraShake());
        ConfigTestSupport.setClient("effects.cameraShake", false);
        assertEquals(CameraShake.Angles.NONE, ClientTickBridge.cameraShake());

        ConfigTestSupport.setClient("effects.cameraShake", true);
        client.setPaused(true);
        assertEquals(CameraShake.Angles.NONE, ClientTickBridge.cameraShake());
    }
}
