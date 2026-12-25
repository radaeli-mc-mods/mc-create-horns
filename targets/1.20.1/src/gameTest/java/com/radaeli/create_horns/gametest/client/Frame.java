package com.radaeli.create_horns.gametest.client;

import java.util.function.IntPredicate;

/** A picture of the game. Colors are 0xAABBGGRR. */
record Frame(int width, int height, int[] pixels) {
    private static final int TOLERANCE = 12;

    static int red(int color) {
        return color & 0xFF;
    }

    static int green(int color) {
        return color >> 8 & 0xFF;
    }

    static int blue(int color) {
        return color >> 16 & 0xFF;
    }

    private static boolean differ(int a, int b) {
        return Math.abs(red(a) - red(b)) > TOLERANCE || Math.abs(green(a) - green(b)) > TOLERANCE || Math.abs(blue(a) - blue(b)) > TOLERANCE;
    }

    /** Pixels that are not the same in another picture. */
    int different(Frame other) {
        int count = 0;
        for (int i = 0; i < pixels.length; i++) if (differ(pixels[i], other.pixels[i])) count++;
        return count;
    }

    /** Pixels of a color, above the slots at the bottom of the screen. */
    int count(IntPredicate color) {
        int count = 0;
        for (int i = 0; i < width * (height * 9 / 10); i++) if (color.test(pixels[i])) count++;
        return count;
    }

    /** The highest row with a few pixels that are not the same in another picture, from 0 at the top; the height if none. */
    int top(Frame other) {
        for (int y = 0; y < height; y++) {
            int count = 0;
            for (int x = 0; x < width; x++) if (differ(pixels[y * width + x], other.pixels[y * width + x])) count++;
            if (count > 4) return y;
        }
        return height;
    }
}
