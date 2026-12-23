package com.radaeli.create_horns.tuning;

import com.simibubi.create.foundation.blockEntity.behaviour.BehaviourType;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollOptionBehaviour;

import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.BlockHitResult;

import com.radaeli.create_horns.content.HornBlockEntity;

/** How the horn answers a click or a signal, below its tuning. */
public class StylePanel extends ScrollOptionBehaviour<BlastStyle> {
    public static final BehaviourType<StylePanel> TYPE = new BehaviourType<>();

    private final HornBlockEntity horn;

    public StylePanel(HornBlockEntity horn) {
        super(BlastStyle.class, Component.translatable("create_horns.panel.style"), horn, new PanelSlot(PanelSlot.Half.LOWER));
        this.horn = horn;
        requiresWrench();
    }

    @Override
    public BlastStyle get() {
        return horn.tuning().style();
    }

    @Override
    public int getValue() {
        return get().ordinal();
    }

    @Override
    public ValueSettings getValueSettings() {
        return new ValueSettings(0, getValue());
    }

    @Override
    public void setValueSettings(Player player, ValueSettings settings, boolean ctrlDown) {
        if (horn.setTuning(horn.tuning().with(BlastStyle.byId(settings.value())))) playFeedbackSound(this);
    }

    @Override
    public void newSettingHovered(ValueSettings settings) {
        horn.preview(horn.tuning().with(BlastStyle.byId(settings.value())));
    }

    @Override
    public void onShortInteract(Player player, InteractionHand hand, Direction side, BlockHitResult hit) {
        horn.clickController(player);
    }

    // The horn saves its style itself, as part of its note.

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
        return 2;
    }

    @Override
    public String getClipboardKey() {
        return "HornStyle";
    }
}
