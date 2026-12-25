package com.radaeli.create_horns.showcase.tuning;

import java.util.Locale;

import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.INamedIconOptions;
import com.simibubi.create.foundation.gui.AllIcons;

import net.minecraft.util.Mth;

/** Options of the top panel: how the horn answers a click or a redstone signal. Saved by order. */
public enum BlastLength implements INamedIconOptions {
    /** One toot per click or rising signal. */
    SHORT(AllIcons.I_PRIORITY_LOW, 4),
    /** Full blast for as long as the signal lasts. */
    NORMAL(AllIcons.I_PRIORITY_HIGH, 18),
    /** Quilling: like {@link #NORMAL}, but the signal strength is the air pressure. */
    EXPRESSIVE(AllIcons.I_PRIORITY_VERY_HIGH, 50);

    private static final float MIN_GAIN = 0.2f;
    /** How flat the lightest pressure plays, in semitones. */
    private static final double MAX_BEND = 2;

    private final AllIcons icon;
    private final int clickTicks;

    BlastLength(AllIcons icon, int clickTicks) {
        this.icon = icon;
        this.clickTicks = clickTicks;
    }

    /** How long a click holds the horn. */
    public int clickTicks() {
        return clickTicks;
    }

    /** Pressure of a click, which has no signal to follow: Expressive demonstrates itself with two swells. */
    public float clickPressure(int age) {
        if (this != EXPRESSIVE) return 1;
        return (float) (0.55 - 0.45 * Math.cos(4 * Math.PI * Mth.clamp(age / (double) clickTicks, 0, 1)));
    }

    /** Volume multiplier for a pressure from 0 to 1. */
    public float gain(float pressure) {
        return this == EXPRESSIVE ? Mth.lerp(pressure, MIN_GAIN, 1) : 1;
    }

    /** Pitch multiplier for a pressure from 0 to 1: a weak blow plays flat. */
    public float bend(float pressure) {
        return this == EXPRESSIVE ? (float) Math.pow(2, -MAX_BEND * Math.pow(1 - pressure, 1.5) / BellTuning.OCTAVE) : 1;
    }

    public static BlastLength byId(int id) {
        return id >= 0 && id < values().length ? values()[id] : NORMAL;
    }

    @Override
    public AllIcons getIcon() {
        return icon;
    }

    @Override
    public String getTranslationKey() {
        return "create_horns_showcase.length." + name().toLowerCase(Locale.ROOT);
    }
}
