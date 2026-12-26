package com.radaeli.create_horns.client.tuning;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueSettingsBehaviour.ValueSettings;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueSettingsPacket;
import com.simibubi.create.foundation.gui.AllGuiTextures;
import com.simibubi.create.foundation.gui.AllIcons;
import com.simibubi.create.foundation.gui.widget.IconButton;
import com.simibubi.create.foundation.item.TooltipHelper;

import net.createmod.catnip.gui.ScreenOpener;
import net.createmod.catnip.gui.UIRenderHelper;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.util.Mth;

import com.radaeli.create_horns.api.AudioMode;
import com.radaeli.create_horns.api.HornDefinition;
import com.radaeli.create_horns.api.PositionResolvers;
import com.radaeli.create_horns.client.ClientHornManager;
import com.radaeli.create_horns.client.platform.HornClientPlatform;
import com.radaeli.create_horns.config.HornsClientConfig;
import com.radaeli.create_horns.content.HornBlockEntity;
import com.radaeli.create_horns.tuning.BlastStyle;
import com.radaeli.create_horns.tuning.HornMode;
import com.radaeli.create_horns.tuning.HornSetting;
import com.radaeli.create_horns.tuning.HornTuning;
import com.radaeli.create_horns.tuning.HornTuning.Mood;

/**
 * Tunes a horn on Create's value tracks: rows are moods, columns are notes, and the blast style is picked on the chips
 * below. Every choice is saved at once, or where a drag ends. Notes are heard as they are picked, the rest only on the
 * play button.
 */
public final class TuningScreen extends HornScreenBase {
    private static final int MARGIN = 4;
    private static final int TITLE_HEIGHT = 11;
    private static final int FRAME = 3;
    private static final int LABEL_PADDING = 4;
    private static final int GAP = 7;
    private static final int BUTTON = 18;
    private static final int LIGHT_TEXT = 0xDDDDDD;
    private static final int DARK_TEXT = 0x442000;

    private final HornBlockEntity horn;
    private final HornDefinition definition;
    private final boolean advanced = HornsClientConfig.advancedTuning();
    private final Map<BlastStyle, ChipButton> chips = new EnumMap<>(BlastStyle.class);
    private final Map<HornMode, ChipButton> modes = new EnumMap<>(HornMode.class);
    /** One button in two looks, by what the signal does: only the current one shows, and a click on it swaps them. */
    private final Map<Boolean, ChipButton> signals = new HashMap<>();
    private HornTuning tuning;
    /** What the server was last told. */
    private HornTuning saved;
    private boolean picking;
    private int labelWidth;
    private TuningGrid grid = new TuningGrid(0, 0);

    TuningScreen(HornBlockEntity horn, HornDefinition definition) {
        super(Component.translatable("create_horns.tuning.title"));
        this.horn = horn;
        this.definition = definition;
        this.tuning = this.saved = horn.tuning();
    }

    public static void open(HornBlockEntity horn) {
        HornDefinition definition = horn.definition();
        if (definition != null) ScreenOpener.open(new TuningScreen(horn, definition));
    }

    HornTuning tuning() {
        return tuning;
    }

    TuningGrid grid() {
        return grid;
    }

    Map<BlastStyle, ChipButton> chips() {
        return chips;
    }

    Map<HornMode, ChipButton> modes() {
        return modes;
    }

    Map<Boolean, ChipButton> signals() {
        return signals;
    }

    private Component moodName(Mood mood) {
        return Component.translatable(mood.translationKey(advanced));
    }

    private String noteName(HornTuning tuning) {
        int root = definition.rootKey();
        return (advanced ? tuning.scientificName(root) : tuning.noteName(root)) + " (" + tuning.steps() + ")";
    }

    // --- layout ---

    @Override
    protected void init() {
        Component styleLabel = Component.translatable("create_horns.tuning.style");
        labelWidth = hasStyles() ? font.width(styleLabel) : 0;
        if (hasModes()) labelWidth = Math.max(labelWidth, font.width(Component.translatable("create_horns.tuning.mode")));
        for (Mood mood : Mood.values()) labelWidth = Math.max(labelWidth, font.width(moodName(mood)));

        int labelFrame = labelWidth + 2 * (LABEL_PADDING + FRAME);
        int trackFrame = TuningGrid.WIDTH + 2 * (FRAME + 1);
        setWindowSize(labelFrame + GAP + trackFrame + 2 * MARGIN,
                MARGIN + TITLE_HEIGHT + TuningGrid.HEIGHT + 2 * FRAME + MARGIN + BUTTON + MARGIN
                        + (hasModes() ? BUTTON + MARGIN : 0));
        super.init();
        grid = new TuningGrid(guiLeft + MARGIN + labelFrame + GAP + FRAME + 1, guiTop + MARGIN + TITLE_HEIGHT + FRAME);

        int y = buttonsY();
        chips.clear();
        if (hasStyles()) {
            int x = grid.left() - FRAME - 1;
            for (BlastStyle style : BlastStyle.values()) {
                Component name = Component.translatable(style.translationKey());
                ChipButton chip = new ChipButton(x, y, font, name);
                tip(chip, Component.translatable(style.translationKey() + ".tooltip"));
                chip.withCallback(() -> set(tuning.with(style)));
                chips.put(style, addRenderableWidget(chip));
                x += chip.getWidth();
            }
        }
        int right = grid.left() + TuningGrid.WIDTH + FRAME + 1;
        modes.clear();
        signals.clear();
        if (hasModes()) {
            int x = grid.left() - FRAME - 1;
            for (HornMode mode : HornMode.values()) {
                ChipButton chip = new ChipButton(x, modesY(), font, Component.translatable(mode.translationKey()));
                longTip(chip, Component.translatable(mode.translationKey() + ".tooltip"));
                chip.withCallback(() -> set(tuning.with(mode)));
                modes.put(mode, addRenderableWidget(chip));
                x += chip.getWidth();
            }
            for (boolean engages : new boolean[] {false, true}) {
                String key = "create_horns.signal." + (engages ? "engages" : "disengages");
                Component name = Component.translatable(key);
                ChipButton chip = new ChipButton(right - ChipButton.widthOf(font, name), modesY(), font, name);
                longTip(chip, Component.translatable(key + ".tooltip"));
                chip.withCallback(() -> set(tuning.withSignalEngages(!engages)));
                signals.put(engages, addRenderableWidget(chip));
            }
        }
        markChosen();
        IconButton play = new IconButton(right - 2 * BUTTON - MARGIN, y, AllIcons.I_PLAY);
        tip(play, Component.translatable("create_horns.tuning.play"));
        play.withCallback(this::play);
        IconButton done = new IconButton(right - BUTTON, y, AllIcons.I_CONFIRM);
        tip(done, CommonComponents.GUI_DONE);
        done.withCallback(this::onClose);
        addRenderableWidgets(play, done);
    }

    /** Below the button, where it hides none of the others. The game draws a tip 12 px right of and above its point. */
    private static void tip(IconButton button, Component text) {
        button.setToolTip(text);
        button.lockedTooltipX = 4 - 12;
        button.lockedTooltipY = BUTTON + 8 + 12;
    }

    /** A tip of more than one line. */
    private static void longTip(IconButton button, Component text) {
        tip(button, Component.empty());
        button.getToolTip().clear();
        button.getToolTip().addAll(TooltipHelper.cutTextComponent(text, Style.EMPTY, Style.EMPTY));
    }

    private boolean hasStyles() {
        return definition.audioMode() != AudioMode.ONESHOT;
    }

    /** Without vehicles to give it wind, a siren only has the redstone. */
    private boolean hasModes() {
        return definition.hasWindMode() && PositionResolvers.hasBlockVehicles();
    }

    /** The wind has a style of its own, so none of them can be picked for it. */
    private void markChosen() {
        boolean wind = definition.soundsWithWind(tuning.encode());
        chips.forEach((style, chip) -> {
            chip.green = !wind && style == tuning.style();
            chip.active = !wind;
        });
        modes.forEach((mode, chip) -> chip.green = mode == tuning.mode());
        signals.forEach((engages, chip) -> chip.visible = wind && engages == tuning.signalEngages());
    }

    private int buttonsY() {
        return grid.top() + TuningGrid.HEIGHT + FRAME + MARGIN;
    }

    private int modesY() {
        return buttonsY() + BUTTON + MARGIN;
    }

    // --- choosing ---

    private void play() {
        ClientHornManager.preview(horn, HornTuning.decode(definition.soundingNote(tuning.encode())));
    }

    private void show(HornTuning choice) {
        tuning = choice;
        markChosen();
        play();
    }

    private void pick(HornTuning choice) {
        show(choice);
        save();
    }

    /** Picks without a sound. */
    private void set(HornTuning choice) {
        tuning = choice;
        markChosen();
        save();
    }

    /** Sends the parts that changed, so that a part someone else is changing stays as it is. */
    private void save() {
        for (HornSetting.Part part : HornSetting.Part.values()) {
            ValueSettings settings = part.of(tuning);
            if (settings.equals(part.of(saved))) continue;
            HornClientPlatform.get().sendValueSettings(new ValueSettingsPacket(horn.controllerPos(), settings.row(), settings.value(),
                    null, null, Direction.UP, false, part.netId()));
        }
        saved = tuning;
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (super.mouseClicked(x, y, button)) {
            setFocused(null); // a focused button would keep the inventory key from closing the screen
            return true;
        }
        if (button != 0 || !grid.contains(x, y)) return false;
        picking = true;
        show(grid.at(x, y, tuning));
        return true;
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double dragX, double dragY) {
        if (!picking) return super.mouseDragged(x, y, button, dragX, dragY);
        HornTuning choice = grid.at(x, y, tuning);
        if (!choice.equals(tuning)) show(choice);
        return true;
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        if (!picking || button != 0) return super.mouseReleased(x, y, button);
        picking = false;
        save();
        return true;
    }

    /** One notch moves a note, or an octave with Shift, and takes the mouse along as Create's value screen does. */
    @Override
    protected boolean scrolled(double x, double y, double scroll) {
        if (picking || scroll == 0 || !grid.contains(x, y)) return false;
        int note = tuning.note() + (int) Math.signum(scroll) * (hasShiftDown() ? HornTuning.OCTAVE : 1);
        HornTuning choice = tuning.with(tuning.mood().ordinal(), Mth.clamp(note, 0, HornTuning.MAX_NOTE));
        if (!choice.equals(tuning)) pick(choice);
        pointAt(choice);
        return true;
    }

    private void pointAt(HornTuning cell) {
        Window window = minecraft.getWindow();
        InputConstants.grabOrReleaseMouse(window.getWindow(), InputConstants.CURSOR_NORMAL,
                (grid.centerX(cell.note()) + 0.5) * window.getScreenWidth() / width,
                (grid.rowY(cell.mood()) + TuningGrid.ROW / 2.0) * window.getScreenHeight() / height);
    }

    @Override
    public void tick() {
        super.tick();
        if (horn.isRemoved()) onClose();
    }

    @Override
    public void removed() {
        save(); // closed in the middle of a drag
        super.removed();
    }

    // --- drawing ---

    @Override
    protected void renderWindowBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        graphics.fillGradient(0, 0, width, height, 0x50101010, 0x50101010); // as dark as Create's value screen, so the horn stays in view
    }

    @Override
    protected void renderWindow(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        stretch(graphics, guiLeft, guiTop, windowWidth, windowHeight, AllGuiTextures.VALUE_SETTINGS_OUTER_BG);
        stretch(graphics, guiLeft + 1, guiTop - 1, windowWidth - 2, 1, AllGuiTextures.VALUE_SETTINGS_OUTER_BG);
        stretch(graphics, guiLeft + 1, guiTop + windowHeight, windowWidth - 2, 1, AllGuiTextures.VALUE_SETTINGS_OUTER_BG);
        graphics.drawString(font, title, guiLeft + (windowWidth - font.width(title)) / 2, guiTop + MARGIN - 1, LIGHT_TEXT, false);

        int labelX = guiLeft + MARGIN + FRAME + LABEL_PADDING;
        stretch(graphics, grid.left() - 1, grid.top(), TuningGrid.WIDTH + 2, TuningGrid.HEIGHT - 1, AllGuiTextures.VALUE_SETTINGS_BAR_BG);
        for (Mood mood : Mood.values()) {
            int y = grid.rowY(mood);
            crop(graphics, labelX - LABEL_PADDING, y, labelWidth + 2 * LABEL_PADDING, TuningGrid.ROW, AllGuiTextures.VALUE_SETTINGS_LABEL_BG);
            int bar = AllGuiTextures.VALUE_SETTINGS_BAR.getWidth() - 1;
            for (int x = 0; x < TuningGrid.WIDTH; x += bar) {
                crop(graphics, grid.left() + x, y + 1, Math.min(bar, TuningGrid.WIDTH - x), 8, AllGuiTextures.VALUE_SETTINGS_BAR);
            }
            for (int note = 0; note <= HornTuning.MAX_NOTE; note++) {
                AllGuiTextures.VALUE_SETTINGS_MILESTONE.render(graphics, grid.markX(note), y + 1);
            }
        }
        brassFrame(graphics, labelX - LABEL_PADDING - FRAME, labelWidth + 2 * (LABEL_PADDING + FRAME));
        brassFrame(graphics, grid.left() - FRAME - 1, TuningGrid.WIDTH + 2 * (FRAME + 1));
        // over the frame, which would cut the accents of the first row
        for (Mood mood : Mood.values()) graphics.drawString(font, moodName(mood), labelX, grid.rowY(mood) + 1, DARK_TEXT, false);
        if (hasStyles()) {
            graphics.drawString(font, Component.translatable("create_horns.tuning.style"), labelX, buttonsY() + 5, LIGHT_TEXT, false);
        }
        if (hasModes()) {
            graphics.drawString(font, Component.translatable("create_horns.tuning.mode"), labelX, modesY() + 5, LIGHT_TEXT, false);
        }

        HornTuning hovered = grid.contains(mouseX, mouseY) && !picking ? grid.at(mouseX, mouseY, tuning) : tuning;
        cursor(graphics, tuning, 1);
        if (!hovered.equals(tuning)) cursor(graphics, hovered, 0.6f);
    }

    private void cursor(GuiGraphics graphics, HornTuning at, float alpha) {
        String text = noteName(at);
        int width = font.width(text) / 2 * 2 + 3;
        int x = grid.centerX(at.note()) - width / 2;
        int y = grid.rowY(at.mood()) - 2;
        RenderSystem.enableBlend();
        graphics.setColor(1, 1, 1, alpha);
        AllGuiTextures.VALUE_SETTINGS_CURSOR_LEFT.render(graphics, x - 3, y);
        crop(graphics, x, y, width, 14, AllGuiTextures.VALUE_SETTINGS_CURSOR);
        AllGuiTextures.VALUE_SETTINGS_CURSOR_RIGHT.render(graphics, x + width, y);
        graphics.setColor(1, 1, 1, 1);
        graphics.drawString(font, text, x + 2, y + 3, DARK_TEXT, false);
    }

    /** Create's frame around the rows of the tracks. */
    private void brassFrame(GuiGraphics graphics, int x, int w) {
        int y = grid.top() - FRAME, h = TuningGrid.HEIGHT + 2 * FRAME - 1;
        AllGuiTextures.BRASS_FRAME_TL.render(graphics, x, y);
        AllGuiTextures.BRASS_FRAME_TR.render(graphics, x + w - 4, y);
        AllGuiTextures.BRASS_FRAME_BL.render(graphics, x, y + h - 4);
        AllGuiTextures.BRASS_FRAME_BR.render(graphics, x + w - 4, y + h - 4);
        stretch(graphics, x, y + 4, 3, h - 8, AllGuiTextures.BRASS_FRAME_LEFT);
        stretch(graphics, x + w - 3, y + 4, 3, h - 8, AllGuiTextures.BRASS_FRAME_RIGHT);
        crop(graphics, x + 4, y, w - 8, 3, AllGuiTextures.BRASS_FRAME_TOP);
        crop(graphics, x + 4, y + h - 3, w - 8, 3, AllGuiTextures.BRASS_FRAME_BOTTOM);
    }

    private static void stretch(GuiGraphics graphics, int x, int y, int w, int h, AllGuiTextures texture) {
        UIRenderHelper.drawStretched(graphics, x, y, w, h, 0, texture);
    }

    private static void crop(GuiGraphics graphics, int x, int y, int w, int h, AllGuiTextures texture) {
        UIRenderHelper.drawCropped(graphics, x, y, w, h, 0, texture);
    }
}
