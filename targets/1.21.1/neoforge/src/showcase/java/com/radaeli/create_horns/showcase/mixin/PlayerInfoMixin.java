package com.radaeli.create_horns.showcase.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.mojang.authlib.GameProfile;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.PlayerSkin;

import com.radaeli.create_horns.showcase.ShowcaseSkin;

/** Dresses the player of this client, and with it the conductor, in {@link ShowcaseSkin}. */
@Mixin(PlayerInfo.class)
abstract class PlayerInfoMixin {
    @Shadow
    @Final
    private GameProfile profile;

    @Inject(method = "getSkin", at = @At("HEAD"), cancellable = true)
    private void create_horns_showcase$skin(CallbackInfoReturnable<PlayerSkin> skin) {
        if (Minecraft.getInstance().isLocalPlayer(profile.getId())) skin.setReturnValue(ShowcaseSkin.SKIN);
    }
}
