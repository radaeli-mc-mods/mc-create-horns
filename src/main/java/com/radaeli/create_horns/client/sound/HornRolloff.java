package com.radaeli.create_horns.client.sound;

import net.minecraft.util.Mth;

/**
 * Distance rolloff replacing vanilla attenuation (PRD §4.3): full gain up to 1 block, then a smooth logarithmic
 * fall to 0 at {@code maxDistance}. Similar to a CSS ease-out applied to log(distance).
 */
public final class HornRolloff {
    private HornRolloff() {}

    public static float gain(double distance, float maxDistance) {
        if (maxDistance <= 1f) return distance <= 1 ? 1f : 0f;
        if (distance <= 1) return 1f;
        if (distance >= maxDistance) return 0f;
        float t = (float) (Math.log(distance) / Math.log(maxDistance)); // 0 at 1 block, 1 at maxDistance
        float linear = 1f - t;
        // Soften the tail so the horn fades out instead of cutting at the edge.
        return Mth.clamp(linear * (0.6f + 0.4f * linear), 0f, 1f);
    }
}
