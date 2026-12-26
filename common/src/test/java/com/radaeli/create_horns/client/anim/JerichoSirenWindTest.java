package com.radaeli.create_horns.client.anim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.joml.Vector3f;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.radaeli.create_horns.api.HornClientState;

/** Covers matrix ID VENTO-02. */
class JerichoSirenWindTest {
    private final JerichoSirenAnimator animator = new JerichoSirenAnimator();
    private final EnvelopeProgress state = new EnvelopeProgress(); // idle: the siren is silent

    /** Degrees that the propeller turns in the next tick. */
    private float turn(float wind) {
        state.wind = wind;
        animator.tick(state);
        Vector3f from = tip(0), to = tip(1);
        return (float) Math.toDegrees(from.angle(to));
    }

    private Vector3f tip(float partialTick) {
        return animator.pose(state, partialTick)[JerichoSirenAnimator.PROPELLER].transformPosition(new Vector3f(0.5f, 1.5f, 0.125f))
                .sub(0.5f, 0.5f, 0.125f);
    }

    private float settled(float wind) {
        for (int i = 0; i < 300; i++) turn(wind);
        return turn(wind);
    }

    @Test
    @DisplayName("VENTO-02: the propeller turns with the airspeed while the siren is silent, up to 256 RPM at 35 blocks/s")
    void followsTheWind() {
        assertTrue(animator.isAtRest());
        float top = 256 * 6 / 20f;
        assertEquals(top / 7, settled(5), 0.2f);
        assertEquals(top / 2, settled(17.5f), 0.2f);
        assertEquals(top, settled(35), 0.2f);
        assertEquals(top, settled(80), 0.2f);
    }

    @Test
    @DisplayName("VENTO-02: it runs out by itself when the wind stops, and then rests")
    void runsOut() {
        settled(35);
        float last = Float.MAX_VALUE;
        int ticks = 0;
        while (!animator.isAtRest()) {
            float turn = turn(0);
            assertTrue(turn <= last + 0.05f, "it never speeds up");
            last = turn;
            assertTrue(++ticks < 200, "it stops");
        }
        assertTrue(ticks > 40, "not at once: " + ticks);
        turn(0);
        assertTrue(animator.isAtRest());
        turn(20);
        assertFalse(animator.isAtRest());
    }

    @Test
    @DisplayName("VENTO-02: back on redstone while it turns, it brakes to a half turn and rests")
    void leavesTheWind() {
        settled(35);
        for (int i = 0; i < 60; i++) turn(HornClientState.NO_WIND);
        assertTrue(animator.isAtRest());
        assertEquals(1, Math.abs(tip(1).normalize().y), 1e-3, "on a half turn");
    }
}
