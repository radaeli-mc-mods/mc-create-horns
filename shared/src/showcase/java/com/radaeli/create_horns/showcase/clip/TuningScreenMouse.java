package com.radaeli.create_horns.showcase.clip;

import java.lang.reflect.Method;

import net.minecraft.client.Minecraft;

import com.radaeli.create_horns.client.tuning.TuningScreen;
import com.radaeli.create_horns.tuning.HornTuning;
import com.radaeli.create_horns.tuning.HornTuning.Mood;

/** Where things are on the tuning screen, and clicks on them. The screen keeps its layout to its own package. */
public final class TuningScreenMouse {
    /** From the grid to the buttons under it, and the middle of a button. */
    private static final int BELOW_GRID = 7, MIDDLE = 9;
    /** From the grid to the right edge of the last button. */
    private static final int BESIDE_GRID = 4;

    private TuningScreenMouse() {}

    /** Middle of the window when the screen is closed. */
    public static Take.Point note(Mood mood, int note) {
        Object grid = grid();
        return grid == null ? middle() : new Take.Point(number(grid, "centerX", note) + 0.5, number(grid, "rowY", mood) + 5);
    }

    public static Take.Point done() {
        Object grid = grid();
        if (grid == null) return middle();
        return new Take.Point(number(grid, "centerX", HornTuning.MAX_NOTE) + 4 + BESIDE_GRID - MIDDLE,
                number(grid, "rowY", Mood.SINGLE) + Mood.values().length * 11 + BELOW_GRID + MIDDLE);
    }

    public static void click(Take.Point at) {
        if (!(Minecraft.getInstance().screen instanceof TuningScreen screen)) return;
        screen.mouseClicked(at.x(), at.y(), 0);
        screen.mouseReleased(at.x(), at.y(), 0);
    }

    private static Take.Point middle() {
        var window = Minecraft.getInstance().getWindow();
        return new Take.Point(window.getGuiScaledWidth() / 2.0, window.getGuiScaledHeight() / 2.0);
    }

    private static Object grid() {
        return Minecraft.getInstance().screen instanceof TuningScreen screen ? call(screen, "grid") : null;
    }

    private static int number(Object grid, String method, Object argument) {
        return (int) call(grid, method, argument);
    }

    private static Object call(Object object, String name, Object... arguments) {
        try {
            for (Method method : object.getClass().getDeclaredMethods()) {
                if (!method.getName().equals(name) || method.getParameterCount() != arguments.length) continue;
                method.setAccessible(true);
                return method.invoke(object, arguments);
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        throw new IllegalStateException("No " + name + " in " + object.getClass());
    }
}
