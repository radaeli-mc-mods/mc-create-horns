package com.radaeli.create_horns.client.tuning;

import net.createmod.catnip.gui.AbstractSimiScreen;
import net.minecraft.network.chat.Component;

/** The methods of a screen that have another signature in each version of the game. */
abstract class HornScreenBase extends AbstractSimiScreen {
    HornScreenBase(Component title) {
        super(title);
    }

    protected abstract boolean scrolled(double x, double y, double scroll);

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        return scrolled(x, y, scrollY == 0 ? scrollX : scrollY); // some systems turn the wheel sideways while Shift is down
    }
}
