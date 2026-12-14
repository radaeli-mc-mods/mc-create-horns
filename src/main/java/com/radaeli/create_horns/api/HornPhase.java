package com.radaeli.create_horns.api;

/** Sound/animation state machine phases (PRD §4.2). */
public enum HornPhase {
    IDLE,
    ONESHOT,
    ATTACK,
    SUSTAIN,
    RELEASE;

    private static final HornPhase[] VALUES = values();

    public static HornPhase byId(int id) {
        return id >= 0 && id < VALUES.length ? VALUES[id] : IDLE;
    }

    public boolean isSounding() {
        return this != IDLE;
    }
}
