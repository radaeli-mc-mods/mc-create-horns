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
        register(CreateHorns.id("bulb_horn"), BulbHornAnimator::new);
        register(CreateHorns.id("scooter_beep"), ScooterBeepAnimator::new);
        register(CreateHorns.id("klaxon_horn"), KlaxonAnimator::new);
        register(CreateHorns.id("car_dual_horn"), CarDualHornAnimator::new);
        register(CreateHorns.id("brass_bugle"), BrassBugleAnimator::new);
        register(CreateHorns.id("truck_airhorn"), TruckAirhornAnimator::new);
        register(CreateHorns.id("diesel_train_horn"), DieselTrainHornAnimator::new);
        register(CreateHorns.id("steam_chime_whistle"), SteamChimeWhistleAnimator::new);
        register(CreateHorns.id("ship_foghorn"), ShipFoghornAnimator::new);
        register(CreateHorns.id("airship_tyfon"), AirshipTyfonAnimator::new);
        register(CreateHorns.id("submarine_klaxon"), SubmarineKlaxonAnimator::new);
        register(CreateHorns.id("jericho_siren"), JerichoSirenAnimator::new);
        register(CreateHorns.id("jericho_siren_prototype"), WindSirenAnimator::new);
        register(CreateHorns.id("ocean_liner_whistle"), UprightWhistleAnimator::oceanLiner);
        register(CreateHorns.id("british_whistle"), UprightWhistleAnimator::british);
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
