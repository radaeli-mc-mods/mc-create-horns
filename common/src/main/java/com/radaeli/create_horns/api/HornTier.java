package com.radaeli.create_horns.api;

/** Size class of a horn. Drives world-effect radii, antispam rules and camera shake. */
public enum HornTier {
    LIGHT(1),
    MEDIUM(2),
    HEAVY(3),
    COLOSSAL(4);

    private final int level;

    HornTier(int level) {
        this.level = level;
    }

    /** 1-based tier number as used in the PRD and the config ({@code tier1..tier4}). */
    public int level() {
        return level;
    }

    public static HornTier byLevel(int level) {
        for (HornTier tier : values()) {
            if (tier.level == level) return tier;
        }
        throw new IllegalArgumentException("Unknown horn tier " + level);
    }
}
