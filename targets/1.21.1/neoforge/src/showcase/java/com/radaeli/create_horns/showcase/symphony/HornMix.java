package com.radaeli.create_horns.showcase.symphony;

import java.util.List;
import java.util.Map;

import net.neoforged.neoforge.common.ModConfigSpec;
import org.jetbrains.annotations.Nullable;

import com.radaeli.create_horns.config.HornConfigSpec;
import com.radaeli.create_horns.config.HornsClientConfig;
import com.radaeli.create_horns.config.HornsServerConfig;

/**
 * How the horns of a concert sound together: each as loud as the arrangement wants, more of them at once than in a normal
 * game, and no Doppler effect, because a moving camera would put them out of tune. The configs of the mod can do all of it
 * for any world. A clip borrows them in memory and gives them back.
 */
public final class HornMix {
    private static final int VOICES = 64;

    /** Far enough for every shot. */
    private static final int RANGE = 1000;

    private record Settings(List<? extends String> overrides, boolean doppler, int voices) {}

    /** What the settings were before the clip. Only touched by the server. */
    private static @Nullable Settings before;

    private HornMix() {}

    /** @param volumes of each kind of horn, wherever the camera is */
    static void borrow(Map<String, Double> volumes) {
        ModConfigSpec.ConfigValue<List<? extends String>> overrides = overrides();
        if (before == null) before = new Settings(overrides.get(), doppler().get(), voices().get());
        overrides.set(volumes.entrySet().stream()
                .map(horn -> horn.getKey() + " volume=" + horn.getValue() + ",maxDistance=" + RANGE).toList());
        doppler().set(false);
        FlatSound.set(true);
        voices().set(VOICES);
    }

    public static void giveBack() {
        FlatSound.set(false);
        if (before == null) return;
        overrides().set(before.overrides);
        doppler().set(before.doppler);
        voices().set(before.voices);
        before = null;
    }

    private static ModConfigSpec.ConfigValue<List<? extends String>> overrides() {
        return value(HornsServerConfig.SPEC, "overrides.horns");
    }

    private static ModConfigSpec.ConfigValue<Boolean> doppler() {
        return value(HornsClientConfig.SPEC, "sound.dopplerEnabled");
    }

    private static ModConfigSpec.ConfigValue<Integer> voices() {
        return value(HornsClientConfig.SPEC, "sound.maxInstances");
    }

    private static <T> ModConfigSpec.ConfigValue<T> value(HornConfigSpec config, String path) {
        return config.spec().getValues().get(path);
    }
}
