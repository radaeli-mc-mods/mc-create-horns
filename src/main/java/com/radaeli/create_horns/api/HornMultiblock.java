package com.radaeli.create_horns.api;

/** Placement footprint of a horn block. */
public enum HornMultiblock {
    /** One block, 6-way {@code facing} + {@code waterlogged}. */
    SINGLE,
    /** Two blocks in line: {@code horizontal_facing} + {@code part=back|front}; breaking one breaks both. */
    TWO_BLOCK
}
