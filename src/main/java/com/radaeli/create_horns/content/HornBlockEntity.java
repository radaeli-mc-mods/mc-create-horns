package com.radaeli.create_horns.content;

import java.util.List;
import java.util.function.BiConsumer;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.utility.CreateLang;

import com.radaeli.create_horns.api.AudioMode;
import com.radaeli.create_horns.api.HornClientState;
import com.radaeli.create_horns.api.HornDefinition;
import com.radaeli.create_horns.api.HornNote;
import com.radaeli.create_horns.api.HornSource;
import com.radaeli.create_horns.api.HornStateHolder;
import com.radaeli.create_horns.api.HornTrigger;
import com.radaeli.create_horns.api.HornsApi;
import com.radaeli.create_horns.api.PositionResolvers;
import com.radaeli.create_horns.compat.VehicleHornHolds;
import com.radaeli.create_horns.config.HornsClientConfig;
import com.radaeli.create_horns.config.HornsServerConfig;
import com.radaeli.create_horns.registry.ModBlockEntities;
import com.radaeli.create_horns.tuning.BlastStyle;
import com.radaeli.create_horns.tuning.HornTuning;
import com.radaeli.create_horns.tuning.StylePanel;
import com.radaeli.create_horns.tuning.TuningPanel;

/**
 * Block entity of every horn block. Stores the selected note and redstone state on the server and holds the
 * {@link HornClientState} on the client. For two-block horns the {@code back} part is the controller; the
 * {@code front} part delegates to it.
 */
public class HornBlockEntity extends SmartBlockEntity implements HornStateHolder, IHaveGoggleInformation {
    /** Input shorter than this is a pulse: the short cycle plays to its natural end (PRD §4.1). */
    public static final int PULSE_THRESHOLD_TICKS = 5;

    /** Sounds a tuning on the client; does nothing on a dedicated server. */
    private static BiConsumer<HornBlockEntity, HornTuning> previewPlayer = (horn, tuning) -> {};

    private final HornClientState clientState = new HornClientState();
    private int note = -1;
    private boolean powered;
    /** Redstone strength, 0 to 15. Only tunable horns read it. */
    private int signal;
    private long poweredSince;
    private long lastClickTick = Long.MIN_VALUE;

    public HornBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.HORN.get(), pos, state);
    }

    /** Tunable horns get their panels on every part, the others stay plain. Called by the super constructor. */
    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        HornDefinition def = definition();
        if (def == null || !def.isTunable()) return;
        behaviours.add(new TuningPanel(this, def));
        if (def.audioMode() != AudioMode.ONESHOT) behaviours.add(new StylePanel(this));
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
        return note < 0 ? def.defaultNote() : def.noteIndex(note);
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
        if (def.isTunable()) { // tuned on its panels, so the Wrench only sounds it
            click(player);
            return;
        }
        HornSource source = source();
        boolean held = HornsApi.isHeld(server, source);
        if (!held && HornsApi.isActive(server, source)) HornsApi.stop(server, source);

        note = def.nextNote(noteIndex());
        setChanged();
        sendData();
        if (!held) {
            HornsApi.start(server, source, Vec3.atCenterOf(getBlockPos()), def.id(), note, HornTrigger.PREVIEW);
        }
    }

    // --- tuning (only horns whose definition is tunable) ---

    public HornTuning tuning() {
        HornBlockEntity ctrl = controller();
        return ctrl == null ? HornTuning.DEFAULT : HornTuning.decode(ctrl.noteIndex());
    }

    /** Returns whether the tuning changed. A horn held by redstone goes on with the new one. */
    public boolean setTuning(HornTuning tuning) {
        HornBlockEntity ctrl = controller();
        if (ctrl == null || !(level instanceof ServerLevel server) || tuning.equals(ctrl.tuning())) return false;
        ctrl.note = tuning.encode();
        ctrl.setChanged();
        ctrl.sendData();
        if (ctrl.powered) {
            HornsApi.stop(server, ctrl.source());
            if (tuning.style() != BlastStyle.SHORT) ctrl.startHeld(server);
        }
        return true;
    }

    /** Client side: only the player using the panel hears it. */
    public void preview(HornTuning tuning) {
        HornBlockEntity ctrl = controller();
        if (ctrl != null && level != null && level.isClientSide) previewPlayer.accept(ctrl, tuning);
    }

    public static void setPreviewPlayer(BiConsumer<HornBlockEntity, HornTuning> player) {
        previewPlayer = player;
    }

    public void clickController(Player player) {
        HornBlockEntity ctrl = controller();
        if (ctrl != null) ctrl.click(player);
    }

    private void startHeld(ServerLevel server) {
        HornDefinition def = definition();
        if (def == null) return;
        int start = def.isTunable() ? HornTuning.withSignal(noteIndex(), signal) : noteIndex();
        HornsApi.start(server, source(), Vec3.atCenterOf(getBlockPos()), def.id(), start, HornTrigger.HELD);
    }

    /** Strongest signal at the horn's blocks. */
    private int signalStrength(ServerLevel server) {
        int strength = server.getBestNeighborSignal(getBlockPos());
        if (getBlockState().getBlock() instanceof LargeHornBlock) {
            strength = Math.max(strength, server.getBestNeighborSignal(getBlockPos().relative(getBlockState().getValue(LargeHornBlock.FACING))));
        }
        return Math.max(1, strength);
    }

    private void addTuningTooltip(List<Component> tooltip, HornDefinition def) {
        boolean advanced = HornsClientConfig.advancedTuning();
        HornTuning tuning = tuning();
        CreateLang.builder().add(Component.translatable("create_horns.goggles.tuning",
                Component.translatable(tuning.mood().translationKey(advanced)),
                advanced ? tuning.scientificName(def.rootKey()) : tuning.noteName(def.rootKey()), tuning.steps())).forGoggles(tooltip);
        if (def.audioMode() == AudioMode.ONESHOT) return;
        CreateLang.builder().add(Component.translatable("create_horns.goggles.style",
                Component.translatable(tuning.style().getTranslationKey()))).forGoggles(tooltip);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        HornBlockEntity ctrl = controller();
        if (ctrl == null) return false;
        HornDefinition def = ctrl.definition();
        if (def == null) return false;
        if (def.isTunable()) {
            addTuningTooltip(tooltip, def);
            return true;
        }
        HornNote selected = def.note(ctrl.noteIndex());
        CreateLang.translate("generic.pitch", Component.translatable("create_horns.note." + selected.key()))
                .forGoggles(tooltip);
        return true;
    }

    /** Called from neighbour updates with the combined signal of the horn's blocks. */
    public void updateRedstone(boolean hasSignal) {
        if (!(level instanceof ServerLevel server)) return;
        HornDefinition def = definition();
        int strength = def != null && def.isTunable() && hasSignal ? signalStrength(server) : 0;
        if (strength != signal) {
            signal = strength;
            sendData();
        }
        if (hasSignal == powered) return;
        powered = hasSignal;
        setChanged();
        if (def == null) return;
        long now = server.getGameTime();
        if (hasSignal) {
            poweredSince = now;
            startHeld(server);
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
                if (!def.isTunable() || tuning().style() != BlastStyle.SHORT) startHeld(server);
            }
        }
    }

    public boolean isPowered() {
        return powered;
    }

    /** Also redraws the block, unlike Create's version. */
    @Override
    public void sendData() {
        if (level != null) level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    // --- persistence / sync ---

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        if (note >= 0) tag.putInt("Note", note);
        if (signal > 0) tag.putInt("Signal", signal);
        if (!clientPacket) tag.putBoolean("Powered", powered);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        note = tag.contains("Note") ? tag.getInt("Note") : -1;
        powered = tag.getBoolean("Powered");
        signal = tag.getInt("Signal");
        clientState.setSignal(signal);
        HornDefinition def = definition();
        if (def != null && level != null && level.isClientSide) {
            clientState.setNote(noteIndex(), def.note(noteIndex()).pitch());
        }
    }
}
