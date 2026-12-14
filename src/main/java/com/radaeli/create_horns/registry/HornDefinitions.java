package com.radaeli.create_horns.registry;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.Shapes;

import com.radaeli.create_horns.CreateHorns;
import com.radaeli.create_horns.api.AudioMode;
import com.radaeli.create_horns.api.HornDefinition;
import com.radaeli.create_horns.api.HornMultiblock;
import com.radaeli.create_horns.api.HornNote;
import com.radaeli.create_horns.api.HornRegistry;
import com.radaeli.create_horns.api.HornTier;

/**
 * All 12 built-in horns (4 tiers). Shapes are north-facing hitboxes in pixels (the horn's mouth points north;
 * single-block horns mount on the south face), matching the rig docs in {@code docs/models/<id>.md}.
 * Clip timings match the audio pipeline's clips.
 */
public final class HornDefinitions {
    // --- Tier 1: Light ---

    public static final HornDefinition BIKE_BELL = HornRegistry.register(HornDefinition.builder(id("bike_bell"))
            .tier(HornTier.LIGHT)
            .maxDistance(24)
            .volume(0.8f)
            .audioMode(AudioMode.ONESHOT)
            .oneshotTicks(19)
            .oneshotRepeatTicks(9)
            .handheld()
            .notes(1, HornNote.of("low", 0.89f), HornNote.of("mid", 1.0f), HornNote.of("high", 1.12f))
            .shape(5, 5, 8, 14, 11, 16) // rig doc: dome, lever and bracket
            .build());

    public static final HornDefinition BULB_HORN = HornRegistry.register(HornDefinition.builder(id("bulb_horn"))
            .tier(HornTier.LIGHT)
            .maxDistance(28)
            .volume(0.85f)
            .audioMode(AudioMode.ONESHOT)
            .oneshotTicks(10)
            .oneshotRepeatTicks(10)
            .handheld()
            .notes(1, HornNote.of("low", 0.84f), HornNote.of("mid", 1.0f), HornNote.of("high", 1.19f))
            .shape(5, 4, 2, 11, 12, 16) // rig doc: trumpet, bulb and clamp
            .build());

    public static final HornDefinition SCOOTER_BEEP = HornRegistry.register(HornDefinition.builder(id("scooter_beep"))
            .tier(HornTier.LIGHT)
            .maxDistance(32)
            .volume(0.85f)
            .audioMode(AudioMode.THREE_PART)
            .timing(6, 6, 8)
            .notes(1, HornNote.of("low", 0.89f), HornNote.of("mid", 1.0f), HornNote.of("high", 1.12f))
            .shape(5, 3, 7, 11, 12, 16) // rig doc: disc, grille and L-stem
            .build());

    // --- Tier 2: Medium ---

    public static final HornDefinition KLAXON_HORN = HornRegistry.register(HornDefinition.builder(id("klaxon_horn"))
            .tier(HornTier.MEDIUM)
            .maxDistance(64)
            .volume(0.9f)
            .audioMode(AudioMode.THREE_PART)
            .timing(10, 8, 17)
            .notes(1, HornNote.of("low", 0.89f), HornNote.of("mid", 1.0f), HornNote.of("high", 1.12f))
            .shape(3, 2, 2, 13, 14, 16) // rig doc: one box
            .build());

    public static final HornDefinition CAR_DUAL_HORN = HornRegistry.register(HornDefinition.builder(id("car_dual_horn"))
            .tier(HornTier.MEDIUM)
            .maxDistance(72)
            .volume(0.92f)
            .audioMode(AudioMode.THREE_PART)
            .timing(5, 8, 13)
            .notes(1, HornNote.of("low", 0.89f), HornNote.of("mid", 1.0f), HornNote.of("high", 1.12f), HornNote.of("highest", 1.26f))
            .shape(0, 3, 4, 15, 12, 16) // rig doc: asymmetric snail pair + Y-bracket
            .build());

    public static final HornDefinition BRASS_BUGLE = HornRegistry.register(HornDefinition.builder(id("brass_bugle"))
            .tier(HornTier.MEDIUM)
            .maxDistance(80)
            .volume(0.95f)
            .audioMode(AudioMode.THREE_PART)
            .timing(7, 8, 17)
            .notes(1, HornNote.of("low", 0.84f), HornNote.of("mid", 1.0f), HornNote.of("high", 1.19f), HornNote.of("highest", 1.33f))
            .shape(4, 0, 1, 13, 14, 16) // rig doc: bugle loop, wide mouth and side valve
            .build());

    // --- Tier 3: Heavy ---

    public static final HornDefinition TRUCK_AIRHORN = HornRegistry.register(HornDefinition.builder(id("truck_airhorn"))
            .tier(HornTier.HEAVY)
            .maxDistance(160)
            .volume(1.0f)
            .audioMode(AudioMode.THREE_PART)
            .timing(9, 10, 21)
            .trainWhistle()
            .notes(2, HornNote.of("lowest", 0.79f), HornNote.of("low", 0.89f), HornNote.of("mid", 1.0f), HornNote.of("high", 1.12f))
            .shape(Shapes.or(Block.box(1, 7, 0, 15, 14, 12), Block.box(1, 2, 12, 15, 15, 16))) // rig doc: horns + distributor
            .build());

    public static final HornDefinition DIESEL_TRAIN_HORN = HornRegistry.register(HornDefinition.builder(id("diesel_train_horn"))
            .tier(HornTier.HEAVY)
            .maxDistance(200)
            .volume(1.0f)
            .audioMode(AudioMode.THREE_PART)
            .timing(10, 12, 24)
            .trainWhistle()
            .notes(2, HornNote.of("lowest", 0.79f), HornNote.of("low", 0.89f), HornNote.of("mid", 1.0f), HornNote.of("high", 1.12f), HornNote.of("highest", 1.26f))
            .shape(1, 0, 0, 15, 14, 16) // rig doc: 5-chime manifold assembly
            .build());

    public static final HornDefinition STEAM_CHIME_WHISTLE = HornRegistry.register(HornDefinition.builder(id("steam_chime_whistle"))
            .tier(HornTier.HEAVY)
            .maxDistance(192)
            .volume(1.0f)
            .audioMode(AudioMode.THREE_PART)
            .timing(10, 12, 39)
            .trainWhistle()
            .notes(2, HornNote.of("lowest", 0.75f), HornNote.of("low", 0.89f), HornNote.of("mid", 1.0f), HornNote.of("high", 1.19f))
            .shape(4, 4, 0, 15, 12, 16) // rig doc: 3-chamber pipes + side valve arm
            .build());

    // --- Tier 4: Colossal ---

    public static final HornDefinition SHIP_FOGHORN = HornRegistry.register(HornDefinition.builder(id("ship_foghorn"))
            .tier(HornTier.COLOSSAL)
            .maxDistance(384)
            .volume(1.0f)
            .audioMode(AudioMode.THREE_PART)
            .timing(16, 24, 40)
            .multiblock(HornMultiblock.TWO_BLOCK)
            .notes(1, HornNote.of("low", 0.84f), HornNote.of("mid", 1.0f), HornNote.of("high", 1.19f))
            // back = chamber/diaphragm on the placed block, front = mouth one block further north
            .shape(Shapes.block())
            .frontShape(Block.box(1, 0, 0, 15, 16, 16)) // rig doc: bell + cradle
            .build());

    public static final HornDefinition AIRSHIP_TYFON = HornRegistry.register(HornDefinition.builder(id("airship_tyfon"))
            .tier(HornTier.COLOSSAL)
            .maxDistance(448)
            .volume(1.0f)
            .audioMode(AudioMode.THREE_PART)
            .timing(18, 24, 36)
            .multiblock(HornMultiblock.TWO_BLOCK)
            .notes(1, HornNote.of("low", 0.84f), HornNote.of("mid", 1.0f), HornNote.of("high", 1.19f))
            .shape(Shapes.block())
            .frontShape(Block.box(0, 0, 0, 16, 14, 16)) // rig doc: twin resonators + cradle
            .build());

    public static final HornDefinition SUBMARINE_KLAXON = HornRegistry.register(HornDefinition.builder(id("submarine_klaxon"))
            .tier(HornTier.COLOSSAL)
            .maxDistance(320)
            .volume(1.0f)
            .audioMode(AudioMode.THREE_PART)
            .timing(10, 16, 28)
            .muffledVariant()
            .notes(1, HornNote.of("low", 0.84f), HornNote.of("mid", 1.0f), HornNote.of("high", 1.19f))
            .shape(1, 1, 1, 15, 16, 16) // rig doc: watertight casing, cage and top beacon
            .build());

    private HornDefinitions() {}

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(CreateHorns.MOD_ID, path);
    }

    /** Forces class init so all built-in horns are in {@link HornRegistry} before registries fire. */
    public static void bootstrap() {}
}
