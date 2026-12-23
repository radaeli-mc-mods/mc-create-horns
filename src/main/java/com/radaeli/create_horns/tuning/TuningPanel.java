package com.radaeli.create_horns.tuning;

import java.util.Arrays;
import java.util.List;

import org.jetbrains.annotations.Nullable;

import com.simibubi.create.foundation.blockEntity.behaviour.BehaviourType;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueSettingsBoard;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueSettingsFormatter;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;

import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.BlockHitResult;

import com.radaeli.create_horns.api.AudioMode;
import com.radaeli.create_horns.api.HornDefinition;
import com.radaeli.create_horns.config.HornsClientConfig;
import com.radaeli.create_horns.content.HornBlockEntity;

/** Rows are moods, columns are notes, so one drag picks both; every hovered cell is heard before it is chosen. */
public class TuningPanel extends ScrollValueBehaviour {
    public static final BehaviourType<TuningPanel> TYPE = new BehaviourType<>();
    /**
     * Board values per note. Create draws 2 px per value plus 4 px per marker, so 4 values and one marker give each
     * note a 12 px target instead of 2, and the whole track still fits at the largest usual GUI scale.
     */
    public static final int VALUES_PER_NOTE = 4;

    private final HornBlockEntity horn;
    /** Last tuning previewed on the open board, so moving inside a note does not play it again. */
    private @Nullable HornTuning previewed;

    public TuningPanel(HornBlockEntity horn, HornDefinition definition) {
        super(Component.translatable("create_horns.panel.tuning"), horn,
                new PanelSlot(definition.audioMode() == AudioMode.ONESHOT ? PanelSlot.Half.WHOLE : PanelSlot.Half.UPPER));
        this.horn = horn;
        requiresWrench();
    }

    private int rootKey() {
        HornDefinition definition = horn.definition();
        return definition == null ? 0 : definition.rootKey();
    }

    private HornTuning at(ValueSettings settings) {
        return horn.tuning().with(settings.row(), Math.round(settings.value() / (float) VALUES_PER_NOTE));
    }

    /** Board value of the note {@code notes} away from the one at {@code value}. */
    public static int scroll(int value, int notes) {
        return Mth.clamp(Math.round(value / (float) VALUES_PER_NOTE) + notes, 0, HornTuning.MAX_NOTE) * VALUES_PER_NOTE;
    }

    @Override
    public String formatValue() {
        return horn.tuning().noteName(rootKey());
    }

    @Override
    public ValueSettingsBoard createBoard(Player player, BlockHitResult hit) {
        previewed = null;
        boolean advanced = HornsClientConfig.advancedTuning();
        List<Component> rows = Arrays.stream(HornTuning.Mood.values())
                .<Component>map(m -> Component.translatable(m.translationKey(advanced))).toList();
        return new ValueSettingsBoard(Component.translatable("create_horns.panel.tuning" + (advanced ? ".advanced" : "")),
                HornTuning.MAX_NOTE * VALUES_PER_NOTE, VALUES_PER_NOTE, rows, new ValueSettingsFormatter(s -> {
            HornTuning t = at(s);
            return Component.literal((advanced ? t.scientificName(rootKey()) : t.noteName(rootKey())) + " (" + t.steps() + ")");
        }));
    }

    @Override
    public ValueSettings getValueSettings() {
        HornTuning tuning = horn.tuning();
        return new ValueSettings(tuning.mood().ordinal(), tuning.note() * VALUES_PER_NOTE);
    }

    @Override
    public void setValueSettings(Player player, ValueSettings settings, boolean ctrlDown) {
        if (horn.setTuning(at(settings))) playFeedbackSound(this);
    }

    @Override
    public void newSettingHovered(ValueSettings settings) {
        HornTuning hovered = at(settings);
        if (hovered.equals(previewed)) return;
        previewed = hovered;
        horn.preview(hovered);
    }

    /** A quick click on the panel sounds the horn; holding opens the board. */
    @Override
    public void onShortInteract(Player player, InteractionHand hand, Direction side, BlockHitResult hit) {
        horn.clickController(player);
    }

    // The horn saves its tuning itself, as its note.

    @Override
    public void write(CompoundTag nbt, HolderLookup.Provider registries, boolean clientPacket) {}

    @Override
    public void read(CompoundTag nbt, HolderLookup.Provider registries, boolean clientPacket) {}

    @Override
    public BehaviourType<?> getType() {
        return TYPE;
    }

    @Override
    public int netId() {
        return 1;
    }

    @Override
    public String getClipboardKey() {
        return "HornTuning";
    }
}
