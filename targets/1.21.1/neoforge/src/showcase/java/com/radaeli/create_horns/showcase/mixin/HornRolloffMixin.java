package com.radaeli.create_horns.showcase.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.radaeli.create_horns.client.sound.HornRolloff;
import com.radaeli.create_horns.showcase.symphony.FlatSound;

/** Every horn as loud as if the ear were in it, while {@link FlatSound} is on. */
@Mixin(HornRolloff.class)
abstract class HornRolloffMixin {
    @Inject(method = "gain(DFF)F", at = @At("HEAD"), cancellable = true)
    private static void create_horns_showcase$flat(double distance, float maxDistance, float fullDistance, CallbackInfoReturnable<Float> gain) {
        if (FlatSound.on()) gain.setReturnValue(1f);
    }
}
