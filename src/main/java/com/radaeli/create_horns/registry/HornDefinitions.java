package com.radaeli.create_horns.registry;

import java.util.List;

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
 * All built-in horns (4 tiers). Shapes are north-facing collision boxes in pixels (the horn's mouth points north;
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
            .outline(HornOutlines.BIKE_BELL)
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
            .shape(HornOutlines.BULB_HORN)
            .build());

    public static final HornDefinition SCOOTER_BEEP = HornRegistry.register(HornDefinition.builder(id("scooter_beep"))
            .tier(HornTier.LIGHT)
            .maxDistance(32)
            .volume(0.85f)
            .audioMode(AudioMode.THREE_PART)
            .timing(6, 6, 8)
            .notes(1, HornNote.of("low", 0.89f), HornNote.of("mid", 1.0f), HornNote.of("high", 1.12f))
            .shape(5, 3, 7, 11, 12, 16) // rig doc: disc, grille and L-stem
            .outline(HornOutlines.SCOOTER_BEEP)
            .build());

    // --- Tier 2: Medium ---

    public static final HornDefinition KLAXON_HORN = HornRegistry.register(HornDefinition.builder(id("klaxon_horn"))
            .tier(HornTier.MEDIUM)
            .maxDistance(64)
            .volume(0.9f)
            .audioMode(AudioMode.THREE_PART)
            .timing(7, 8, 14)
            .notes(1, HornNote.of("low", 0.89f), HornNote.of("mid", 1.0f), HornNote.of("high", 1.12f))
            .shape(3, 2, 2, 13, 14, 16) // rig doc: one box
            .outline(HornOutlines.KLAXON_HORN)
            .build());

    public static final HornDefinition CAR_DUAL_HORN = HornRegistry.register(HornDefinition.builder(id("car_dual_horn"))
            .tier(HornTier.MEDIUM)
            .maxDistance(72)
            .volume(0.92f)
            .audioMode(AudioMode.THREE_PART)
            .timing(5, 8, 8)
            .notes(1, HornNote.of("low", 0.89f), HornNote.of("mid", 1.0f), HornNote.of("high", 1.12f), HornNote.of("highest", 1.26f))
            .shape(0, 3, 4, 15, 12, 16) // rig doc: asymmetric snail pair + Y-bracket
            .outline(HornOutlines.CAR_DUAL_HORN)
            .build());

    public static final HornDefinition BRASS_BUGLE = HornRegistry.register(HornDefinition.builder(id("brass_bugle"))
            .tier(HornTier.MEDIUM)
            .maxDistance(80)
            .volume(0.95f)
            .audioMode(AudioMode.THREE_PART)
            .timing(10, 8, 15)
            .notes(1, HornNote.of("low", 0.84f), HornNote.of("mid", 1.0f), HornNote.of("high", 1.19f), HornNote.of("highest", 1.33f))
            .shape(4, 0, 1, 13, 14, 16) // rig doc: bugle loop, wide mouth and side valve
            .outline(HornOutlines.BRASS_BUGLE)
            .build());

    // --- Tier 3: Heavy ---

    public static final HornDefinition TRUCK_AIRHORN = HornRegistry.register(HornDefinition.builder(id("truck_airhorn"))
            .tier(HornTier.HEAVY)
            .maxDistance(160)
            .volume(1.0f)
            .audioMode(AudioMode.THREE_PART)
            .timing(8, 10, 19)
            .notes(2, HornNote.of("lowest", 0.79f), HornNote.of("low", 0.89f), HornNote.of("mid", 1.0f), HornNote.of("high", 1.12f))
            .shape(Shapes.or(Block.box(1, 7, 0, 15, 14, 12), Block.box(1, 2, 12, 15, 15, 16))) // rig doc: horns + distributor
            .outline(HornOutlines.TRUCK_AIRHORN)
            .build());

    public static final HornDefinition DIESEL_TRAIN_HORN = HornRegistry.register(HornDefinition.builder(id("diesel_train_horn"))
            .tier(HornTier.HEAVY)
            .maxDistance(200)
            .volume(1.0f)
            .audioMode(AudioMode.THREE_PART)
            .timing(9, 12, 31)
            .notes(2, HornNote.of("lowest", 0.79f), HornNote.of("low", 0.89f), HornNote.of("mid", 1.0f), HornNote.of("high", 1.12f), HornNote.of("highest", 1.26f))
            .shape(1, 0, 0, 15, 14, 16) // rig doc: 5-chime manifold assembly
            .outline(HornOutlines.DIESEL_TRAIN_HORN)
            .build());

    public static final HornDefinition STEAM_CHIME_WHISTLE = HornRegistry.register(HornDefinition.builder(id("steam_chime_whistle"))
            .tier(HornTier.HEAVY)
            .maxDistance(192)
            .volume(1.0f)
            .audioMode(AudioMode.THREE_PART)
            .timing(14, 12, 45)
            .notes(2, HornNote.of("lowest", 0.75f), HornNote.of("low", 0.89f), HornNote.of("mid", 1.0f), HornNote.of("high", 1.19f))
            .shape(4, 4, 0, 15, 12, 16) // rig doc: 3-chamber pipes + side valve arm
            .outline(HornOutlines.STEAM_CHIME_WHISTLE)
            .build());

    // --- Tier 4: Colossal ---

    public static final HornDefinition SHIP_FOGHORN = HornRegistry.register(HornDefinition.builder(id("ship_foghorn"))
            .tier(HornTier.COLOSSAL)
            .maxDistance(384)
            .volume(1.0f)
            .audioMode(AudioMode.THREE_PART)
            .timing(16, 24, 39)
            .multiblock(HornMultiblock.TWO_BLOCK)
            .notes(1, HornNote.of("low", 0.84f), HornNote.of("mid", 1.0f), HornNote.of("high", 1.19f))
            // back = chamber/diaphragm on the placed block, front = mouth one block further north
            .shape(Shapes.block())
            .frontShape(Block.box(1, 0, 0, 15, 16, 16)) // rig doc: bell + cradle
            .outline(HornOutlines.SHIP_FOGHORN_BACK)
            .frontOutline(HornOutlines.SHIP_FOGHORN_FRONT)
            .build());

    public static final HornDefinition AIRSHIP_TYFON = HornRegistry.register(HornDefinition.builder(id("airship_tyfon"))
            .tier(HornTier.COLOSSAL)
            .maxDistance(448)
            .volume(1.0f)
            .audioMode(AudioMode.THREE_PART)
            .timing(9, 24, 53)
            .multiblock(HornMultiblock.TWO_BLOCK)
            .notes(1, HornNote.of("low", 0.84f), HornNote.of("mid", 1.0f), HornNote.of("high", 1.19f))
            .shape(Shapes.block())
            .frontShape(Block.box(0, 0, 0, 16, 14, 16)) // rig doc: twin resonators + cradle
            .outline(HornOutlines.AIRSHIP_TYFON_BACK)
            .frontOutline(HornOutlines.AIRSHIP_TYFON_FRONT)
            .build());

    public static final HornDefinition SUBMARINE_KLAXON = HornRegistry.register(HornDefinition.builder(id("submarine_klaxon"))
            .tier(HornTier.COLOSSAL)
            .maxDistance(320)
            .volume(1.0f)
            .audioMode(AudioMode.THREE_PART)
            .timing(10, 16, 25)
            .muffledVariant()
            .notes(1, HornNote.of("low", 0.84f), HornNote.of("mid", 1.0f), HornNote.of("high", 1.19f))
            .shape(1, 1, 1, 15, 16, 16) // rig doc: watertight casing, cage and top beacon
            .outline(HornOutlines.SUBMARINE_KLAXON)
            .build());

    // --- Tier 3, synthesized: see tools/audio/synth/drafts.mjs ---

    public static final HornDefinition JERICHO_SIREN = HornRegistry.register(HornDefinition.builder(id("jericho_siren"))
            .tier(HornTier.HEAVY)
            .maxDistance(192)
            .timing(40, 10, 55)
            .pulse(82) // turns of the shaft per second
            .notes(1, HornNote.of("low", 0.84f), HornNote.of("mid", 1.0f), HornNote.of("high", 1.19f))
            .shape(Shapes.or(Block.box(4, 4, 5, 12, 12, 16), Block.box(5.5, 5.5, 0, 10.5, 10.5, 5))) // drum + hub, blades pass
            .outline(HornOutlines.JERICHO_SIREN)
            .movingOutline(HornOutlines.JERICHO_SIREN_SPINNING)
            .build());

    public static final HornDefinition OCEAN_LINER_WHISTLE = HornRegistry.register(HornDefinition.builder(id("ocean_liner_whistle"))
            .tier(HornTier.HEAVY)
            .maxDistance(192)
            .timing(22, 20, 29)
            .pulse(66 / 7.0) // the three bells are 14, 17 and 20 times this
            .notes(1, HornNote.of("low", 0.84f), HornNote.of("mid", 1.0f), HornNote.of("high", 1.19f))
            .shape(Shapes.or(Block.box(4, 4, 15, 12, 12, 16), Block.box(5, 5, 0, 11, 11, 15), // flange, low whistle
                    Block.box(0, 6.5, 3, 3, 9.5, 14), Block.box(13, 6.5, 5, 16, 9.5, 14), Block.box(3, 7, 12, 13, 9, 14)))
            .outline(HornOutlines.OCEAN_LINER_WHISTLE)
            .build());

    public static final HornDefinition BRITISH_WHISTLE = HornRegistry.register(HornDefinition.builder(id("british_whistle"))
            .tier(HornTier.HEAVY)
            .maxDistance(192)
            .timing(16, 12, 13)
            .pulse(455 / 3.0) // the two whistles are 5 and 6 times this
            .notes(1, HornNote.of("low", 0.84f), HornNote.of("mid", 1.0f), HornNote.of("high", 1.19f))
            .shape(Shapes.or(Block.box(1, 4, 14, 15, 12, 16), Block.box(2, 5, 0, 8, 11, 14), Block.box(11, 6, 3, 15, 10, 14)))
            .outline(HornOutlines.BRITISH_WHISTLE)
            .build());

    /**
     * Command-only copies named {@code new_<id>}: same model and behaviour, but synthesized and tunable. The number is
     * the pitch of the recording (of the settled draft, for a horn without one) in Hz; the clips are tuned from it to the closest note of the scale. It is also read by
     * {@code tools/audio/synth/horn-clips.mjs}, which generates the clips.
     */
    public static final List<HornDefinition> SYNTHESIZED = List.of(
            synthesized(BIKE_BELL, 1892.0),
            synthesized(BULB_HORN, 430.6),
            synthesized(SCOOTER_BEEP, 415.6),
            synthesized(KLAXON_HORN, 170.8),
            synthesized(CAR_DUAL_HORN, 403.1),
            synthesized(BRASS_BUGLE, 461.3),
            synthesized(TRUCK_AIRHORN, 207.0),
            synthesized(DIESEL_TRAIN_HORN, 241.1),
            synthesized(STEAM_CHIME_WHISTLE, 369.3),
            synthesized(SHIP_FOGHORN, 85.0),
            synthesized(AIRSHIP_TYFON, 129.4),
            synthesized(SUBMARINE_KLAXON, 226.8),
            synthesized(JERICHO_SIREN, 410.0));

    private HornDefinitions() {}

    private static HornDefinition synthesized(HornDefinition original, double hz) {
        return HornRegistry.registerCommandOnly(HornDefinition.synthesized(id("new_" + original.name()), original, hz));
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(CreateHorns.MOD_ID, path);
    }

    /** Forces class init so all built-in horns are in {@link HornRegistry} before registries fire. */
    public static void bootstrap() {}
}
