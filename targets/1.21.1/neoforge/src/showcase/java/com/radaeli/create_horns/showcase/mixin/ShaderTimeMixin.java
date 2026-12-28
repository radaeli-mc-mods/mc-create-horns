package com.radaeli.create_horns.showcase.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import com.radaeli.create_horns.showcase.film.FrameClock;

/** Water, light and everything else that shaders move by themselves keep the pace of the film. Only with Iris. */
@Pseudo
@Mixin(targets = "net.irisshaders.iris.uniforms.SystemTimeUniforms$Timer", remap = false)
abstract class ShaderTimeMixin {
    @ModifyVariable(method = "beginFrame", at = @At("HEAD"), argsOnly = true, remap = false)
    private long create_horns_showcase$filmTime(long time) {
        return FrameClock.running() ? FrameClock.nanos() : time;
    }
}
