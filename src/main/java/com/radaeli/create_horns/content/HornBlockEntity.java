package com.radaeli.create_horns.content;

import java.util.List;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.foundation.utility.CreateLang;

import com.radaeli.create_horns.api.HornClientState;
import com.radaeli.create_horns.api.HornDefinition;
import com.radaeli.create_horns.api.HornNote;
import com.radaeli.create_horns.api.HornSource;
import com.radaeli.create_horns.api.HornStateHolder;
import com.radaeli.create_horns.api.HornTrigger;
import com.radaeli.create_horns.api.HornsApi;
import com.radaeli.create_horns.api.PositionResolvers;
import com.radaeli.create_horns.compat.VehicleHornHolds;
import com.radaeli.create_horns.config.HornsServerConfig;
import com.radaeli.create_horns.registry.ModBlockEntities;

/**
 * Block entity of every horn block. Stores the selected note and redstone state on the server and holds the
 * {@link HornClientState} on the client. For two-block horns the {@code back} part is the controller; the
 * {@code front} part delegates to it.
 */
public class HornBlockEntity extends BlockEntity implements HornStateHolder, IHaveGoggleInformation {
    /** Input shorter than this is a pulse: the short cycle plays to its natural end (PRD §4.1). */
    public static final int PULSE_THRESHOLD_TICKS = 5;

    private final HornClientState clientState = new HornClientState();
    private int note = -1;
    private boolean powered;
    private long poweredSince;
    private long lastClickTick = Long.MIN_VALUE;

    public HornBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.HORN.get(), pos, state);
    }

    public @Nullable HornDefinition definition() {
        Block block = getBlockState().getBlock();
        return block instanceof HornDefinitionHolder holder ? holder.hornDefinition() : null;
    }

    /** Position of the block entity that owns the horn logic (differs for the front part of a two-block horn). */
    public BlockPos controllerPos() {
        return getBlockState().getBlock() instanceof LargeHornBlock ? LargeHornBlock.backPos(getBlockPos(), getBlockState()) : getBlockPos();
    }

    public @Nullable HornBlockEntity controller() {
        BlockPos pos = controllerPos();
        if (pos.equals(getBlockPos())) return this;
        return level != null && level.getBlockEntity(pos) instanceof HornBlockEntity be ? be : null;
    }

    public HornSource source() {
        return PositionResolvers.blockSource(level, controllerPos());
    }

    public int noteIndex() {
        HornDefinition def = definition();
        if (def == null) return 0;
        return note < 0 ? def.defaultNote() : Math.floorMod(note, def.notes().size());
    }

    @Override
    public HornClientState hornClientState() {
        HornBlockEntity controller = controller();
        return controller == null || controller == this ? clientState : controller.clientState;
    }

    // --- server logic ---

    /** Right-click with anything but the Wrench. */
    public boolean click(Player player) {
        if (!(level instanceof ServerLevel server)) return false;
        HornDefinition def = definition();
        if (def == null) return false;
        long now = server.getGameTime();
        int cooldown = HornsServerConfig.SPEC.isLoaded() ? HornsServerConfig.CLICK_COOLDOWN_TICKS.get() : 4;
        if (lastClickTick != Long.MIN_VALUE && now >= lastClickTick && now - lastClickTick < cooldown) return true;
        boolean played = HornsApi.start(server, source(), Vec3.atCenterOf(getBlockPos()), def.id(), noteIndex(), HornTrigger.CLICK);
        if (played) lastClickTick = now;
        return played;
    }

    /** Wrench (not sneaking): interrupt any preview/tap cycle, advance to the next note, then preview it. */
    public void cycleNote(@Nullable Player player) {
        if (!(level instanceof ServerLevel server)) return;
        HornDefinition def = definition();
        if (def == null) return;
        HornSource source = source();
        boolean held = HornsApi.isHeld(server, source);
        if (!held && HornsApi.isActive(server, source)) HornsApi.stop(server, source);

        note = (noteIndex() + 1) % def.notes().size();
        setChanged();
        sendData();
        if (!held) {
            HornsApi.start(server, source, Vec3.atCenterOf(getBlockPos()), def.id(), note, HornTrigger.PREVIEW);
        }
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        HornBlockEntity ctrl = controller();
        if (ctrl == null) return false;
        HornDefinition def = ctrl.definition();
        if (def == null) return false;
        HornNote selected = def.note(ctrl.noteIndex());
        CreateLang.translate("generic.pitch", Component.translatable("create_horns.note." + selected.key()))
                .forGoggles(tooltip);
        return true;
    }

    /** Called from neighbour updates with the combined signal of the horn's blocks. */
    public void updateRedstone(boolean hasSignal) {
        if (!(level instanceof ServerLevel server) || hasSignal == powered) return;
        HornDefinition def = definition();
        powered = hasSignal;
        setChanged();
        if (def == null) return;
        long now = server.getGameTime();
        if (hasSignal) {
            poweredSince = now;
            HornsApi.start(server, source(), Vec3.atCenterOf(getBlockPos()), def.id(), noteIndex(), HornTrigger.HELD);
        } else {
            HornSource source = source();
            if (!VehicleHornHolds.isHeld(server, source)) {
                HornsApi.release(server, source, now - poweredSince < PULSE_THRESHOLD_TICKS);
            }
        }
    }

    @Override
    public void onLoad() {
        super.onLoad();
        // A horn saved while held by redstone resumes sounding when its chunk loads.
        if (powered && level instanceof ServerLevel server && controllerPos().equals(getBlockPos())) {
            HornDefinition def = definition();
            if (def != null && !HornsApi.isActive(server, source())) {
                poweredSince = server.getGameTime() - PULSE_THRESHOLD_TICKS;
                HornsApi.start(server, source(), Vec3.atCenterOf(getBlockPos()), def.id(), noteIndex(), HornTrigger.HELD);
            }
        }
    }

    public boolean isPowered() {
        return powered;
    }

    private void sendData() {
        if (level != null) level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    // --- persistence / sync ---

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (note >= 0) tag.putInt("Note", note);
        tag.putBoolean("Powered", powered);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        note = tag.contains("Note") ? tag.getInt("Note") : -1;
        powered = tag.getBoolean("Powered");
        HornDefinition def = definition();
        if (def != null && level != null && level.isClientSide) {
            clientState.setNote(noteIndex(), def.note(noteIndex()).pitch());
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        if (note >= 0) tag.putInt("Note", note);
        return tag;
    }

    @Override
    public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
