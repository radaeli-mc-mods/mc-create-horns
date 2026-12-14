package com.radaeli.create_horns.client.anim;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

import org.jetbrains.annotations.Nullable;

import net.minecraft.resources.ResourceLocation;

import com.radaeli.create_horns.CreateHorns;
import com.radaeli.create_horns.api.HornDefinition;

/**
 * Maps {@link HornDefinition#animator()} keys to {@link HornAnimator} factories. A horn whose key has no
 * animator renders its static model only. Addons can register more keys during client setup.
 */
public final class HornAnimators {
    private static final Map<ResourceLocation, Supplier<? extends HornAnimator>> FACTORIES = new ConcurrentHashMap<>();
    /** One prototype per key, for the static part/emitter lists (never ticked). */
    private static final Map<ResourceLocation, HornAnimator> PROTOTYPES = new ConcurrentHashMap<>();

    static {
        register(CreateHorns.id("bike_bell"), BikeBellAnimator::new);
        register(CreateHorns.id("klaxon_horn"), KlaxonAnimator::new);
        register(CreateHorns.id("truck_airhorn"), TruckAirhornAnimator::new);
        register(CreateHorns.id("ship_foghorn"), ShipFoghornAnimator::new);
    }

    private HornAnimators() {}

    public static void register(ResourceLocation key, Supplier<? extends HornAnimator> factory) {
        FACTORIES.put(key, factory);
        PROTOTYPES.remove(key);
    }

    public static @Nullable HornAnimator create(HornDefinition def) {
        Supplier<? extends HornAnimator> factory = FACTORIES.get(def.animator());
        return factory == null ? null : factory.get();
    }

    /** Shared, read-only instance describing the parts and emitters of a horn's animator. */
    public static @Nullable HornAnimator prototype(HornDefinition def) {
        Supplier<? extends HornAnimator> factory = FACTORIES.get(def.animator());
        return factory == null ? null : PROTOTYPES.computeIfAbsent(def.animator(), k -> factory.get());
    }
}
