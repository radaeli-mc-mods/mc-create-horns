package com.radaeli.create_horns.api;

/** How a horn's audio is split into clips (PRD §4.2 / §6.1). */
public enum AudioMode {
    /** A single {@code horn.<id>.oneshot} clip: {@code IDLE -> ONESHOT -> IDLE}. */
    ONESHOT,
    /** {@code horn.<id>.start}, {@code .loop} and {@code .end}: {@code IDLE -> ATTACK -> SUSTAIN -> RELEASE -> IDLE}. */
    THREE_PART
}
