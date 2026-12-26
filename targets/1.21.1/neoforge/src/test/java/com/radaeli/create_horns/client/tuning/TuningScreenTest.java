package com.radaeli.create_horns.client.tuning;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.mojang.blaze3d.platform.InputConstants;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueSettingsBehaviour.ValueSettings;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueSettingsPacket;

import net.minecraft.client.GameNarrator;
import net.minecraft.client.InputType;
import net.minecraft.client.gui.Font;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec2;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import com.simibubi.create.content.equipment.wrench.IWrenchable;

import com.radaeli.create_horns.api.AudioMode;
import com.radaeli.create_horns.api.HornDefinition;
import com.radaeli.create_horns.api.HornMultiblock;
import com.radaeli.create_horns.api.HornRegistry;
import com.radaeli.create_horns.client.ClientHornManager;
import com.radaeli.create_horns.content.HornBlock;
import com.radaeli.create_horns.content.HornBlockEntity;
import com.radaeli.create_horns.content.HornPart;
import com.radaeli.create_horns.content.LargeHornBlock;
import com.radaeli.create_horns.registry.HornDefinitions;
import com.radaeli.create_horns.registry.ModBlocks;
import com.radaeli.create_horns.testutil.BlockVehicles;
import com.radaeli.create_horns.testutil.ClientTestHarness;
import com.radaeli.create_horns.testutil.ConfigTestSupport;
import com.radaeli.create_horns.testutil.PacketCapture;
import com.radaeli.create_horns.testutil.TestWorldHarness;
import com.radaeli.create_horns.tuning.BlastStyle;
import com.radaeli.create_horns.tuning.HornMode;
import com.radaeli.create_horns.tuning.HornSetting.Part;
import com.radaeli.create_horns.tuning.HornTuning;
import com.radaeli.create_horns.tuning.HornTuning.Mood;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** The tuning screen, from the click with the Wrench to the packet with the choice. */
class TuningScreenTest {
    private static final BlockPos POS = new BlockPos(2, 64, 2);
    private static final int SCALE = 3;

    private ClientTestHarness client;
    private PacketCapture packets;
    private MockedStatic<InputConstants> keys;
    /** Where the screen last put the mouse, in pixels of the window. */
    private Vec2 mouse;

    @BeforeEach
    void setup() throws Exception {
        ConfigTestSupport.loadDefaults();
        client = new ClientTestHarness();
        packets = new PacketCapture();
        keys = Mockito.mockStatic(InputConstants.class, Mockito.CALLS_REAL_METHODS);
        keys.when(() -> InputConstants.isKeyDown(anyLong(), anyInt())).thenReturn(false);
        keys.when(() -> InputConstants.grabOrReleaseMouse(anyLong(), anyInt(), anyDouble(), anyDouble())).thenAnswer(call -> {
            mouse = new Vec2(call.<Double>getArgument(2).floatValue(), call.<Double>getArgument(3).floatValue());
            return null;
        });
        var window = mock(com.mojang.blaze3d.platform.Window.class);
        when(window.getScreenWidth()).thenReturn(640 * SCALE);
        when(window.getScreenHeight()).thenReturn(360 * SCALE);
        when(client.minecraft().getWindow()).thenReturn(window);
        when(client.minecraft().getLastInputType()).thenReturn(InputType.MOUSE);
        var narrator = mock(GameNarrator.class);
        when(client.minecraft().getNarrator()).thenReturn(narrator);
        when(client.minecraft().getLocale()).thenReturn(Locale.ROOT); // breaks the lines of a tip
        Font font = client.minecraft().font;
        when(font.width(any(FormattedText.class))).thenReturn(60);
        var side = Level.class.getDeclaredField("isClientSide");
        side.setAccessible(true);
        side.set(client.level(), true);
    }

    @AfterEach
    void teardown() {
        ClientHornManager.clear();
        HornBlockEntity.setTuningScreen(TuningScreen::open);
        keys.close();
        packets.close();
        client.close();
        TestWorldHarness.resetGlobalState();
        ConfigTestSupport.resetAll();
    }

    private HornBlockEntity horn(HornDefinition definition) {
        return horn(POS, ModBlocks.get(definition).defaultBlockState());
    }

    private HornBlockEntity horn(BlockPos pos, BlockState state) {
        HornBlockEntity horn = new HornBlockEntity(pos, state);
        horn.setLevel(client.level());
        when(client.level().getBlockEntity(pos)).thenReturn(horn);
        return horn;
    }

    private TuningScreen open(HornBlockEntity horn) {
        TuningScreen screen = new TuningScreen(horn, horn.definition());
        screen.init(client.minecraft(), 640, 360);
        return screen;
    }

    private record Sent(int part, ValueSettings settings) {}

    /** What the packets since the last call change. */
    private List<Sent> sent() throws Exception {
        List<Sent> sent = new ArrayList<>();
        for (ValueSettingsPacket packet : packets.ofType(ValueSettingsPacket.class)) {
            sent.add(new Sent(field(packet, "behaviourIndex"), new ValueSettings(field(packet, "row"), field(packet, "value"))));
        }
        packets.clear();
        return sent;
    }

    private static int field(ValueSettingsPacket packet, String name) throws Exception {
        var field = ValueSettingsPacket.class.getDeclaredField(name);
        field.setAccessible(true);
        return field.getInt(packet);
    }

    private static Sent note(Mood mood, int note) {
        return new Sent(Part.NOTE.netId(), new ValueSettings(mood.ordinal(), note));
    }

    private static Sent style(BlastStyle style) {
        return new Sent(Part.STYLE.netId(), new ValueSettings(0, style.ordinal()));
    }

    private static double x(TuningScreen screen, int note) {
        return screen.grid().centerX(note);
    }

    private static double y(TuningScreen screen, Mood mood) {
        return screen.grid().rowY(mood) + TuningGrid.ROW / 2.0;
    }

    private static void click(TuningScreen screen, ChipButton chip) {
        assertTrue(screen.mouseClicked(chip.getX() + 2, chip.getY() + 2, 0));
        screen.mouseReleased(chip.getX() + 2, chip.getY() + 2, 0);
    }

    /** Only the click of the button is heard. */
    private void clickSilently(TuningScreen screen, ChipButton chip) {
        int heard = client.playedSounds().size();
        click(screen, chip);
        assertEquals(heard + 1, client.playedSounds().size());
    }

    @Test
    @DisplayName("AFI-02: Every cell picks its own mood and note, and points past the tracks pick the closest one")
    void gridCells() {
        TuningGrid grid = new TuningGrid(100, 50);
        for (Mood mood : Mood.values()) for (int note = 0; note <= HornTuning.MAX_NOTE; note++) {
            HornTuning cell = new HornTuning(mood, note, BlastStyle.SHORT);
            for (int dx : new int[] {-TuningGrid.COLUMN / 2 + 1, 0, TuningGrid.COLUMN / 2 - 1}) for (int dy : new int[] {0, TuningGrid.ROW - 1}) {
                assertEquals(cell, grid.at(grid.centerX(note) + dx, grid.rowY(mood) + dy, HornTuning.DEFAULT.with(BlastStyle.SHORT)));
            }
            assertTrue(grid.contains(grid.centerX(note), grid.rowY(mood)));
        }
        assertEquals(new HornTuning(Mood.SINGLE, 0, BlastStyle.NORMAL), grid.at(-1000, -1000, HornTuning.DEFAULT));
        assertEquals(new HornTuning(Mood.TRAIN, HornTuning.MAX_NOTE, BlastStyle.NORMAL), grid.at(9999, 9999, HornTuning.DEFAULT));
        assertFalse(grid.contains(100 + TuningGrid.WIDTH / 2.0, 50 + TuningGrid.HEIGHT + 10));
    }

    @Test
    @DisplayName("AFI-02: A drag sounds every note it crosses and saves only the one it ends on")
    void dragSavesOnce() throws Exception {
        TuningScreen screen = open(horn(HornDefinitions.BRASS_BUGLE));
        assertTrue(screen.mouseClicked(x(screen, 14), y(screen, Mood.HAPPY), 0));
        assertFalse(client.playedSounds().isEmpty(), "heard at once");
        assertEquals(List.of(), sent());
        int heard = client.playedSounds().size();
        screen.mouseDragged(x(screen, 14) + 1, y(screen, Mood.HAPPY), 0, 1, 0);
        assertEquals(heard, client.playedSounds().size(), "same cell");
        screen.mouseDragged(x(screen, 15), y(screen, Mood.HAPPY), 0, 12, 0);
        assertTrue(client.playedSounds().size() > heard);
        screen.mouseDragged(9999, y(screen, Mood.DARK), 0, 0, 0);
        assertEquals(List.of(), sent());
        assertTrue(screen.mouseReleased(9999, y(screen, Mood.DARK), 0));
        assertEquals(List.of(note(Mood.DARK, HornTuning.MAX_NOTE)), sent());
        assertEquals(new HornTuning(Mood.DARK, HornTuning.MAX_NOTE, BlastStyle.NORMAL), screen.tuning());

        // the same cell again is only heard
        heard = client.playedSounds().size();
        screen.mouseClicked(x(screen, HornTuning.MAX_NOTE), y(screen, Mood.DARK), 0);
        screen.mouseReleased(x(screen, HornTuning.MAX_NOTE), y(screen, Mood.DARK), 0);
        assertTrue(client.playedSounds().size() > heard);
        assertEquals(List.of(), sent());
    }

    @Test
    @DisplayName("AFI-02: A chip changes the blast style alone, without sounding the horn, and is the only green one; horns that sound once have none")
    void chips() throws Exception {
        for (HornDefinition definition : HornRegistry.all()) {
            boolean oneshot = definition.audioMode() == AudioMode.ONESHOT;
            assertEquals(oneshot ? 0 : 3, open(horn(definition)).chips().size(), definition.name());
        }
        TuningScreen screen = open(horn(HornDefinitions.KLAXON_HORN));
        for (BlastStyle style : List.of(BlastStyle.EXPRESSIVE, BlastStyle.SHORT, BlastStyle.NORMAL)) {
            clickSilently(screen, screen.chips().get(style));
            assertEquals(List.of(style(style)), sent());
            screen.chips().forEach((other, chip) -> assertEquals(other == style, chip.green, other.name()));
            assertNull(screen.getFocused(), "the inventory key still closes the screen");
        }
        assertEquals(HornTuning.DEFAULT, screen.tuning());
    }

    @Test
    @DisplayName("VENTO-06: Only the Jericho Siren has modes, where vehicles exist, and its styles rest while it is set to Speed")
    void modes() throws Exception {
        try (var none = new BlockVehicles(false)) {
            for (HornDefinition definition : HornRegistry.all()) assertTrue(open(horn(definition)).modes().isEmpty(), definition.name());
        }
        try (var some = new BlockVehicles(true)) {
            for (HornDefinition definition : HornRegistry.all()) {
                assertEquals(definition == HornDefinitions.JERICHO_SIREN ? 2 : 0, open(horn(definition)).modes().size(), definition.name());
            }
            TuningScreen screen = open(horn(HornDefinitions.JERICHO_SIREN));
            assertTrue(screen.modes().get(HornMode.REDSTONE).green);
            for (ChipButton chip : screen.signals().values()) assertFalse(chip.visible, "only in Speed");
            clickSilently(screen, screen.modes().get(HornMode.WIND));
            assertEquals(List.of(new Sent(Part.MODE.netId(), new ValueSettings(0, HornMode.WIND.ordinal()))), sent());
            screen.modes().forEach((mode, chip) -> assertEquals(mode == HornMode.WIND, chip.green, mode.name()));
            for (ChipButton chip : screen.chips().values()) assertFalse(chip.active || chip.green);

            ChipButton disengages = screen.signals().get(false), engages = screen.signals().get(true);
            assertTrue(disengages.visible && !engages.visible, "a signal disengages it by default");
            clickSilently(screen, disengages);
            assertEquals(List.of(new Sent(Part.SIGNAL.netId(), new ValueSettings(0, 1))), sent());
            assertTrue(engages.visible && !disengages.visible);
            click(screen, screen.modes().get(HornMode.REDSTONE));
            assertFalse(engages.visible || disengages.visible, "only in Speed");
            click(screen, screen.modes().get(HornMode.WIND));
            assertTrue(engages.visible && !disengages.visible, "kept meanwhile");
            clickSilently(screen, engages);
            clickSilently(screen, screen.modes().get(HornMode.REDSTONE));
            assertEquals(HornTuning.DEFAULT, screen.tuning());
            for (ChipButton chip : screen.chips().values()) assertTrue(chip.active);
        }
    }

    @Test
    @DisplayName("AFI-02: The wheel moves a note, an octave with Shift, and stops at the ends")
    void wheel() throws Exception {
        TuningScreen screen = open(horn(HornDefinitions.KLAXON_HORN));
        double x = x(screen, 3), y = y(screen, Mood.TRAIN);
        assertTrue(screen.mouseScrolled(x, y, 0, 1));
        assertEquals(List.of(note(Mood.SINGLE, 13)), sent());
        keys.when(() -> InputConstants.isKeyDown(anyLong(), anyInt())).thenReturn(true);
        assertTrue(screen.mouseScrolled(x, y, -1, 0));
        assertEquals(List.of(note(Mood.SINGLE, 1)), sent());
        assertTrue(screen.mouseScrolled(x, y, 0, -1));
        assertEquals(List.of(note(Mood.SINGLE, 0)), sent());
        assertTrue(screen.mouseScrolled(x, y, 0, -1));
        assertEquals(List.of(), sent());
        assertFalse(screen.mouseScrolled(0, 0, 0, 1), "away from the tracks");
    }

    @Test
    @DisplayName("AFI-02: The mouse follows the note that the wheel picks, also from another cell and at the ends")
    void wheelTakesTheMouse() {
        TuningScreen screen = open(horn(HornDefinitions.KLAXON_HORN));
        double x = x(screen, 3), y = y(screen, Mood.TRAIN);
        for (int note = HornTuning.DEFAULT.note() + 1; note <= HornTuning.MAX_NOTE + 1; note++) {
            assertTrue(screen.mouseScrolled(x, y, 0, 1));
            x = mouse.x / SCALE;
            y = mouse.y / SCALE;
            assertEquals(new HornTuning(Mood.SINGLE, Math.min(note, HornTuning.MAX_NOTE), BlastStyle.NORMAL), screen.tuning());
            assertEquals(screen.tuning(), screen.grid().at(x, y, screen.tuning()), "the mouse is on the note");
        }
        mouse = null;
        screen.mouseClicked(x(screen, 5), y(screen, Mood.DARK), 0);
        assertFalse(screen.mouseScrolled(x, y, 0, 1), "in the middle of a drag");
        assertNull(mouse, "only the wheel moves the mouse");
    }

    @Test
    @DisplayName("AFI-02: Closing in the middle of a drag keeps the choice, and the screen closes with the horn gone")
    void closing() throws Exception {
        HornBlockEntity horn = horn(HornDefinitions.KLAXON_HORN);
        TuningScreen screen = open(horn);
        screen.removed();
        assertEquals(List.of(), sent());
        screen.mouseClicked(x(screen, 20), y(screen, Mood.TENSE), 0);
        screen.removed();
        assertEquals(List.of(note(Mood.TENSE, 20)), sent());

        screen.tick();
        verify(client.minecraft(), Mockito.never()).popGuiLayer();
        horn.setRemoved();
        screen.tick();
        verify(client.minecraft()).popGuiLayer();
    }

    @Test
    @DisplayName("AFI-02: The Wrench opens the screen of any horn from any side and either half, only on the client")
    void wrenchOpens() {
        List<HornBlockEntity> opened = new ArrayList<>();
        HornBlockEntity.setTuningScreen(opened::add);
        LocalPlayer player = mock(LocalPlayer.class);
        for (HornDefinition definition : HornRegistry.all()) {
            BlockState state = ModBlocks.get(definition).defaultBlockState();
            HornBlockEntity horn = horn(POS, state);
            List<HornBlockEntity> parts = new ArrayList<>(List.of(horn));
            if (definition.multiblock() == HornMultiblock.TWO_BLOCK) {
                parts.add(horn(POS.relative(state.getValue(LargeHornBlock.FACING)), state.setValue(LargeHornBlock.PART, HornPart.FRONT)));
            }
            for (HornBlockEntity part : parts) for (Direction side : Direction.values()) {
                opened.clear();
                var hit = new BlockHitResult(part.getBlockPos().getCenter(), side, part.getBlockPos(), false);
                InteractionResult result = ((IWrenchable) state.getBlock()).onWrenched(part.getBlockState(),
                        new UseOnContext(client.level(), player, InteractionHand.MAIN_HAND, ItemStack.EMPTY, hit));
                assertTrue(result.consumesAction(), definition.name());
                assertEquals(List.of(horn), opened, definition.name());
            }
        }
    }

    @Test
    @DisplayName("AFI-02: Pointing a Wrench at a horn tells its tuning")
    void hint() {
        HornBlockEntity horn = horn(HornDefinitions.KLAXON_HORN);
        LocalPlayer player = mock(LocalPlayer.class);
        ItemStack wrench = mock(ItemStack.class);
        when(wrench.is(HornBlock.WRENCHES)).thenReturn(true);
        client.minecraft().player = player;
        client.minecraft().hitResult = new BlockHitResult(POS.getCenter(), Direction.UP, horn.getBlockPos(), false);
        when(player.getMainHandItem()).thenReturn(ItemStack.EMPTY);
        assertEquals(List.of(), TuningHint.hint(client.minecraft()));
        when(player.getMainHandItem()).thenReturn(wrench);
        List<MutableComponent> hint = TuningHint.hint(client.minecraft());
        assertEquals(List.of("create_horns.goggles.tuning", "create_horns.tuning.edit"),
                hint.stream().map(line -> ((TranslatableContents) line.getContents()).getKey()).toList());
        client.minecraft().hitResult = new BlockHitResult(POS.getCenter(), Direction.UP, POS.above(5), false);
        assertEquals(List.of(), TuningHint.hint(client.minecraft()));
    }
}
