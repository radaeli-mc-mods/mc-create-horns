package com.radaeli.create_horns.client.mixin;

import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.audio.SoundBuffer;

import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.ChannelAccess;
import net.minecraft.client.sounds.SoundEngine;

import com.radaeli.create_horns.client.sound.HornSoundInstance;
import com.radaeli.create_horns.client.sound.PulseLock;

/**
 * Tells {@link PulseLock} that a clip started. The game starts it from the queue of its channel once the clip is read,
 * so what goes into the same queue right after runs right after, on the sound thread.
 */
@Mixin(SoundEngine.class)
abstract class PulseLockMixin {
    @WrapOperation(method = "play", at = @At(value = "INVOKE", ordinal = 0,
            target = "Ljava/util/concurrent/CompletableFuture;thenAccept(Ljava/util/function/Consumer;)Ljava/util/concurrent/CompletableFuture;"))
    private CompletableFuture<Void> createHorns$started(CompletableFuture<SoundBuffer> clip, Consumer<SoundBuffer> start,
                                                        Operation<CompletableFuture<Void>> original,
                                                        @Local(argsOnly = true) SoundInstance sound,
                                                        @Local ChannelAccess.ChannelHandle channel) {
        if (!(sound instanceof HornSoundInstance)) return original.call(clip, start);
        Consumer<SoundBuffer> startAndTell = buffer -> {
            start.accept(buffer);
            channel.execute(source -> PulseLock.onPlay(sound, source));
        };
        return original.call(clip, startAndTell);
    }
}
