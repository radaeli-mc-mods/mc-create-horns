package com.radaeli.create_horns.showcase.tuning;

import java.util.Arrays;
import java.util.List;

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

/** Rows are moods (chords in the advanced panel), columns are notes, so one drag picks both; every hovered cell is heard before it is chosen. */
public class TuningPanel extends ScrollValueBehaviour {
    public static final BehaviourType<TuningPanel> TYPE = new BehaviourType<>();
    static final int NET_ID = 1;
    private static final String KEY = "Tuning";
    /**
     * Board values per note. Create draws 2 px per value plus 4 px per marker, so 4 values and one marker give each
     * note a 12 px target instead of 2, and the whole track still fits at the largest usual GUI scale.
     */
    public static final int VALUES_PER_NOTE = 4;

    private final TuningBellBlockEntity bell;
    /** Last tuning previewed on the open board, so moving inside a note does not play it again. */
    private BellTuning previewed;

    TuningPanel(TuningBellBlockEntity bell) {
        super(Component.translatable("create_horns_showcase.panel.tuning"), bell, new PanelSlot(false));
        this.bell = bell;
        between(0, BellTuning.of(Integer.MAX_VALUE, BellTuning.MAX_NOTE).encode());
        requiresWrench();
        withFormatter(v -> BellTuning.decode(v).noteName());
        value = BellTuning.DEFAULT.encode();
    }

    BellTuning tuning() {
        return BellTuning.decode(value);
    }

    private static BellTuning at(ValueSettings settings) {
        return BellTuning.of(settings.row(), Math.round(settings.value() / (float) VALUES_PER_NOTE));
    }

    /** Board value of the note {@code notes} away from the one at {@code value}. */
    public static int scroll(int value, int notes) {
        return Mth.clamp(Math.round(value / (float) VALUES_PER_NOTE) + notes, 0, BellTuning.MAX_NOTE) * VALUES_PER_NOTE;
    }

    @Override
    public ValueSettingsBoard createBoard(Player player, BlockHitResult hit) {
        previewed = null;
        boolean advanced = TuningConfig.advanced();
        List<Component> rows = Arrays.stream(BellTuning.Mood.values())
                .<Component>map(m -> Component.translatable(m.translationKey(advanced))).toList();
        return new ValueSettingsBoard(Component.translatable("create_horns_showcase.panel.tuning" + (advanced ? ".advanced" : "")), BellTuning.MAX_NOTE * VALUES_PER_NOTE, VALUES_PER_NOTE, rows, new ValueSettingsFormatter(s -> {
            BellTuning t = at(s);
            return Component.literal((advanced ? t.scientificName() : t.noteName()) + " (" + t.steps() + ")");
        }));
    }

    @Override
    public ValueSettings getValueSettings() {
        return new ValueSettings(tuning().mood().ordinal(), tuning().note() * VALUES_PER_NOTE);
    }

    @Override
    public void setValueSettings(Player player, ValueSettings settings, boolean ctrlDown) {
        BellTuning chosen = at(settings);
        if (chosen.equals(tuning())) return;
        setValue(chosen.encode());
        playFeedbackSound(this);
    }

    @Override
    public void newSettingHovered(ValueSettings settings) {
        BellTuning hovered = at(settings);
        if (hovered.equals(previewed)) return;
        previewed = hovered;
        bell.preview(hovered, bell.length());
    }

    /** A quick click on the panel rings the bell; holding opens the board. */
    @Override
    public void onShortInteract(Player player, InteractionHand hand, Direction side, BlockHitResult hit) {
        bell.ring();
    }

    // Own keys: both panels would otherwise share ScrollValueBehaviour's.

    @Override
    public void write(CompoundTag nbt, HolderLookup.Provider registries, boolean clientPacket) {
        nbt.putInt(KEY, value);
    }

    @Override
    public void read(CompoundTag nbt, HolderLookup.Provider registries, boolean clientPacket) {
        value = (nbt.contains(KEY) ? BellTuning.decode(nbt.getInt(KEY)) : BellTuning.DEFAULT).encode();
    }

    @Override
    public BehaviourType<?> getType() {
        return TYPE;
    }

    @Override
    public int netId() {
        return NET_ID;
    }

    @Override
    public String getClipboardKey() {
        return "HornTuning";
    }
}
