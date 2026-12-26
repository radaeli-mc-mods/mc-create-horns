package com.radaeli.create_horns.tuning;

import java.util.Locale;

/** What sounds a horn that offers the choice ({@code HornDefinition#hasWindMode}). Saved by order. */
public enum HornMode {
    /** The signal, as with every other horn. */
    REDSTONE,
    /** The airspeed of the vehicle that carries it, while the siren is engaged ({@link HornTuning#engaged}). */
    WIND;

    public static HornMode byId(int id) {
        return id == WIND.ordinal() ? WIND : REDSTONE;
    }

    public String translationKey() {
        return "create_horns.mode." + name().toLowerCase(Locale.ROOT);
    }
}
