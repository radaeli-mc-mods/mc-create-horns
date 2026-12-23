package com.radaeli.create_horns.showcase.tuning;

import java.util.List;

import com.radaeli.create_horns.api.HornDefinition;
import com.radaeli.create_horns.api.HornRegistry;
import com.radaeli.create_horns.registry.HornDefinitions;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Holds the two panels and the redstone signal. Clicks travel as a block event carrying the settings, so they never
 * race the block sync; a held signal is synced state, so players who arrive later hear it too.
 */
public class TuningBellBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation {
    private TuningPanel tuning;
    private LengthPanel length;
    private int power;
    private HornDefinition horn = HornDefinitions.BRASS_BUGLE;

    public TuningBellBlockEntity(BlockPos pos, BlockState state) {
        super(TuningBell.BLOCK_ENTITY.get(), pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        behaviours.add(tuning = new TuningPanel(this));
        behaviours.add(length = new LengthPanel(this));
    }

    public BellTuning tuning() {
        return tuning.tuning();
    }

    public BlastLength length() {
        return length.get();
    }

    /** The horn this bell sounds like. */
    public HornDefinition horn() {
        return horn;
    }

    public boolean synthesized() {
        return getBlockState().is(TuningBell.SYNTH_BLOCK.get());
    }

    /** Settings of the comparison script, which has no player to use the panels. */
    void setUp(HornDefinition horn, BellTuning tuning, BlastLength length) {
        this.horn = horn;
        this.tuning.value = tuning.encode();
        this.length.value = length.ordinal();
        notifyUpdate();
    }

    /** Redstone signal, 0 to 15. */
    public int power() {
        return power;
    }

    /** A signal is holding the horn, so it sounds until the signal ends. */
    public boolean held() {
        return power > 0 && length() != BlastLength.SHORT;
    }

    @Override
    public void initialize() {
        super.initialize();
        readSignal();
    }

    void readSignal() {
        if (level != null && !level.isClientSide) setPower(level.getBestNeighborSignal(worldPosition));
    }

    public void setPower(int signal) {
        if (signal == power) return;
        boolean rising = power == 0;
        power = signal;
        notifyUpdate();
        if (rising && length() == BlastLength.SHORT) ring();
    }

    @Override
    public void tick() {
        super.tick();
        if (level != null && level.isClientSide && held()) TuningBellSounds.hold(this);
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.putInt("Power", power);
        tag.putString("Horn", horn.id().toString());
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        power = Mth.clamp(tag.getInt("Power"), 0, 15);
        ResourceLocation id = ResourceLocation.tryParse(tag.getString("Horn"));
        HornDefinition saved = id == null ? null : HornRegistry.get(id);
        horn = saved == null ? HornDefinitions.BRASS_BUGLE : saved;
    }

    /** Server side: everyone nearby hears the bell with its current settings, unless a signal already holds it. */
    public void ring() {
        if (level == null || level.isClientSide || held()) return;
        level.blockEvent(worldPosition, getBlockState().getBlock(), length().ordinal(), tuning().encode());
    }

    /** Client side: only the player using the panel hears it. */
    void preview(BellTuning tuning, BlastLength length) {
        if (level != null && level.isClientSide) TuningBellSounds.preview(this, tuning, length);
    }

    @Override
    public boolean triggerEvent(int id, int param) {
        if (level != null && level.isClientSide) {
            TuningBellSounds.ring(this, BellTuning.decode(param), BlastLength.byId(id));
        }
        return true;
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        boolean advanced = TuningConfig.advanced();
        tooltip.add(Component.literal("    ").append(Component.translatable("create_horns_showcase.goggles.tuning",
                Component.translatable(tuning().mood().translationKey(advanced)),
                advanced ? tuning().scientificName() : tuning().noteName(), tuning().steps())));
        tooltip.add(Component.literal("    ").append(Component.translatable("create_horns_showcase.goggles.length",
                Component.translatable(length().getTranslationKey()))));
        tooltip.add(Component.literal("    ").append(Component.translatable("create_horns_showcase.goggles.signal", power)));
        return true;
    }
}
