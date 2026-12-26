package com.radaeli.create_horns.content;

import java.util.List;
import java.util.Locale;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;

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
 * A siren that sounds with its signal, like any horn, or, set to {@link HornMode#WIND}, with the airspeed while it is
 * engaged. A signal then disengages it, or engages it if it is tuned so ({@link HornTuning#engaged}). The level of the
 * {@link WindCurve} stands in for the strength of the signal, in {@link #signal}, and it always plays as an Expressive one.
 */
public class WindSirenBlockEntity extends HornBlockEntity {
    /** Whether the propeller also turns while the siren is disengaged. */
    private static final boolean SPINS_DISENGAGED = true;
    /** The least ticks between two levels. */
    private static final int LEVEL_INTERVAL = 4;
    /** Share of the difference in airspeed taken over per tick, so that a jolt of the vehicle does not sound. */
    private static final double SMOOTHING = 0.3;

    private double wind;
    private long nextLevel;

    public WindSirenBlockEntity(BlockPos pos, BlockState state) {
        super(pos, state);
    }

    private boolean windMode() {
        HornDefinition def = definition();
        return def != null && def.soundsWithWind(noteIndex());
    }

    private boolean engaged() {
        return tuning().engaged(powered);
    }

    /** Every tick, on both sides. */
    void tickWind() {
        if (level == null) return;
        if (!windMode()) {
            if (level.isClientSide) hornClientState().setWind(HornClientState.NO_WIND);
        } else if (level.isClientSide) {
            boolean turns = SPINS_DISENGAGED || engaged();
            hornClientState().setWind(turns ? (float) Math.max(0, airspeed()) : 0);
        } else if (level instanceof ServerLevel server) {
            double now = HornMath.clamp(airspeed(), 0, WindCurve.FULL);
            wind += (now - wind) * SMOOTHING;
            if (Math.abs(now - wind) < 0.05) wind = now; // or a steady 35 would never quite reach the top level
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
        int next = engaged() ? WindCurve.level(wind, signal) : 0;
        if (next == signal) return;
        long now = server.getGameTime();
        if (next > 0 && signal > 0 && now < nextLevel) return;
        nextLevel = now + LEVEL_INTERVAL;
        boolean sounding = signal > 0;
        signal = next;
        sendData();
        if (!sounding) startHeld(server);
        else if (next == 0) HornsApi.release(server, source(), false);
        else HornsApi.setSignal(server, source(), next);
    }

    // --- in place of what other horns do ---

    /** Another mode starts over, silent, and then reads the signal for itself. */
    @Override
    public boolean setTuning(HornTuning tuning) {
        boolean before = windMode();
        if (before && signal > 0 && !tuning.engaged(powered) && level instanceof ServerLevel server) {
            signal = 0; // winds down, instead of starting over with the new tuning
            HornsApi.release(server, source(), false);
        }
        boolean changed = super.setTuning(tuning);
        if (before != windMode() && level instanceof ServerLevel server) {
            HornsApi.stop(server, source());
            signal = 0;
            wind = 0;
            powered = false;
            updateRedstone(server.hasNeighborSignal(getBlockPos()));
            sendData();
        }
        return changed;
    }

    /** With the wind, the signal only engages or disengages the siren. Also called when any block next to it changes. */
    @Override
    public void updateRedstone(boolean hasSignal) {
        if (!windMode()) {
            super.updateRedstone(hasSignal);
            return;
        }
        if (!(level instanceof ServerLevel) || hasSignal == powered) return;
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
        add(tooltip, Component.translatable("create_horns.goggles.siren." + (engaged() ? "engaged" : "disengaged")));
        add(tooltip, Component.translatable("create_horns.goggles.siren.airspeed", String.format(Locale.ROOT, "%.1f", airspeed())));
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
    }
}
