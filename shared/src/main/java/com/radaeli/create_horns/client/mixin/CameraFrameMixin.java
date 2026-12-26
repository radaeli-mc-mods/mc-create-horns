package com.radaeli.create_horns.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;

import com.radaeli.create_horns.client.ClientHornManager;

/** The one moment when the camera and everything drawn around it are known to be at the same point in time. */
@Mixin(Camera.class)
abstract class CameraFrameMixin {
    @Inject(method = "setup", at = @At("TAIL"))
    private void create_horns$noteHorns(BlockGetter level, Entity entity, boolean detached, boolean mirrored,
                                        float partialTick, CallbackInfo ci) {
        ClientHornManager.onCamera((Camera) (Object) this, partialTick);
    }
}
