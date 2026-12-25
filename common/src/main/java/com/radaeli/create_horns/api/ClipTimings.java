package com.radaeli.create_horns.api;

/** Lengths of a horn's clips in ticks, on its recorded note. */
public interface ClipTimings {
    int oneshotTicks();

    int startTicks();

    int endTicks();
}
