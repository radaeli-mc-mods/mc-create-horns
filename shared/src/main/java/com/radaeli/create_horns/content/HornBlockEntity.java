package com.radaeli.create_horns.content;

import java.util.List;
import java.util.function.Consumer;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.utility.CreateLang;

import com.radaeli.create_horns.api.AudioMode;
import com.radaeli.create_horns.api.HornClientState;
import com.radaeli.create_horns.api.HornDefinition;
import com.radaeli.create_horns.api.HornMultiblock;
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
import com.radaeli.create_horns.tuning.HornSetting;
import com.radaeli.create_horns.tuning.HornTuning;

/**
 * Block entity of every horn block. Stores the selected note and redstone state on the server and holds the
 * {@link HornClientState} on the client. For two-block horns the {@code back} part is the controller; the
 * {@code front} part delegates to it.
 */
public class HornBlockEntity extends HornBlockEntityBase implements HornStateHolder, IHaveGoggleInformation {
    /** Input shorter than this is a pulse: the short cycle plays to its natural end (PRD §4.1). */
    public static final int PULSE_THRESHOLD_TICKS = 5;

    /** Set by the client. */
    private static Consumer<HornBlockEntity> tuningScreen = horn -> {};

    private final HornClientState clientState = new HornClientState();
    private int note = -1;
    boolean powered;
    /** Redstone strength, 0 to 15. Only tunable horns read it. */
    int signal;
    private long poweredSince;
    private long lastClickTick = Long.MIN_VALUE;

    public HornBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.HORN.get(), pos, state);
    }

    /** Tunable horns get their settings on every part. Called by the super constructor. */
    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        HornDefinition def = definition();
        if (def == null || !def.isTunable()) return;
        behaviours.add(new HornSetting(this, HornSetting.Part.NOTE));
        if (def.audioMode() != AudioMode.ONESHOT) behaviours.add(new HornSetting(this, HornSetting.Part.STYLE));
        if (def.hasWindMode()) {
            behaviours.add(new HornSetting(this, HornSetting.Part.MODE));
            behaviours.add(new HornSetting(this, HornSetting.Part.SIGNAL));
        }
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

    /** Wrench (not sneaking), on both sides: opens the tuning screen, or selects the next note of a horn without tuning. */
    public void useWrench() {
        HornDefinition def = definition();
        if (def == null || level == null) return;
        if (!def.isTunable()) cycleNote();
        else if (level.isClientSide) tuningScreen.accept(this);
    }

    /** Interrupts any preview/tap cycle, advances to the next note, then previews it. */
    private void cycleNote() {
        if (!(level instanceof ServerLevel server)) return;
        HornDefinition def = definition();
        if (def == null) return;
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
        if (ctrl.heldByInput()) {
            HornsApi.stop(server, ctrl.source());
            HornDefinition def = ctrl.definition();
            if (def != null && !def.tootsOnce(def.soundingNote(ctrl.noteIndex()))) ctrl.startHeld(server);
        }
        return true;
    }

    public static void setTuningScreen(Consumer<HornBlockEntity> screen) {
        tuningScreen = screen;
    }

    /** Whether the horn's own input keeps it sounding. */
    boolean heldByInput() {
        return powered;
    }

    void startHeld(ServerLevel server) {
        HornDefinition def = definition();
        if (def == null) return;
        int note = def.soundingNote(noteIndex());
        int start = def.isTunable() ? HornTuning.withSignal(note, signal) : note;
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

    /** Mood and note, named as the client config says. */
    public MutableComponent tuningText(HornDefinition def) {
        boolean advanced = HornsClientConfig.advancedTuning();
        HornTuning tuning = tuning();
        return Component.translatable("create_horns.goggles.tuning", Component.translatable(tuning.mood().translationKey(advanced)),
                advanced ? tuning.scientificName(def.rootKey()) : tuning.noteName(def.rootKey()), tuning.steps());
    }

    private void addTuningTooltip(List<Component> tooltip, HornDefinition def) {
        CreateLang.builder().add(tuningText(def)).forGoggles(tooltip);
        if (def.audioMode() == AudioMode.ONESHOT || def.soundsWithWind(noteIndex())) return;
        CreateLang.builder().add(Component.translatable("create_horns.goggles.style",
                Component.translatable(tuning().style().translationKey()))).forGoggles(tooltip);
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
            HornsApi.setSignal(server, source(), signal);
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
        if (heldByInput() && level instanceof ServerLevel server && controllerPos().equals(getBlockPos())) {
            HornDefinition def = definition();
            if (def != null && !HornsApi.isActive(server, source())) {
                poweredSince = server.getGameTime() - PULSE_THRESHOLD_TICKS;
                if (!def.tootsOnce(noteIndex())) startHeld(server);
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

    // --- drawing ---

    @Override
    protected AABB createRenderBoundingBox() {
        AABB box = new AABB(getBlockPos());
        HornDefinition def = definition();
        BlockState state = getBlockState();
        if (def != null && def.multiblock() == HornMultiblock.TWO_BLOCK && state.hasProperty(LargeHornBlock.FACING)) {
            // the back part draws the bell, which reaches through the front block
            box = box.expandTowards(Vec3.atLowerCornerOf(state.getValue(LargeHornBlock.FACING).getNormal()));
        }
        return box.inflate(def == null ? 0.0625 : Math.max(0.0625, def.reach()));
    }

    /** Create keeps the box, which turns with the horn. */
    @Override
    @SuppressWarnings("deprecation")
    public void setBlockState(BlockState state) {
        super.setBlockState(state);
        invalidateRenderBoundingBox();
    }

    // --- persistence / sync ---

    @Override
    protected void save(CompoundTag tag, boolean clientPacket) {
        HornDefinition def = definition();
        if (note >= 0 && def != null) def.saveNote(tag, note);
        if (signal > 0) tag.putInt("Signal", signal);
        if (!clientPacket) tag.putBoolean("Powered", powered);
    }

    @Override
    protected void load(CompoundTag tag, boolean clientPacket) {
        HornDefinition def = definition();
        note = def == null ? -1 : def.savedNote(tag);
        powered = tag.getBoolean("Powered");
        signal = tag.getInt("Signal");
        clientState.setSignal(signal);
        if (def != null && level != null && level.isClientSide) {
            clientState.setNote(noteIndex(), def.note(noteIndex()).pitch());
        }
    }
}
