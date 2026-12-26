package com.radaeli.create_horns.client.mixin;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.lwjgl.openal.ALC10;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.ChannelAccess;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.world.phys.Vec3;

import com.radaeli.create_horns.client.ClientHornManager;
import com.radaeli.create_horns.client.sound.HornSoundInstance;

/**
 * The game puts the listener on the camera every frame but moves sounds only every tick. On a moving vehicle that
 * makes a horn jump around its passenger, so the horns are moved in the same step as the listener.
 */
@Mixin(SoundEngine.class)
abstract class HornSoundFollowMixin {
    @Shadow @Final private Map<SoundInstance, ChannelAccess.ChannelHandle> instanceToChannel;

    @ModifyArg(method = "updateSource", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/sounds/SoundEngineExecutor;execute(Ljava/lang/Runnable;)V"))
    private Runnable create_horns$moveWithListener(Runnable moveListener) {
        if (!ClientHornManager.onListener()) return moveListener;
        List<Runnable> moves = new ArrayList<>();
        instanceToChannel.forEach((sound, handle) -> {
            if (!(sound instanceof HornSoundInstance horn)) return;
            Vec3 pos = horn.reposition();
            // runs at once, as it is called from the sound thread
            if (pos != null) moves.add(() -> handle.execute(channel -> channel.setSelfPosition(pos)));
        });
        if (moves.isEmpty()) return moveListener;
        return () -> {
            // OpenAL mixes on a thread of its own: without this it could catch the listener moved and the horns not yet
            long context = ALC10.alcGetCurrentContext();
            ALC10.alcSuspendContext(context);
            try {
                moveListener.run();
                moves.forEach(Runnable::run);
            } finally {
                ALC10.alcProcessContext(context);
            }
        };
    }
}
