package com.radaeli.create_horns.prototype;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.google.gson.JsonParser;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueBoxTransform;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueSettingsBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueSettingsBehaviour.ValueSettings;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.world.phys.BlockHitResult;

import com.radaeli.create_horns.showcase.tuning.BellTuning;
import com.radaeli.create_horns.showcase.tuning.BellTuning.Mood;
import com.radaeli.create_horns.showcase.tuning.BlastLength;
import com.radaeli.create_horns.showcase.tuning.LengthPanel;
import com.radaeli.create_horns.showcase.tuning.TuningBell;
import com.radaeli.create_horns.showcase.tuning.TuningBellBlockEntity;
import com.radaeli.create_horns.showcase.tuning.TuningPanel;
import com.radaeli.create_horns.testutil.TestWorldHarness;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TuningBellTest {
    private static final int STEP = TuningPanel.VALUES_PER_NOTE;
    private static final BlockPos POS = new BlockPos(3, 64, 3);
    private TestWorldHarness world;
    private TuningBellBlockEntity bell;
    private TuningPanel tuning;
    private LengthPanel length;

    @BeforeEach
    void setUp() {
        world = new TestWorldHarness();
        when(world.level().getChunkSource()).thenReturn(mock(ServerChunkCache.class)); // block entity sync
        bell = newBell();
        tuning = bell.getBehaviour(TuningPanel.TYPE);
        length = bell.getBehaviour(LengthPanel.TYPE);
    }

    @AfterEach
    void tearDown() {
        TestWorldHarness.resetGlobalState();
    }

    private TuningBellBlockEntity newBell() {
        TuningBellBlockEntity be = new TuningBellBlockEntity(POS, TuningBell.BLOCK.get().defaultBlockState());
        be.setLevel(world.level());
        return be;
    }

    @Test
    @DisplayName("PRO-01: Every mood and note round-trips in a block event byte and stays in the engine's pitch range")
    void pro01Tunings() {
        Set<Integer> codes = new HashSet<>();
        for (int row = 0; row < Mood.values().length; row++) {
            for (int note = 0; note <= BellTuning.MAX_NOTE; note++) {
                BellTuning t = BellTuning.of(row, note);
                assertEquals(t, BellTuning.decode(t.encode()));
                assertTrue(t.encode() <= 255 && codes.add(t.encode()));
                for (float pitch : t.pitches()) assertTrue(pitch >= 0.5f && pitch <= 2f, t.toString());
            }
        }
        assertArrayEquals(new float[]{BellTuning.TUNING_FIX}, BellTuning.DEFAULT.pitches());
        assertEquals("A#", BellTuning.DEFAULT.noteName());
        assertEquals("A#3", BellTuning.of(0, 0).scientificName());
        assertEquals("B3", BellTuning.of(0, 1).scientificName());
        assertEquals("C4", BellTuning.of(0, 2).scientificName());
        assertEquals("A#4", BellTuning.DEFAULT.scientificName());
        assertEquals("A#5", BellTuning.of(0, 24).scientificName());
        assertEquals("+3", BellTuning.of(0, 15).steps());
        assertEquals("-12", BellTuning.of(0, 0).steps());

        // Happy and dark differ in the middle voice only
        float[] happy = BellTuning.of(Mood.HAPPY.ordinal(), 12).pitches();
        float[] dark = BellTuning.of(Mood.DARK.ordinal(), 12).pitches();
        assertEquals(Math.pow(2, 4 / 12.0), happy[1] / happy[0], 1e-4);
        assertEquals(Math.pow(2, 3 / 12.0), dark[1] / dark[0], 1e-4);
        assertEquals(happy[2], dark[2]);
    }

    @Test
    @DisplayName("PRO-02: Both panels are separate wrench-only settings, on the sides and on the top")
    void pro02Panels() {
        assertNotEquals(tuning.netId(), length.netId());
        assertNotEquals(tuning.getClipboardKey(), length.getClipboardKey());
        for (ValueSettingsBehaviour panel : List.of(tuning, length)) assertTrue(panel.onlyVisibleWithWrench());

        var board = tuning.createBoard(null, null);
        assertEquals(Mood.values().length, board.rows().size());
        assertEquals(BellTuning.MAX_NOTE * STEP, board.maxValue());
        assertTrue(board.maxValue() <= 128, "Create halves the track scale past 128");
        assertEquals("C# (+3)", board.formatter().format(new ValueSettings(0, 15 * STEP)).getString());

        var sides = (ValueBoxTransform.Sided) tuning.getSlotPositioning();
        var top = (ValueBoxTransform.Sided) length.getSlotPositioning();
        for (Direction side : Direction.values()) {
            sides.fromSide(side);
            top.fromSide(side);
            var face = POS.getCenter().add(side.getStepX() * 0.3125, side.getStepY() * 0.3125, side.getStepZ() * 0.3125);
            assertEquals(side.getAxis().isHorizontal(), tuning.testHit(face), side + " tuning");
            assertEquals(side == Direction.UP, length.testHit(face), side + " length");
        }
    }

    @Test
    @DisplayName("PRO-03: Choosing a cell updates the bell; out-of-range packets are clamped")
    void pro03Choose() {
        assertEquals(BellTuning.DEFAULT, bell.tuning());
        assertEquals(BlastLength.NORMAL, bell.length());

        tuning.setValueSettings(null, new ValueSettings(Mood.TRAIN.ordinal(), 15 * STEP), false);
        assertEquals(new BellTuning(Mood.TRAIN, 15), bell.tuning());
        assertEquals(new ValueSettings(Mood.TRAIN.ordinal(), 15 * STEP), tuning.getValueSettings());
        assertEquals(BlastLength.NORMAL, bell.length());

        length.setValueSettings(null, new ValueSettings(0, BlastLength.SHORT.ordinal()), false);
        assertEquals(BlastLength.SHORT, bell.length());
        assertEquals(new BellTuning(Mood.TRAIN, 15), bell.tuning());

        tuning.setValueSettings(null, new ValueSettings(99, 9999), false);
        assertEquals(new BellTuning(Mood.TRAIN, BellTuning.MAX_NOTE), bell.tuning());
        tuning.setValueSettings(null, new ValueSettings(-1, -1), false);
        assertEquals(new BellTuning(Mood.SINGLE, 0), bell.tuning());
        length.setValueSettings(null, new ValueSettings(0, 99), false);
        assertEquals(BlastLength.EXPRESSIVE, bell.length());
    }

    @Test
    @DisplayName("PRO-04: Both settings survive a save, and missing or invalid data falls back safely")
    void pro04Persistence() {
        tuning.setValueSettings(null, new ValueSettings(Mood.DARK.ordinal(), 7 * STEP), false);
        length.setValueSettings(null, new ValueSettings(0, BlastLength.SHORT.ordinal()), false);
        CompoundTag saved = bell.saveWithoutMetadata(RegistryAccess.EMPTY);

        TuningBellBlockEntity loaded = newBell();
        loaded.loadWithComponents(saved, RegistryAccess.EMPTY);
        assertEquals(new BellTuning(Mood.DARK, 7), loaded.tuning());
        assertEquals(BlastLength.SHORT, loaded.length());

        loaded.loadWithComponents(new CompoundTag(), RegistryAccess.EMPTY);
        assertEquals(BellTuning.DEFAULT, loaded.tuning());
        assertEquals(BlastLength.NORMAL, loaded.length());

        CompoundTag broken = new CompoundTag();
        broken.putInt("Tuning", 9999);
        broken.putInt("Length", -4);
        loaded.loadWithComponents(broken, RegistryAccess.EMPTY);
        assertEquals(Mood.TRAIN, loaded.tuning().mood());
        assertEquals(BlastLength.NORMAL, loaded.length());
    }

    @Test
    @DisplayName("PRO-06: Every panel text is translated in English and Portuguese")
    void pro06Translations() throws Exception {
        List<String> keys = new ArrayList<>(List.of(TuningBell.BLOCK.get().getDescriptionId(),
                "create_horns_showcase.panel.tuning", "create_horns_showcase.panel.length",
                "create_horns_showcase.panel.tuning.advanced", "create_horns_showcase.goggles.signal",
                "create_horns_showcase.configuration.advancedTuningPanel",
                "create_horns_showcase.goggles.tuning", "create_horns_showcase.goggles.length"));
        for (Mood mood : Mood.values()) keys.addAll(List.of(mood.translationKey(false), mood.translationKey(true)));
        for (BlastLength option : BlastLength.values()) {
            // The key the panel really shows, after Create's own formatting
            var shown = length.createBoard(null, null).formatter().format(new ValueSettings(0, option.ordinal()));
            keys.add(((TranslatableContents) shown.getContents()).getKey());
        }
        keys.add(TuningBell.SYNTH_BLOCK.get().getDescriptionId());
        for (String key : List.of("start", "end", "unknown_horn", "recorded", "synthesized", "status", "part.notes", "part.chords",
                "part.timing", "step.note", "step.chord", "step.tap", "step.taps", "step.low_tap", "step.long", "step.swell")) {
            keys.add("create_horns_showcase.bells." + key);
        }
        for (String lang : List.of("en_us", "pt_br")) {
            try (var in = TuningBell.class.getResourceAsStream("/assets/create_horns_showcase/lang/" + lang + ".json")) {
                var json = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
                for (String key : keys) assertTrue(json.has(key), lang + " misses " + key);
            }
        }
    }

    @Test
    @DisplayName("PRO-05: A click and a quick wrench click ring the bell with its settings; choosing does not")
    void pro05Ring() {
        tuning.setValueSettings(null, new ValueSettings(Mood.HAPPY.ordinal(), 14 * STEP), false);
        length.setValueSettings(null, new ValueSettings(0, BlastLength.SHORT.ordinal()), false);
        verify(world.level(), never()).blockEvent(any(), any(), anyInt(), anyInt());

        bell.ring();
        tuning.onShortInteract(null, null, Direction.NORTH, new BlockHitResult(POS.getCenter(), Direction.NORTH, POS, false));
        length.onShortInteract(null, null, Direction.UP, new BlockHitResult(POS.getCenter(), Direction.UP, POS, false));
        verify(world.level(), times(3)).blockEvent(POS, TuningBell.BLOCK.get(),
                BlastLength.SHORT.ordinal(), new BellTuning(Mood.HAPPY, 14).encode());
    }

    @Test
    @DisplayName("PRO-07: The whole width of a note picks that note, and the wheel moves note by note")
    void pro07WideTrack() {
        var board = tuning.createBoard(null, null);
        int[] width = new int[BellTuning.MAX_NOTE + 1];
        for (int value = 0; value <= board.maxValue(); value++) {
            tuning.setValueSettings(null, new ValueSettings(0, value), false);
            width[bell.tuning().note()]++;
        }
        for (int note = 1; note < BellTuning.MAX_NOTE; note++) assertEquals(STEP, width[note], "note " + note);
        assertTrue(width[0] > 0 && width[BellTuning.MAX_NOTE] > 0);

        assertEquals(13 * STEP, TuningPanel.scroll(12 * STEP + 1, 1));
        assertEquals(11 * STEP, TuningPanel.scroll(12 * STEP - 1, -1));
        assertEquals(24 * STEP, TuningPanel.scroll(12 * STEP, BellTuning.OCTAVE));
        assertEquals(0, TuningPanel.scroll(STEP, -BellTuning.OCTAVE));
        assertEquals(24 * STEP, TuningPanel.scroll(24 * STEP, 1));
    }

    @Test
    @DisplayName("PRO-08: A signal holds the bell, except on Short, which toots once per rising signal")
    void pro08Signal() {
        bell.setPower(7);
        assertTrue(bell.held());
        bell.ring();
        verify(world.level(), never()).blockEvent(any(), any(), anyInt(), anyInt());

        bell.setPower(0);
        length.setValueSettings(null, new ValueSettings(0, BlastLength.SHORT.ordinal()), false);
        bell.setPower(3);
        bell.setPower(12);
        assertFalse(bell.held());
        verify(world.level(), times(1)).blockEvent(any(), any(), anyInt(), anyInt());
    }

    @Test
    @DisplayName("PRO-09: Only Expressive follows the pressure, and bending keeps the chord in tune and in range")
    void pro09Pressure() {
        for (BlastLength fixed : List.of(BlastLength.SHORT, BlastLength.NORMAL)) {
            assertEquals(1f, fixed.gain(0.1f));
            assertEquals(1f, fixed.bend(0.1f));
        }
        for (int power = 1; power < 15; power++) {
            assertTrue(BlastLength.EXPRESSIVE.gain(power / 15f) < BlastLength.EXPRESSIVE.gain((power + 1) / 15f));
            assertTrue(BlastLength.EXPRESSIVE.bend(power / 15f) < BlastLength.EXPRESSIVE.bend((power + 1) / 15f));
        }
        assertEquals(1f, BlastLength.EXPRESSIVE.gain(1));
        assertEquals(1f, BlastLength.EXPRESSIVE.bend(1));
        for (int note = 0; note <= BellTuning.MAX_NOTE; note++) {
            float[] pitches = BellTuning.of(Mood.TRAIN.ordinal(), note).pitches();
            float bend = BellTuning.fit(pitches, BlastLength.EXPRESSIVE.bend(0));
            for (float pitch : pitches) assertTrue(pitch * bend >= 0.4999f && pitch * bend <= 2.0001f);
        }
    }

    @Test
    @DisplayName("PRO-10: Every voice of the synthesized bell has a clip, and an unknown horn falls back to the bugle")
    void pro10Synthesized() {
        for (Mood mood : Mood.values()) {
            for (int note = 0; note <= BellTuning.MAX_NOTE; note++) {
                for (int voice : new BellTuning(mood, note).notes()) assertTrue(voice >= 0 && voice <= BellTuning.MAX_NOTE);
            }
        }
        TuningBellBlockEntity synth = new TuningBellBlockEntity(POS, TuningBell.SYNTH_BLOCK.get().defaultBlockState());
        assertTrue(synth.synthesized());
        CompoundTag tag = new CompoundTag();
        tag.putString("Horn", "create_horns:gone");
        synth.loadWithComponents(tag, RegistryAccess.EMPTY);
        assertEquals("brass_bugle", synth.horn().id().getPath());
    }
}
