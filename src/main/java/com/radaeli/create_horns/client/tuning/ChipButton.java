package com.radaeli.create_horns.client.tuning;

import com.simibubi.create.foundation.gui.AllGuiTextures;
import com.simibubi.create.foundation.gui.widget.IconButton;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/** Create's button, as wide as the name on it. The chosen one stays green under the mouse. */
class ChipButton extends IconButton {
    static final int HEIGHT = 18;
    private static final int PADDING = 6;
    private static final int CORNER = 3;

    ChipButton(int x, int y, Font font, Component name) {
        super(x, y, widthOf(font, name), HEIGHT, (graphics, iconX, iconY) ->
                graphics.drawString(font, name, iconX - 1 + PADDING, iconY + 4, 0xFFFFFF));
        setMessage(name);
    }

    static int widthOf(Font font, Component name) {
        return font.width(name) + 2 * PADDING - 1; // the last letter ends in an empty column
    }

    @Override
    protected void drawBg(GuiGraphics graphics, AllGuiTextures button) {
        AllGuiTextures shown = green ? AllGuiTextures.BUTTON_GREEN : button;
        int middle = shown.getWidth() - 2 * CORNER;
        slice(graphics, shown, 0, 0, CORNER, CORNER);
        slice(graphics, shown, CORNER, CORNER, width - 2 * CORNER, middle);
        slice(graphics, shown, width - CORNER, CORNER + middle, CORNER, CORNER);
    }

    private void slice(GuiGraphics graphics, AllGuiTextures button, int x, int u, int drawnWidth, int textureWidth) {
        graphics.blit(button.getLocation(), getX() + x, getY(), drawnWidth, height, button.getStartX() + u, button.getStartY(),
                textureWidth, button.getHeight(), 256, 256);
    }
}
