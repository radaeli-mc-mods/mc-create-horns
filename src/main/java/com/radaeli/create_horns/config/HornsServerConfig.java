package com.radaeli.create_horns.config;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.ModConfigSpec;

import com.radaeli.create_horns.api.HornDefinition;
import com.radaeli.create_horns.api.HornTier;

/**
 * {@code serverconfig/create_horns-server.toml} (PRD §5). Global range/volume multipliers, per-tier volume and
 * range, per-id overrides, world-effect radii (§4.6), antispam (§4.7) and disabled tiers/ids.
 */
public final class HornsServerConfig {
    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.DoubleValue RANGE_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue VOLUME_MULTIPLIER;
    private static final Tier[] TIERS = new Tier[4];
    public static final ModConfigSpec.ConfigValue<List<? extends String>> HORN_OVERRIDES;

    public static final ModConfigSpec.BooleanValue WAKE_PLAYERS;
    public static final ModConfigSpec.IntValue EFFECT_RETRIGGER_TICKS;

    public static final ModConfigSpec.IntValue CLICK_COOLDOWN_TICKS;
    public static final ModConfigSpec.IntValue TIER4_MAX_CONCURRENT;
    public static final ModConfigSpec.IntValue TIER4_CONCURRENT_RADIUS;
    public static final ModConfigSpec.ConfigValue<List<? extends Integer>> DISABLED_TIERS;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> DISABLED_HORNS;

    // Default radii per tier: look, flee, wake villagers, wake players (PRD §4.6)
    private static final int[][] DEFAULT_EFFECTS = {
            {6, 0, 0, 0},
            {12, 8, 6, 0},
            {24, 16, 16, 12},
            {48, 32, 32, 24}
    };

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();

        b.comment("Global sound scaling.").push("sound");
        RANGE_MULTIPLIER = b.comment("Multiplies every horn's maxDistance.").defineInRange("rangeMultiplier", 1.0, 0.0, 8.0);
        VOLUME_MULTIPLIER = b.comment("Multiplies every horn's volume.").defineInRange("volumeMultiplier", 1.0, 0.0, 4.0);
        b.pop();

        for (HornTier tier : HornTier.values()) {
            int[] fx = DEFAULT_EFFECTS[tier.level() - 1];
            b.comment("Tier " + tier.level() + " (" + tier.name().toLowerCase(Locale.ROOT) + ") horns.").push("tier" + tier.level());
            ModConfigSpec.DoubleValue volume = b.comment("Volume multiplier for this tier.").defineInRange("volume", 1.0, 0.0, 4.0);
            ModConfigSpec.DoubleValue maxDistance = b.comment("maxDistance multiplier for this tier (each horn has its own base range).")
                    .defineInRange("maxDistance", 1.0, 0.0, 8.0);
            b.comment("World-effect radii in blocks; 0 disables.").push("effects");
            ModConfigSpec.IntValue look = b.defineInRange("animalsLook", fx[0], 0, 256);
            ModConfigSpec.IntValue flee = b.defineInRange("animalsFlee", fx[1], 0, 256);
            ModConfigSpec.IntValue villagers = b.defineInRange("wakeVillagers", fx[2], 0, 256);
            ModConfigSpec.IntValue players = b.defineInRange("wakePlayers", fx[3], 0, 256);
            b.pop();
            b.pop();
            TIERS[tier.level() - 1] = new Tier(volume, maxDistance, look, flee, villagers, players);
        }

        b.comment("Per-horn overrides.").push("overrides");
        HORN_OVERRIDES = b.comment(
                "Entries \"<horn_id> key=value,key=value\". Keys: maxDistance (blocks), volume, animalsLook, animalsFlee,",
                "wakeVillagers, wakePlayers. Example: \"ship_foghorn maxDistance=300,wakePlayers=0\". Overrides replace the",
                "horn's base value; the global multipliers still apply on top.")
                .defineListAllowEmpty("horns", List.of(), () -> "", o -> o instanceof String);
        b.pop();

        b.comment("World effects (PRD §4.6).").push("effects");
        WAKE_PLAYERS = b.comment("Global toggle: horns can wake sleeping players.").define("wakePlayers", true);
        EFFECT_RETRIGGER_TICKS = b.comment("While a horn keeps sounding, re-apply its effects at most this often.")
                .defineInRange("retriggerTicks", 60, 1, 1200);
        b.pop();

        b.comment("Antispam (PRD §4.7).").push("antispam");
        CLICK_COOLDOWN_TICKS = b.comment("Manual click cooldown per block or item.").defineInRange("clickCooldownTicks", 4, 0, 200);
        TIER4_MAX_CONCURRENT = b.comment("Max tier-4 horns sounding at once within tier4Radius (0 = unlimited).").defineInRange("tier4MaxConcurrent", 8, 0, 256);
        TIER4_CONCURRENT_RADIUS = b.defineInRange("tier4Radius", 128, 0, 4096);
        DISABLED_TIERS = b.comment("Tiers (1-4) that cannot sound.").defineListAllowEmpty("disabledTiers", List.of(), () -> 1,
                o -> o instanceof Integer i && i >= 1 && i <= 4);
        DISABLED_HORNS = b.comment("Horn ids that cannot sound, e.g. \"create_horns:ship_foghorn\" or \"ship_foghorn\".")
                .defineListAllowEmpty("disabledHorns", List.of(), () -> "", o -> o instanceof String);
        b.pop();

        SPEC = b.build();
    }

    private HornsServerConfig() {}

    public record Tier(ModConfigSpec.DoubleValue volume, ModConfigSpec.DoubleValue maxDistance,
                       ModConfigSpec.IntValue animalsLook, ModConfigSpec.IntValue animalsFlee,
                       ModConfigSpec.IntValue wakeVillagers, ModConfigSpec.IntValue wakePlayers) {}

    public static Tier tier(HornTier tier) {
        return TIERS[tier.level() - 1];
    }

    // --- resolved values (safe defaults before the config loads) ---

    public static float maxDistance(HornDefinition def) {
        if (!SPEC.isLoaded()) return def.maxDistance();
        Double override = overrides(def).get("maxdistance");
        double base = override != null ? override : def.maxDistance() * tier(def.tier()).maxDistance().get();
        return (float) Math.max(1, base * RANGE_MULTIPLIER.get());
    }

    public static float volume(HornDefinition def) {
        if (!SPEC.isLoaded()) return def.volume();
        Double override = overrides(def).get("volume");
        double base = override != null ? override : def.volume() * tier(def.tier()).volume().get();
        return (float) Math.max(0, base * VOLUME_MULTIPLIER.get());
    }

    public enum Effect { ANIMALS_LOOK, ANIMALS_FLEE, WAKE_VILLAGERS, WAKE_PLAYERS }

    public static int effectRadius(HornDefinition def, Effect effect) {
        int[] defaults = DEFAULT_EFFECTS[def.tier().level() - 1];
        if (!SPEC.isLoaded()) return defaults[effect.ordinal()];
        String key = switch (effect) {
            case ANIMALS_LOOK -> "animalslook";
            case ANIMALS_FLEE -> "animalsflee";
            case WAKE_VILLAGERS -> "wakevillagers";
            case WAKE_PLAYERS -> "wakeplayers";
        };
        Double override = overrides(def).get(key);
        if (override != null) return (int) Math.round(override);
        Tier t = tier(def.tier());
        return switch (effect) {
            case ANIMALS_LOOK -> t.animalsLook().get();
            case ANIMALS_FLEE -> t.animalsFlee().get();
            case WAKE_VILLAGERS -> t.wakeVillagers().get();
            case WAKE_PLAYERS -> t.wakePlayers().get();
        };
    }

    public static boolean isDisabled(HornDefinition def) {
        if (!SPEC.isLoaded()) return false;
        if (DISABLED_TIERS.get().contains(def.tier().level())) return true;
        for (String id : DISABLED_HORNS.get()) {
            if (matches(def.id(), id)) return true;
        }
        return false;
    }

    private static boolean matches(ResourceLocation id, String text) {
        String trimmed = text.trim();
        return trimmed.equals(id.toString()) || trimmed.equals(id.getPath());
    }

    // Parsed override cache, rebuilt when the list instance changes (config reload).
    private static List<? extends String> cachedSource;
    private static Map<ResourceLocation, Map<String, Double>> cachedOverrides = Map.of();

    private static synchronized Map<String, Double> overrides(HornDefinition def) {
        List<? extends String> source = HORN_OVERRIDES.get();
        if (source != cachedSource) {
            cachedSource = source;
            cachedOverrides = parse(source);
        }
        Map<String, Double> map = cachedOverrides.get(def.id());
        return map == null ? Map.of() : map;
    }

    private static Map<ResourceLocation, Map<String, Double>> parse(List<? extends String> entries) {
        Map<ResourceLocation, Map<String, Double>> result = new HashMap<>();
        for (String entry : entries) {
            String[] split = entry.trim().split("\\s+", 2);
            if (split.length < 2) continue;
            ResourceLocation id = ResourceLocation.tryParse(split[0].contains(":") ? split[0] : "create_horns:" + split[0]);
            if (id == null) continue;
            Map<String, Double> values = result.computeIfAbsent(id, k -> new HashMap<>());
            for (String pair : split[1].split(",")) {
                String[] kv = pair.split("=", 2);
                if (kv.length != 2) continue;
                try {
                    values.put(kv[0].trim().toLowerCase(Locale.ROOT), Double.parseDouble(kv[1].trim()));
                } catch (NumberFormatException ignored) {
                    // skip malformed value
                }
            }
        }
        return result;
    }
}
