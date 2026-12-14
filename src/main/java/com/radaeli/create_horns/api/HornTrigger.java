package com.radaeli.create_horns.api;

/** How a horn was triggered; decides how long it sustains (PRD §4.1). */
public enum HornTrigger {
    /** Manual tap (right-click, handheld item): one-shot, or start -> minimum sustain -> end. */
    CLICK,
    /** Continuous input (redstone, vehicle key): sustains until {@link HornsApi#release} is called. */
    HELD,
    /** Short tuning preview after a Wrench note change: like {@link #CLICK} but with no world effects or antispam. */
    PREVIEW
}
