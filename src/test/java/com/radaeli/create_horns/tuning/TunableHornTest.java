package com.radaeli.create_horns.tuning;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import com.radaeli.create_horns.api.AudioMode;
import com.radaeli.create_horns.api.HornDefinition;
import com.radaeli.create_horns.api.HornPhase;
import com.radaeli.create_horns.api.HornRegistry;
import com.radaeli.create_horns.api.HornSource;
import com.radaeli.create_horns.api.HornTier;
import com.radaeli.create_horns.api.HornTrigger;
import com.radaeli.create_horns.api.HornsApi;
import com.radaeli.create_horns.compat.create.ContraptionHorns;
import com.radaeli.create_horns.content.HornBlockEntity;
import com.radaeli.create_horns.network.HornStartPayload;
import com.radaeli.create_horns.registry.HornDefinitions;
import com.radaeli.create_horns.registry.ModBlocks;
import com.radaeli.create_horns.registry.ModItems;
import com.radaeli.create_horns.testutil.ConfigTestSupport;
import com.radaeli.create_horns.testutil.PacketCapture;
import com.radaeli.create_horns.testutil.TestWorldHarness;
import com.radaeli.create_horns.tuning.HornTuning.Mood;

import static org.junit.jupiter.api.Assertions.*;

/** The synthesized {@code new_} horns: registration, tuning values and server timing. */
class TunableHornTest {
    private static final BlockPos POS = new BlockPos(2, 64, 2);
    private static final HornSource SOURCE = HornSource.block(POS);

    private TestWorldHarness world;
    private PacketCapture packets;
    private ServerPlayer player;

    @BeforeEach
    void setup() {
        ConfigTestSupport.loadDefaults();
        world = new TestWorldHarness();
        packets = new PacketCapture();
        player = world.addPlayer(UUID.randomUUID(), new Vec3(0, 64, 0));
    }

    @AfterEach
    void teardown() {
        packets.close();
        TestWorldHarness.resetGlobalState();
        ConfigTestSupport.resetAll();
    }

    private static HornDefinition copyOf(HornDefinition original) {
        return HornRegistry.commandOnly().stream().filter(d -> d.base() == original).findFirst().orElseThrow();
    }

    private HornBlockEntity place(HornDefinition def) {
        return world.placeHorn(POS, ModBlocks.get(def).defaultBlockState());
    }

    /** Ticks from the start of the blast until it lets go. */
    private int ticksUntilRelease() {
        int ticks = 0;
        while (HornsApi.phase(world.level(), SOURCE) != HornPhase.RELEASE) {
            world.tickServer();
            assertTrue(++ticks < 200, "never let go");
        }
        return ticks;
    }

    @Test
    @DisplayName("The first 12 horns and the Jericho Siren have a new_ copy that only a command hands out")
    void copiesStayOutOfTheCatalog() {
        var copied = new ArrayList<>(List.copyOf(HornRegistry.all()).subList(0, 12));
        copied.add(HornDefinitions.JERICHO_SIREN);
        assertEquals(copied, HornRegistry.commandOnly().stream().map(HornDefinition::base).toList());
        var tab = ModItems.hornItems().stream().map(item -> item.getId().getPath()).toList();
        assertEquals(HornRegistry.all().size(), tab.size());
        for (HornDefinition copy : HornRegistry.commandOnly()) {
            assertEquals("new_" + copy.base().name(), copy.name());
            assertSame(copy, HornRegistry.get(copy.id()));
            assertTrue(BuiltInRegistries.ITEM.containsKey(copy.id()));
            assertFalse(tab.contains(copy.name()));
            assertTrue(copy.isTunable());
            assertFalse(copy.base().isTunable());
        }
    }

    @Test
    @DisplayName("Copies get quieter from tier to tier below the colossal ones")
    void volumeFollowsTheTier() {
        for (HornDefinition copy : HornRegistry.commandOnly()) {
            float volume = copy.volume() / copy.base().volume();
            assertEquals(switch (copy.tier()) {
                case LIGHT -> 0.5f;
                case MEDIUM -> 0.6f;
                case HEAVY -> 0.71f;
                case COLOSSAL -> 1f;
            }, volume, 0.001f, copy.name());
            assertEquals(copy.tier() == HornTier.COLOSSAL, copy.isOverpowering(), copy.name());
            assertFalse(copy.base().isOverpowering());
        }
    }

    @Test
    @DisplayName("A tuning survives every form it is stored in")
    void tuningRoundTrips() {
        for (BlastStyle style : BlastStyle.values()) for (Mood mood : Mood.values()) for (int n = 0; n <= HornTuning.MAX_NOTE; n++) {
            HornTuning tuning = new HornTuning(mood, n, style);
            assertEquals(tuning, HornTuning.decode(tuning.encode()));
            int withSignal = HornTuning.withSignal(tuning.encode(), 9);
            assertEquals(tuning, HornTuning.decode(withSignal));
            assertEquals(9, HornTuning.signal(withSignal));
            for (int voice : tuning.notes()) assertTrue(voice >= 0 && voice <= HornTuning.MAX_NOTE);
        }
        assertEquals(HornTuning.DEFAULT, HornTuning.decode(-1));
        assertEquals(HornTuning.DEFAULT, HornTuning.decode(9999));
        // the bugle's recording is a B flat in the octave above middle C
        assertEquals("A#4", HornTuning.DEFAULT.scientificName(copyOf(HornDefinitions.BRASS_BUGLE).rootKey()));
    }

    @Test
    @DisplayName("Panels exist only on the copies, and one-shot copies have no blast style")
    void panelsOnlyOnCopies() {
        for (HornDefinition copy : HornRegistry.commandOnly()) {
            assertTrue(place(copy.base()).getAllBehaviours().isEmpty(), copy.base().name());
            HornBlockEntity be = place(copy);
            assertNotNull(BlockEntityBehaviour.get(be, TuningPanel.TYPE), copy.name());
            assertEquals(copy.audioMode() != AudioMode.ONESHOT, BlockEntityBehaviour.get(be, StylePanel.TYPE) != null, copy.name());
        }
    }

    @Test
    @DisplayName("The tuning is saved, synced, sent when it sounds and carried by contraptions")
    void tuningIsCarried() {
        HornDefinition def = copyOf(HornDefinitions.DIESEL_TRAIN_HORN);
        HornBlockEntity be = place(def);
        HornTuning tuning = new HornTuning(Mood.TRAIN, 17, BlastStyle.EXPRESSIVE);
        assertTrue(be.setTuning(tuning));
        assertFalse(be.setTuning(tuning));

        CompoundTag saved = be.saveWithoutMetadata(RegistryAccess.EMPTY);
        HornBlockEntity loaded = new HornBlockEntity(POS, be.getBlockState());
        loaded.loadWithComponents(saved, RegistryAccess.EMPTY);
        assertEquals(tuning.encode(), loaded.noteIndex());
        assertEquals(tuning.encode(), be.getUpdateTag(RegistryAccess.EMPTY).getInt("Note"));
        assertEquals(tuning.encode(), ContraptionHorns.note(saved, def));
        assertEquals(HornTuning.DEFAULT.encode(), ContraptionHorns.note(null, def));

        be.click(player);
        HornStartPayload start = packets.ofTypeFor(player, HornStartPayload.class).getLast();
        assertEquals(tuning.encode(), start.note());
        assertEquals(1f, start.pitch());

        HornTuning next = HornTuning.decode(def.nextNote(tuning.encode()));
        assertEquals(new HornTuning(Mood.TRAIN, 18, BlastStyle.EXPRESSIVE), next);
    }

    @Test
    @DisplayName("A click lasts as long on every note, and as long as the style says")
    void styleSetsTheLengthOfAClick() {
        HornDefinition def = copyOf(HornDefinitions.BRASS_BUGLE);
        for (BlastStyle style : BlastStyle.values()) {
            List<Integer> lengths = new ArrayList<>();
            for (int note : new int[]{0, 12, 24}) {
                HornBlockEntity be = place(def);
                be.setTuning(new HornTuning(Mood.SINGLE, note, style));
                HornsApi.stop(world.level(), SOURCE);
                HornsApi.start(world.level(), SOURCE, POS.getCenter(), def.id(), be.noteIndex(), HornTrigger.CLICK);
                lengths.add(ticksUntilRelease());
            }
            int expected = style.tapTicks(def);
            assertEquals(List.of(expected, expected, expected), lengths, style.name());
        }
    }

    @Test
    @DisplayName("Redstone holds a copy until it ends, even during the attack, and Short toots once")
    void redstoneFollowsTheStyle() {
        HornDefinition def = copyOf(HornDefinitions.BRASS_BUGLE);
        HornBlockEntity be = place(def);
        be.updateRedstone(true);
        world.advance(HornBlockEntity.PULSE_THRESHOLD_TICKS + 1);
        assertEquals(HornPhase.ATTACK, HornsApi.phase(world.level(), SOURCE));
        be.updateRedstone(false);
        world.tickServer();
        assertEquals(HornPhase.RELEASE, HornsApi.phase(world.level(), SOURCE));

        HornsApi.stop(world.level(), SOURCE);
        be.updateRedstone(true);
        world.advance(100);
        assertEquals(HornPhase.SUSTAIN, HornsApi.phase(world.level(), SOURCE));
        be.setTuning(be.tuning().with(BlastStyle.SHORT)); // retuning while held lets go
        assertFalse(HornsApi.isHeld(world.level(), SOURCE));
        be.updateRedstone(false);

        HornsApi.stop(world.level(), SOURCE);
        be.updateRedstone(true);
        assertEquals(BlastStyle.SHORT.tapTicks(def), ticksUntilRelease());
    }

    @Test
    @DisplayName("The Wrench sounds a copy without changing its tuning, and still steps the notes of the others")
    void wrenchKeepsTheTuning() {
        HornBlockEntity copy = place(copyOf(HornDefinitions.KLAXON_HORN));
        copy.cycleNote(player);
        assertEquals(HornTuning.DEFAULT, copy.tuning());
        assertTrue(HornsApi.isActive(world.level(), SOURCE));
        HornsApi.stop(world.level(), SOURCE);

        HornBlockEntity original = place(HornDefinitions.KLAXON_HORN);
        int before = original.noteIndex();
        original.cycleNote(player);
        assertEquals((before + 1) % HornDefinitions.KLAXON_HORN.notes().size(), original.noteIndex());
    }

    @Test
    @DisplayName("Pressure changes volume and pitch only in Expressive")
    void pressure() {
        for (BlastStyle style : BlastStyle.values()) {
            assertEquals(1, style.gain(1), 1e-6);
            assertEquals(1, style.bend(1), 1e-6);
            assertEquals(style == BlastStyle.EXPRESSIVE, style.gain(0.2f) < 0.5f);
            assertEquals(style == BlastStyle.EXPRESSIVE, style.bend(0.2f) < 0.98f);
            assertEquals(style == BlastStyle.EXPRESSIVE ? 0.2f : 1, style.power(0.2f));
        }
    }
}
