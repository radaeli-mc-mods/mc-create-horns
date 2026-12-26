package com.radaeli.create_horns.client.mixin;

import java.util.Map;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.Camera;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.ChannelAccess;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.world.phys.Vec3;

import com.radaeli.create_horns.client.ClientHornManager;
import com.radaeli.create_horns.client.McVersion;
import com.radaeli.create_horns.client.sound.HornSoundInstance;

/**
 * The game puts the listener on the camera every frame but moves sounds only every tick. On a moving vehicle that
 * makes a horn jump around its passenger, so the horns are moved along with the listener.
 */
@Mixin(SoundEngine.class)
abstract class HornSoundFollowMixin {
    @Shadow @Final private Map<SoundInstance, ChannelAccess.ChannelHandle> instanceToChannel;

    @Inject(method = "updateSource", at = @At("TAIL"))
    private void create_horns$followFrame(Camera camera, CallbackInfo ci) {
        if (!camera.isInitialized() || !ClientHornManager.onFrame(McVersion.partialTick(camera))) return;
        instanceToChannel.forEach((sound, handle) -> {
            if (!(sound instanceof HornSoundInstance horn)) return;
            Vec3 pos = horn.reposition();
            // queued behind the listener's own move, on the sound thread
            if (pos != null) handle.execute(channel -> channel.setSelfPosition(pos));
        });
    }
}
