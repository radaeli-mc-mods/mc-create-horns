package com.radaeli.create_horns.tuning;

import org.jetbrains.annotations.Nullable;

import com.simibubi.create.foundation.blockEntity.behaviour.BehaviourType;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueBoxTransform;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueSettingsBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueSettingsBoard;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import com.radaeli.create_horns.content.HornBlockEntity;

/**
 * Part of a horn's tuning, set on the tuning screen. It is one of Create's value settings, so Create takes it to the
 * server and copies it with the Clipboard, but it is never active: that would put a panel on the horn.
 */
public final class HornSetting extends BlockEntityBehaviour implements ValueSettingsBehaviour {
    public enum Part {
        /** Mood and note, set together. */
        NOTE("HornTuning"),
        STYLE("HornStyle"),
        MODE("HornMode"),
        /** What a signal does in {@link HornMode#WIND}. */
        SIGNAL("HornSignal");

        private final BehaviourType<HornSetting> type = new BehaviourType<>();
        private final String clipboardKey;

        Part(String clipboardKey) {
            this.clipboardKey = clipboardKey;
        }

        public BehaviourType<HornSetting> type() {
            return type;
        }

        public int netId() {
            return ordinal() + 1;
        }

        public ValueSettings of(HornTuning tuning) {
            return switch (this) {
                case NOTE -> new ValueSettings(tuning.mood().ordinal(), tuning.note());
                case STYLE -> new ValueSettings(0, tuning.style().ordinal());
                case MODE -> new ValueSettings(0, tuning.mode().ordinal());
                case SIGNAL -> new ValueSettings(0, tuning.signalEngages() ? 1 : 0);
            };
        }

        /** Accepts anything, since it reads packets and Clipboards. */
        private HornTuning change(HornTuning tuning, ValueSettings settings) {
            return switch (this) {
                case NOTE -> tuning.with(settings.row(), settings.value());
                case STYLE -> tuning.with(BlastStyle.byId(settings.value()));
                case MODE -> tuning.with(HornMode.byId(settings.value()));
                case SIGNAL -> tuning.withSignalEngages(settings.value() == 1);
            };
        }
    }

    private final HornBlockEntity horn;
    private final Part part;

    public HornSetting(HornBlockEntity horn, Part part) {
        super(horn);
        this.horn = horn;
        this.part = part;
    }

    @Override
    public ValueSettings getValueSettings() {
        return part.of(horn.tuning());
    }

    @Override
    public void setValueSettings(Player player, ValueSettings settings, boolean ctrlDown) {
        if (horn.setTuning(part.change(horn.tuning(), settings))) playFeedbackSound(this);
    }

    @Override
    public BehaviourType<?> getType() {
        return part.type;
    }

    @Override
    public int netId() {
        return part.netId();
    }

    @Override
    public String getClipboardKey() {
        return part.clipboardKey;
    }

    // --- no panel ---

    @Override
    public boolean isActive() {
        return false;
    }

    @Override
    public boolean testHit(Vec3 hit) {
        return false;
    }

    @Override
    public @Nullable ValueBoxTransform getSlotPositioning() {
        return null;
    }

    @Override
    public @Nullable ValueSettingsBoard createBoard(Player player, BlockHitResult hit) {
        return null;
    }
}
