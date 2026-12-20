package com.radaeli.create_horns.compat.loconautics.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.radaeli.create_horns.compat.loconautics.LoconauticsCompat;

@Pseudo
@Mixin(targets = "com.lycoris.loconautics.content.analogcontroller.TrainHorn", remap = false)
public abstract class TrainHornMixin {
    @Inject(method = "nearestWhistle", at = @At("RETURN"), cancellable = true)
    private static void createHorns$findHorn(ServerLevel level, BlockPos pos, CallbackInfoReturnable<BlockPos> cir) {
        if (cir.getReturnValue() == null) cir.setReturnValue(LoconauticsCompat.nearestHorn(level, pos));
    }

    @Inject(method = "sound(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/core/BlockPos;ZF)V", at = @At("HEAD"))
    private static void createHorns$sound(ServerPlayer player, BlockPos pos, boolean down, float strength, CallbackInfo ci) {
        LoconauticsCompat.soundConsist(player.serverLevel(), pos, down);
    }

    @Inject(method = "blow(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;ZF)V", at = @At("HEAD"))
    private static void createHorns$blow(ServerLevel level, BlockPos pos, boolean down, float strength, CallbackInfo ci) {
        LoconauticsCompat.blow(level, pos, down);
    }
}
