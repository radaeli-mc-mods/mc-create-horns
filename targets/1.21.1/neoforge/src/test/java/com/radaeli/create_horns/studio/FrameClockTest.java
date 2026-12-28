package com.radaeli.create_horns.studio;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.radaeli.create_horns.showcase.film.FrameClock;

import static org.junit.jupiter.api.Assertions.*;

class FrameClockTest {
    @Test
    @DisplayName("Nothing but a film stops the clock of the game, and three pictures make a tick")
    void clock() {
        assertFalse(FrameClock.running());
        assertEquals(60, FrameClock.FPS);
        FrameClock.advanceTo(0);
        assertEquals(0, FrameClock.advanceTo(1));
        assertEquals(0, FrameClock.advanceTo(2));
        assertEquals(1, FrameClock.advanceTo(3));
        assertEquals(1, FrameClock.deltaTicks() * 3, 1e-6);
    }

    @Test
    @DisplayName("A late picture brings the ticks of the ones it missed")
    void late() {
        FrameClock.advanceTo(3);
        assertEquals(2, FrameClock.advanceTo(10));
        assertEquals(7 / 3f, FrameClock.deltaTicks(), 1e-6);
        assertEquals(1 / 3f, FrameClock.partialTick(), 1e-6);
    }
}
