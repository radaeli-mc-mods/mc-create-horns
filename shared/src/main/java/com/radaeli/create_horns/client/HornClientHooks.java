package com.radaeli.create_horns.client;

import com.radaeli.create_horns.client.anim.HornAnimationCache;
import com.radaeli.create_horns.client.render.BikeBellPose;
import com.radaeli.create_horns.client.render.BulbHornPose;
import com.radaeli.create_horns.client.tuning.TuningHint;

/** Moments of the client's life, called by the events of each loader. */
public final class HornClientHooks {
    private HornClientHooks() {}

    /** After each client tick, in a level or not. */
    public static void tick() {
        BulbHornPose.tick();
        BikeBellPose.tick();
        ClientHornManager.tick();
        TuningHint.tick();
        VehicleHornKeys.tick();
    }

    public static void disconnect() {
        ClientHornManager.clear();
    }

    public static void levelUnloaded() {
        HornAnimationCache.clear();
        BulbHornPose.clear();
        BikeBellPose.clear();
    }
}
