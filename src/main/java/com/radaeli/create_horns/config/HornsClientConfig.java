package com.radaeli.create_horns.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/** {@code config/create_horns-client.toml} (PRD §5, §4.8). */
public final class HornsClientConfig {
    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.DoubleValue MASTER_VOLUME;
    public static final ModConfigSpec.DoubleValue GAIN_HARD_CAP;
    public static final ModConfigSpec.IntValue MAX_INSTANCES;
    public static final ModConfigSpec.BooleanValue DOPPLER_ENABLED;
    public static final ModConfigSpec.DoubleValue DOPPLER_STRENGTH;
    public static final ModConfigSpec.BooleanValue CAMERA_SHAKE;
    public static final ModConfigSpec.DoubleValue CAMERA_SHAKE_INTENSITY;
    public static final ModConfigSpec.DoubleValue PARTICLE_DENSITY;
    public static final ModConfigSpec.BooleanValue ADVANCED_TUNING;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        b.push("sound");
        MASTER_VOLUME = b.comment("Master volume for all horns (on top of the Blocks/Players sound sliders).")
                .defineInRange("masterVolume", 1.0, 0.0, 2.0);
        GAIN_HARD_CAP = b.comment("Maximum gain a single horn can reach, even point blank (protects ears near big horns).")
                .defineInRange("gainHardCap", 0.85, 0.05, 1.0);
        MAX_INSTANCES = b.comment("Maximum horns audible at once; the farthest are cut first.")
                .defineInRange("maxInstances", 24, 1, 128);
        DOPPLER_ENABLED = b.comment("Horns sound higher while approaching you and lower while moving away.")
                .define("dopplerEnabled", true);
        DOPPLER_STRENGTH = b.comment("Strength of the Doppler effect: 1 is realistic, 2 doubles the pitch change, 0 disables it.")
                .defineInRange("dopplerStrength", 1.0, 0.0, 2.0);
        b.pop();
        b.push("effects");
        CAMERA_SHAKE = b.comment("Gentle camera shake near tier-4 horns.").define("cameraShake", true);
        CAMERA_SHAKE_INTENSITY = b.defineInRange("cameraShakeIntensity", 1.0, 0.0, 3.0);
        PARTICLE_DENSITY = b.comment("Multiplier for horn particles (0 disables).").defineInRange("particleDensity", 1.0, 0.0, 4.0);
        b.pop();
        b.push("interface");
        ADVANCED_TUNING = b.comment("Show musical names in the tuning screen (Major, C#5) instead of the simple ones (Happy, C#).")
                .define("advancedTuningPanel", false);
        b.pop();
        SPEC = b.build();
    }

    private HornsClientConfig() {}

    /** Doppler strength in effect: 0 when disabled. */
    public static double dopplerStrength() {
        if (!SPEC.isLoaded()) return 1.0;
        return DOPPLER_ENABLED.get() ? DOPPLER_STRENGTH.get() : 0.0;
    }

    public static boolean advancedTuning() {
        return SPEC.isLoaded() && ADVANCED_TUNING.get();
    }

    public static double get(ModConfigSpec.DoubleValue value, double fallback) {
        return SPEC.isLoaded() ? value.get() : fallback;
    }
}
