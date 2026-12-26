package com.radaeli.create_horns.tuning;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueSettingsBehaviour.ValueSettings;

import com.radaeli.create_horns.api.AudioMode;
import com.radaeli.create_horns.api.HornDefinition;
import com.radaeli.create_horns.api.HornMultiblock;
import com.radaeli.create_horns.api.HornPhase;
import com.radaeli.create_horns.api.HornRegistry;
import com.radaeli.create_horns.api.HornSource;
import com.radaeli.create_horns.api.HornTier;
import com.radaeli.create_horns.api.HornTrigger;
import com.radaeli.create_horns.api.HornsApi;
import com.radaeli.create_horns.compat.create.ContraptionHorns;
import com.radaeli.create_horns.content.HornBlockEntity;
import com.radaeli.create_horns.content.LargeHornBlock;
import com.radaeli.create_horns.network.HornStartPayload;
import com.radaeli.create_horns.registry.HornDefinitions;
import com.radaeli.create_horns.registry.ModBlocks;
import com.radaeli.create_horns.testutil.ConfigTestSupport;
import com.radaeli.create_horns.testutil.HornSwap;
import com.radaeli.create_horns.testutil.PacketCapture;
import com.radaeli.create_horns.testutil.TestWorldHarness;
import com.radaeli.create_horns.tuning.HornSetting.Part;
import com.radaeli.create_horns.tuning.HornTuning.Mood;

import static org.junit.jupiter.api.Assertions.*;

/** Tuning of the horns: values, settings and server timing. */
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
    @DisplayName("AFI-01: All 15 horns can be tuned on every part, and have a blast style unless they sound once")
    void everyHornHasTheSettings() {
        assertEquals(15, HornRegistry.all().size());
        for (HornDefinition def : HornRegistry.all()) {
            assertTrue(def.isTunable(), def.name());
            assertEquals(def.tier() == HornTier.COLOSSAL, def.isOverpowering(), def.name());
            HornBlockEntity be = place(def);
            List<HornBlockEntity> parts = new ArrayList<>(List.of(be));
            if (def.multiblock() == HornMultiblock.TWO_BLOCK) {
                BlockPos front = POS.relative(be.getBlockState().getValue(LargeHornBlock.FACING));
                parts.add((HornBlockEntity) world.level().getBlockEntity(front));
            }
            for (HornBlockEntity part : parts) {
                HornSetting note = BlockEntityBehaviour.get(part, Part.NOTE.type());
                HornSetting blast = BlockEntityBehaviour.get(part, Part.STYLE.type());
                assertFalse(note.isActive(), "Create would draw a panel on the horn and take the click");
                assertEquals(def.audioMode() != AudioMode.ONESHOT, blast != null, def.name());
                for (Mood mood : Mood.values()) for (BlastStyle style : BlastStyle.values()) {
                    HornTuning tuning = new HornTuning(mood, 5, style);
                    note.setValueSettings(player, Part.NOTE.of(tuning), false);
                    if (blast != null) blast.setValueSettings(player, Part.STYLE.of(tuning), false);
                    assertEquals(blast == null ? tuning.with(BlastStyle.NORMAL) : tuning, be.tuning(), def.name());
                    assertEquals(Part.NOTE.of(tuning), note.getValueSettings());
                }
            }
            HornsApi.stop(world.level(), SOURCE);
        }
        assertTrue(HornSwap.placeUntuned(world, POS).getAllBehaviours().isEmpty());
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
            HornTuning wind = tuning.with(HornMode.WIND);
            assertEquals(wind, HornTuning.decode(HornTuning.withSignal(wind.encode(), 15)));
            for (HornTuning swapped : List.of(tuning.withSignalEngages(true), wind.withSignalEngages(true))) {
                assertEquals(swapped, HornTuning.decode(HornTuning.withSignal(swapped.encode(), 15)));
            }
            for (int voice : tuning.notes()) assertTrue(voice >= 0 && voice <= HornTuning.MAX_NOTE);
        }
        assertEquals(HornTuning.DEFAULT, HornTuning.decode(-1));
        assertEquals(HornTuning.DEFAULT, HornTuning.decode(9999));
        // the bugle's recording is a B flat in the octave above middle C
        assertEquals("A#4", HornTuning.DEFAULT.scientificName(HornDefinitions.BRASS_BUGLE.rootKey()));
    }

    @Test
    @DisplayName("The tuning is saved, synced, sent when it sounds and carried by contraptions")
    void tuningIsCarried() {
        HornDefinition def = HornDefinitions.DIESEL_TRAIN_HORN;
        HornBlockEntity be = place(def);
        HornTuning tuning = new HornTuning(Mood.TRAIN, 17, BlastStyle.EXPRESSIVE);
        assertTrue(be.setTuning(tuning));
        assertFalse(be.setTuning(tuning));

        CompoundTag saved = be.saveWithoutMetadata(RegistryAccess.EMPTY);
        HornBlockEntity loaded = new HornBlockEntity(POS, be.getBlockState());
        loaded.loadWithComponents(saved, RegistryAccess.EMPTY);
        assertEquals(tuning.encode(), loaded.noteIndex());
        assertEquals(tuning.encode(), be.getUpdateTag(RegistryAccess.EMPTY).getInt("Tuning"));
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
        HornDefinition def = HornDefinitions.BRASS_BUGLE;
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
    @DisplayName("Redstone holds a horn until it ends, even during the attack, and Short toots once")
    void redstoneFollowsTheStyle() {
        HornDefinition def = HornDefinitions.BRASS_BUGLE;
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
    @DisplayName("AFI-03: The server leaves a horn alone when it is clicked with the Wrench")
    void wrenchKeepsTheTuning() {
        HornBlockEntity be = place(HornDefinitions.KLAXON_HORN);
        be.useWrench();
        assertEquals(HornTuning.DEFAULT, be.tuning());
        assertFalse(HornsApi.isActive(world.level(), SOURCE));
    }

    @Test
    @DisplayName("AFI-03: The Clipboard copies a tuning, and the blast style only between horns that have one")
    void clipboard() {
        HornTuning tuning = new HornTuning(Mood.DARK, 20, BlastStyle.EXPRESSIVE);
        CompoundTag copied = new CompoundTag();
        HornBlockEntity from = place(HornDefinitions.DIESEL_TRAIN_HORN);
        from.setTuning(tuning);
        for (BlockEntityBehaviour behaviour : from.getAllBehaviours()) {
            HornSetting setting = (HornSetting) behaviour;
            CompoundTag tag = new CompoundTag();
            assertTrue(setting.writeToClipboard(RegistryAccess.EMPTY, tag, Direction.UP));
            copied.put(setting.getClipboardKey(), tag);
        }
        assertEquals(2, copied.size());

        for (HornDefinition def : List.of(HornDefinitions.KLAXON_HORN, HornDefinitions.BIKE_BELL)) {
            HornBlockEntity to = place(def);
            for (BlockEntityBehaviour behaviour : to.getAllBehaviours()) {
                HornSetting setting = (HornSetting) behaviour;
                assertTrue(setting.readFromClipboard(RegistryAccess.EMPTY, copied.getCompound(setting.getClipboardKey()), player, Direction.UP, false));
            }
            assertEquals(def.audioMode() == AudioMode.ONESHOT ? tuning.with(BlastStyle.NORMAL) : tuning, to.tuning(), def.name());
        }
    }

    @Test
    @DisplayName("AFI-03: Settings out of range are clamped")
    void settingsOutOfRange() {
        HornBlockEntity be = place(HornDefinitions.KLAXON_HORN);
        HornSetting note = BlockEntityBehaviour.get(be, Part.NOTE.type());
        HornSetting blast = BlockEntityBehaviour.get(be, Part.STYLE.type());
        note.setValueSettings(player, new ValueSettings(99, 9999), false);
        blast.setValueSettings(player, new ValueSettings(0, 99), false);
        assertEquals(new HornTuning(Mood.TRAIN, HornTuning.MAX_NOTE, BlastStyle.NORMAL), be.tuning());
        note.setValueSettings(player, new ValueSettings(-1, -1), false);
        blast.setValueSettings(player, new ValueSettings(5, -1), false);
        assertEquals(new HornTuning(Mood.SINGLE, 0, BlastStyle.NORMAL), be.tuning());
    }

    @Test
    @DisplayName("AFI-01: With no signal, Expressive climbs once from nothing to full in 30 ticks and lets go there")
    void expressiveClimbsOnce() {
        assertEquals(30, BlastStyle.EXPRESSIVE.tapTicks(HornDefinitions.BRASS_BUGLE));
        assertEquals(0, BlastStyle.EXPRESSIVE.freePressure(0));
        for (int age = 1; age <= 30; age++) {
            assertTrue(BlastStyle.EXPRESSIVE.freePressure(age) > BlastStyle.EXPRESSIVE.freePressure(age - 1), "tick " + age);
        }
        for (int age : new int[]{30, 31, 100}) assertEquals(1, BlastStyle.EXPRESSIVE.freePressure(age));
        assertEquals(1, BlastStyle.NORMAL.freePressure(0));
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
