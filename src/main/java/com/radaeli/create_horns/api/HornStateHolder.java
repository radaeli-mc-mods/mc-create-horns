package com.radaeli.create_horns.api;

/** Implemented by block entities (and later contraption/sublevel stand-ins) that carry a {@link HornClientState}. */
public interface HornStateHolder {
    HornClientState hornClientState();
}
