package com.radaeli.create_horns.testutil;

import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;

import com.radaeli.create_horns.api.AudioMode;
import com.radaeli.create_horns.api.HornDefinition;
import com.radaeli.create_horns.api.HornNote;
import com.radaeli.create_horns.api.HornRegistry;
import com.radaeli.create_horns.api.HornTier;
import com.radaeli.create_horns.content.HornBlockEntity;
import com.radaeli.create_horns.registry.HornDefinitions;
import com.radaeli.create_horns.registry.ModBlocks;

/** Puts another definition in the place of a horn of the catalog, until it is closed. */
public final class HornSwap implements AutoCloseable {
    /** Horns as an addon may still register them: a few notes that change the speed of one set of clips. */
    public static final HornDefinition UNTUNED = HornDefinition.builder(HornDefinitions.SCOOTER_BEEP.id())
            .tier(HornTier.LIGHT).maxDistance(32).timing(6, 6, 8)
            .notes(1, HornNote.of("low", 0.89f), HornNote.of("mid", 1.0f), HornNote.of("high", 1.12f)).build();
    public static final HornDefinition UNTUNED_ONESHOT = HornDefinition.builder(HornDefinitions.BIKE_BELL.id())
            .tier(HornTier.LIGHT).maxDistance(24).audioMode(AudioMode.ONESHOT).oneshotTicks(19).oneshotRepeatTicks(9)
            .notes(1, HornNote.of("low", 0.89f), HornNote.of("mid", 1.0f), HornNote.of("high", 1.12f)).build();

    private final HornDefinition original;

    public HornSwap(HornDefinition replacement) {
        original = catalog().put(replacement.id(), replacement);
    }

    @Override
    public void close() {
        catalog().put(original.id(), original);
    }

    /** Places {@link #UNTUNED}. Blocks keep the definition they were registered with, so the block entity stands in. */
    public static HornBlockEntity placeUntuned(TestWorldHarness world, BlockPos pos) {
        return world.placeHorn(new HornBlockEntity(pos, ModBlocks.get(HornDefinitions.SCOOTER_BEEP).defaultBlockState()) {
            @Override
            public HornDefinition definition() {
                return UNTUNED;
            }
        });
    }

    /** The frozen registry. */
    @SuppressWarnings("unchecked")
    private static Map<ResourceLocation, HornDefinition> catalog() {
        try {
            var store = HornRegistry.class.getDeclaredField("DEFAULT");
            store.setAccessible(true);
            var definitions = store.getType().getDeclaredField("definitions");
            definitions.setAccessible(true);
            return (Map<ResourceLocation, HornDefinition>) definitions.get(store.get(null));
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }
}
