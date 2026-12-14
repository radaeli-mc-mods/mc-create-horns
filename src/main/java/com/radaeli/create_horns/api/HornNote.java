package com.radaeli.create_horns.api;

/**
 * One selectable tuning of a horn. The same clips are played with {@code pitch} applied
 * (Minecraft clamps pitch to 0.5..2.0).
 *
 * @param key   lang suffix; shown as {@code create_horns.note.<key>}
 * @param pitch playback pitch multiplier
 */
public record HornNote(String key, float pitch) {
    public static HornNote of(String key, float pitch) {
        return new HornNote(key, pitch);
    }
}
