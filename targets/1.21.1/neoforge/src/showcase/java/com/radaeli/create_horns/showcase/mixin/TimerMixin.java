package com.radaeli.create_horns.showcase.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.client.DeltaTracker;

import com.radaeli.create_horns.showcase.film.FrameClock;

/** The game goes from picture to picture of the film instead of following the clock. */
@Mixin(DeltaTracker.Timer.class)
abstract class TimerMixin {
    @Inject(method = "advanceTime", at = @At("HEAD"), cancellable = true)
    private void create_horns_showcase$advance(long time, boolean game, CallbackInfoReturnable<Integer> ticks) {
        if (FrameClock.running()) ticks.setReturnValue(FrameClock.advance());
    }

    @Inject(method = "getGameTimeDeltaPartialTick", at = @At("HEAD"), cancellable = true)
    private void create_horns_showcase$partialTick(boolean runsNormally, CallbackInfoReturnable<Float> partialTick) {
        if (FrameClock.running()) partialTick.setReturnValue(FrameClock.partialTick());
    }

    @Inject(method = {"getGameTimeDeltaTicks", "getRealtimeDeltaTicks"}, at = @At("HEAD"), cancellable = true)
    private void create_horns_showcase$deltaTicks(CallbackInfoReturnable<Float> ticks) {
        if (FrameClock.running()) ticks.setReturnValue(FrameClock.deltaTicks());
    }
}
