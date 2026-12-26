package com.radaeli.create_horns.registry;

import com.radaeli.create_horns.CreateHorns;
import com.radaeli.create_horns.api.HornDefinition;
import com.radaeli.create_horns.api.HornRegistry;
import com.radaeli.create_horns.api.HornTier;

/** Horns being tried out, only on 1.21.1. They have no recipe. Their files are in {@code src/prototype/resources}. */
public final class HornPrototypes {
    /** The Jericho Siren sounded by the wind of an Aeronautics vehicle, with a propeller twice as large. */
    public static final HornDefinition JERICHO_SIREN = HornDefinition.builder(CreateHorns.id("jericho_siren_prototype"))
            .prototype()
            .windDriven()
            .clipsOf(HornDefinitions.JERICHO_SIREN)
            .tier(HornTier.HEAVY)
            .maxDistance(192)
            .volume(0.71f)
            .timing(40, 10, 55)
            .pulse(82)
            .tuned(410.0)
            .shape(HornDefinitions.JERICHO_SIREN.shapeNorth())
            .outline(HornDefinitions.JERICHO_SIREN.movingOutlineNorth()) // never with the blades, which stop at any angle
            .reach(0.5)
            .build();

    private HornPrototypes() {}

    /** Before the registries are filled. */
    public static void register() {
        HornDefinitions.bootstrap();
        HornRegistry.register(JERICHO_SIREN);
    }
}
