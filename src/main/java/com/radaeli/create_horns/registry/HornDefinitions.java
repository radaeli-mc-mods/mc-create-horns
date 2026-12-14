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
 * The built-in horns. Phase 1 registers the four pilots (one per tier). Shapes are north-facing hitboxes in
 * pixels (the horn's mouth points north; the mount sits on the south face), taken from the bounds of the
 * static model plus its moving partials in models/block/<id>/ (2026-12-10). Clip timings must match the
 * audio pipeline's clips (placeholder clips measured 2026-12-10).
 */
public final class HornDefinitions {
    public static final HornDefinition BIKE_BELL = HornRegistry.register(HornDefinition.builder(id("bike_bell"))
            .tier(HornTier.LIGHT)
            .maxDistance(24)
            .volume(0.8f)
            .audioMode(AudioMode.ONESHOT)
            .oneshotTicks(36)
            .handheld()
            .notes(1, HornNote.of("low", 0.89f), HornNote.of("mid", 1.0f), HornNote.of("high", 1.12f))
            .shape(5, 5, 8, 14, 11, 16) // rig doc: dome, lever and bracket
            .build());

    public static final HornDefinition KLAXON_HORN = HornRegistry.register(HornDefinition.builder(id("klaxon_horn"))
            .tier(HornTier.MEDIUM)
            .maxDistance(64)
            .volume(0.9f)
            .audioMode(AudioMode.THREE_PART)
            .timing(10, 8, 17)
            .notes(1, HornNote.of("low", 0.89f), HornNote.of("mid", 1.0f), HornNote.of("high", 1.12f))
            .shape(3, 2, 2, 13, 14, 16) // rig doc: one box
            .build());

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

    public static final HornDefinition SHIP_FOGHORN = HornRegistry.register(HornDefinition.builder(id("ship_foghorn"))
            .tier(HornTier.COLOSSAL)
            .maxDistance(384)
            .volume(1.0f)
            .audioMode(AudioMode.THREE_PART)
            .timing(18, 24, 34)
            .multiblock(HornMultiblock.TWO_BLOCK)
            .notes(1, HornNote.of("low", 0.84f), HornNote.of("mid", 1.0f), HornNote.of("high", 1.19f))
            // back = chamber/diaphragm on the placed block, front = mouth one block further north
            .shape(Shapes.block())
            .frontShape(Block.box(1, 0, 0, 15, 16, 16)) // rig doc: bell + cradle
            .build());

    private HornDefinitions() {}

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(CreateHorns.MOD_ID, path);
    }

    /** Forces class init so the pilots are in {@link HornRegistry} before registries fire. */
    public static void bootstrap() {}
}
