package com.radaeli.create_horns.showcase.mixin;

import org.lwjgl.openal.AL;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.SOFTSourceSpatialize;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mojang.blaze3d.audio.Channel;

import com.radaeli.create_horns.showcase.symphony.FlatSound;

/** Sounds from no side and at no distance, from their first moment, while {@link FlatSound} is on. */
@Mixin(Channel.class)
abstract class ChannelMixin {
    @Shadow
    @Final
    private int source;

    @Inject(method = "play", at = @At("HEAD"))
    private void create_horns_showcase$flat(CallbackInfo info) {
        if (FlatSound.on() && AL.getCapabilities().AL_SOFT_source_spatialize) {
            AL10.alSourcei(source, SOFTSourceSpatialize.AL_SOURCE_SPATIALIZE_SOFT, AL10.AL_FALSE);
        }
    }
}
