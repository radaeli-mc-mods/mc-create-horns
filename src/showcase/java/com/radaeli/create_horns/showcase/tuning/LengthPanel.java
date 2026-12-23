package com.radaeli.create_horns.showcase.tuning;

import com.simibubi.create.foundation.blockEntity.behaviour.BehaviourType;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollOptionBehaviour;

import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.BlockHitResult;

/** How the horn answers a click or a signal, on top of the bell. */
public class LengthPanel extends ScrollOptionBehaviour<BlastLength> {
    public static final BehaviourType<LengthPanel> TYPE = new BehaviourType<>();
    static final int NET_ID = 2;
    private static final String KEY = "Length";

    private final TuningBellBlockEntity bell;

    LengthPanel(TuningBellBlockEntity bell) {
        super(BlastLength.class, Component.translatable("create_horns_showcase.panel.length"), bell, new PanelSlot(true));
        this.bell = bell;
        requiresWrench();
        value = BlastLength.NORMAL.ordinal();
    }

    @Override
    public void newSettingHovered(ValueSettings settings) {
        bell.preview(bell.tuning(), BlastLength.byId(settings.value()));
    }

    @Override
    public void onShortInteract(Player player, InteractionHand hand, Direction side, BlockHitResult hit) {
        bell.ring();
    }

    @Override
    public void write(CompoundTag nbt, HolderLookup.Provider registries, boolean clientPacket) {
        nbt.putInt(KEY, value);
    }

    @Override
    public void read(CompoundTag nbt, HolderLookup.Provider registries, boolean clientPacket) {
        value = (nbt.contains(KEY) ? BlastLength.byId(nbt.getInt(KEY)) : BlastLength.NORMAL).ordinal();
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
        return "HornLength";
    }
}
