package com.radaeli.create_horns.content;

import java.util.List;
import java.util.Locale;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;

import com.simibubi.create.foundation.utility.CreateLang;

import com.radaeli.create_horns.api.HornClientState;
import com.radaeli.create_horns.api.HornDefinition;
import com.radaeli.create_horns.api.HornMath;
import com.radaeli.create_horns.api.HornSource;
import com.radaeli.create_horns.api.HornsApi;
import com.radaeli.create_horns.api.PositionResolver;
import com.radaeli.create_horns.api.PositionResolvers;
import com.radaeli.create_horns.api.WindCurve;
import com.radaeli.create_horns.tuning.HornMode;
import com.radaeli.create_horns.tuning.HornTuning;

/**
 * A siren that sounds with its signal, like any horn, or, set to {@link HornMode#WIND}, that a signal arms and the
 * airspeed sounds. The level of the {@link WindCurve} then stands in for the strength of the signal, in {@link #signal},
 * and it always plays as an Expressive one.
 *
 * <p>The propeller needs open air. That is looked at once when the vehicle sets off, and again only after a block next to
 * the siren or its signal changed.
 */
public class WindSirenBlockEntity extends HornBlockEntity {
    /** Whether the propeller also turns while the siren is disarmed. */
    private static final boolean SPINS_DISARMED = true;
    /** Blocks in front of the siren that have to be open. */
    static final int OPEN_BLOCKS = 16;
    /** Average side, in blocks, from which a block is in the way: panes and slabs are, fences, levers and links are not. */
    private static final double SOLID_SIZE = 0.7;
    /** Airspeed at which the vehicle has set off, and the one at which it has stopped. */
    private static final double SET_OFF = 2, STOPPED = 1;
    /** The least ticks between two looks at the surroundings, and between two levels. */
    private static final int LOOK_INTERVAL = 20, LEVEL_INTERVAL = 4;
    /** Share of the difference in airspeed taken over per tick, so that a jolt of the vehicle does not sound. */
    private static final double SMOOTHING = 0.3;

    private double wind;
    private boolean moving;
    private boolean obstructed;
    /** The surroundings may have changed since the last look. */
    private boolean unseen = true;
    private long nextLook;
    private long nextLevel;

    public WindSirenBlockEntity(BlockPos pos, BlockState state) {
        super(pos, state);
    }

    private boolean windMode() {
        HornDefinition def = definition();
        return def != null && def.soundsWithWind(noteIndex());
    }

    /** Every tick, on both sides. */
    void tickWind() {
        if (level == null) return;
        if (!windMode()) {
            if (level.isClientSide) hornClientState().setWind(HornClientState.NO_WIND);
        } else if (level.isClientSide) {
            boolean turns = !obstructed && (SPINS_DISARMED || powered);
            hornClientState().setWind(turns ? (float) Math.max(0, airspeed()) : 0);
        } else if (level instanceof ServerLevel server) {
            double now = HornMath.clamp(airspeed(), 0, WindCurve.FULL);
            wind += (now - wind) * SMOOTHING;
            if (Math.abs(now - wind) < 0.05) wind = now; // or a steady 35 would never quite reach the top level
            lookAround(server.getGameTime());
            play(server);
        }
    }

    /** Blocks per second towards where the siren points; 0 for one that is not on a vehicle. */
    private double airspeed() {
        HornSource source = source();
        if (HornSource.BLOCK.equals(source.kind())) return 0;
        PositionResolver resolver = PositionResolvers.get(source.kind());
        return resolver == null ? 0 : resolver.airspeed(level, source);
    }

    private void play(ServerLevel server) {
        int next = powered && !obstructed ? WindCurve.level(wind, signal) : 0;
        if (next == signal) return;
        long now = server.getGameTime();
        if (next > 0 && signal > 0 && now < nextLevel) return;
        nextLevel = now + LEVEL_INTERVAL;
        boolean sounding = signal > 0;
        signal = next;
        sendData();
        if (!sounding) startHeld(server);
        else if (next == 0) HornsApi.release(server, source(), false);
    }

    // --- open air ---

    private void lookAround(long now) {
        boolean setOff = !moving && wind > SET_OFF;
        moving = setOff || moving && wind > STOPPED;
        unseen |= setOff;
        if (!moving || !unseen || now < nextLook) return;
        unseen = false;
        nextLook = now + LOOK_INTERVAL;
        boolean found = isObstructed();
        if (found == obstructed) return;
        obstructed = found;
        setChanged();
        sendData();
    }

    /** Whether something is next to the propeller or in front of it. Only sees the blocks of its own vehicle. */
    private boolean isObstructed() {
        Direction facing = getBlockState().getValue(HornBlock.FACING);
        for (Direction side : Direction.values()) {
            if (side.getAxis() != facing.getAxis() && isSolid(getBlockPos().relative(side))) return true;
        }
        for (int i = 1; i <= OPEN_BLOCKS; i++) {
            BlockPos pos = getBlockPos().relative(facing, i);
            if (!level.isLoaded(pos)) return false;
            if (isSolid(pos)) return true;
        }
        return false;
    }

    private boolean isSolid(BlockPos pos) {
        if (!level.isLoaded(pos)) return false;
        VoxelShape shape = level.getBlockState(pos).getCollisionShape(level, pos);
        if (shape.isEmpty()) return false;
        AABB box = shape.bounds();
        return box.getXsize() + box.getYsize() + box.getZsize() >= 3 * SOLID_SIZE;
    }

    // --- in place of what other horns do ---

    /** Another mode starts over, silent, and then reads the signal for itself. */
    @Override
    public boolean setTuning(HornTuning tuning) {
        boolean before = windMode();
        boolean changed = super.setTuning(tuning);
        if (before != windMode() && level instanceof ServerLevel server) {
            HornsApi.stop(server, source());
            signal = 0;
            wind = 0;
            moving = obstructed = powered = false;
            updateRedstone(server.hasNeighborSignal(getBlockPos()));
            sendData();
        }
        return changed;
    }

    /** With the wind, the signal only arms the siren. Also called when any block next to it changes. */
    @Override
    public void updateRedstone(boolean hasSignal) {
        if (!windMode()) {
            super.updateRedstone(hasSignal);
            return;
        }
        if (!(level instanceof ServerLevel)) return;
        unseen = true;
        if (hasSignal == powered) return;
        powered = hasSignal;
        setChanged();
        sendData();
    }

    @Override
    boolean heldByInput() {
        return windMode() ? signal > 0 : super.heldByInput();
    }

    @Override
    public boolean click(Player player) {
        return !windMode() && super.click(player);
    }

    /** Destroyed or unloaded: nothing would end the blast. */
    @Override
    public void invalidate() {
        if (signal > 0 && windMode() && level instanceof ServerLevel server) {
            signal = 0;
            HornsApi.stop(server, source());
        }
        super.invalidate();
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        super.addToGoggleTooltip(tooltip, isPlayerSneaking);
        if (PositionResolvers.hasBlockVehicles()) {
            add(tooltip, Component.translatable("create_horns.goggles.siren.mode", Component.translatable(tuning().mode().translationKey())));
        }
        if (!windMode()) return true;
        add(tooltip, Component.translatable("create_horns.goggles.siren." + (powered ? "armed" : "disarmed")));
        add(tooltip, Component.translatable("create_horns.goggles.siren.airspeed", String.format(Locale.ROOT, "%.1f", airspeed())));
        if (obstructed) add(tooltip, Component.translatable("create_horns.goggles.siren.obstructed").withStyle(ChatFormatting.RED));
        return true;
    }

    private static void add(List<Component> tooltip, Component line) {
        CreateLang.builder().add(line).forGoggles(tooltip);
    }

    @Override
    protected void save(CompoundTag tag, boolean clientPacket) {
        super.save(tag, clientPacket);
        if (!windMode()) return;
        if (clientPacket) tag.putBoolean("Powered", powered);
        else tag.remove("Signal"); // the wind of the moment
        tag.putBoolean("Obstructed", obstructed);
    }

    @Override
    protected void load(CompoundTag tag, boolean clientPacket) {
        super.load(tag, clientPacket);
        obstructed = tag.getBoolean("Obstructed");
    }
}
