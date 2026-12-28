package com.radaeli.create_horns.showcase.symphony;

import java.util.function.DoubleUnaryOperator;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.jetbrains.annotations.Nullable;

import com.radaeli.create_horns.showcase.CreateHornsShowcaseMod;
import com.radaeli.create_horns.showcase.clip.ClipDirector;

/** A field of view that changes on every frame. The option of the game only knows whole degrees, once a tick. */
@EventBusSubscriber(modid = CreateHornsShowcaseMod.MOD_ID, value = Dist.CLIENT)
final class Lens {
    private static @Nullable DoubleUnaryOperator zoom;

    private Lens() {}

    /** @param degrees for a tick of the clip, or null for the option of the game */
    static void set(@Nullable DoubleUnaryOperator degrees) {
        zoom = degrees;
    }

    @SubscribeEvent
    static void onFov(ViewportEvent.ComputeFov event) {
        if (zoom == null || !event.usedConfiguredFov()) return;
        if (ClipDirector.playing()) event.setFOV(zoom.applyAsDouble(ClipDirector.time((float) event.getPartialTick())));
        else zoom = null;
    }
}
