package com.radaeli.create_horns.client.sound;

import com.radaeli.create_horns.api.HornMath;

/**
 * Distance rolloff replacing vanilla attenuation (PRD §4.3): full gain up to 1 block, then a smooth logarithmic
 * fall to 0 at {@code maxDistance}. Overpowering horns stay at full gain for longer. Similar to a CSS ease-out applied to log(distance).
 */
public final class HornRolloff {
    private HornRolloff() {}

    public static float gain(double distance, float maxDistance) {
        return gain(distance, maxDistance, 1f);
    }

    /** @param fullDistance blocks with full gain; at most half the range, so a short range still fades out */
    public static float gain(double distance, float maxDistance, float fullDistance) {
        if (maxDistance <= 1f) return distance <= 1 ? 1f : 0f;
        float full = Math.max(1f, Math.min(fullDistance, maxDistance / 2f));
        if (distance <= full) return 1f;
        if (distance >= maxDistance) return 0f;
        float t = (float) (Math.log(distance / full) / Math.log(maxDistance / full)); // 0 at full, 1 at maxDistance
        float linear = 1f - t;
        // Soften the tail so the horn fades out instead of cutting at the edge.
        return HornMath.clamp(linear * (0.6f + 0.4f * linear), 0f, 1f);
    }
}
