package com.radaeli.create_horns.content;

import java.util.Locale;

import net.minecraft.util.StringRepresentable;

/** Part of a two-block horn: {@code back} = chamber/diaphragm (controller), {@code front} = mouth. */
public enum HornPart implements StringRepresentable {
    BACK,
    FRONT;

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
