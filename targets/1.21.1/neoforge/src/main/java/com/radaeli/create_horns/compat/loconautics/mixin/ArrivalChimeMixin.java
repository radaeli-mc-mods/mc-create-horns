package com.radaeli.create_horns.compat.loconautics.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import com.simibubi.create.content.trains.entity.ArrivalSoundQueue;
import com.radaeli.create_horns.compat.loconautics.LoconauticsCompat;

@Pseudo
@Mixin(targets = "com.lycoris.loconautics.content.schedule.ArrivalChime", remap = false)
public abstract class ArrivalChimeMixin {
    @Redirect(method = "lambda$start$0", at = @At(value = "INVOKE",
            target = "Lcom/simibubi/create/content/trains/entity/ArrivalSoundQueue;isPlayable(Lnet/minecraft/world/level/block/state/BlockState;)Z"))
    private static boolean createHorns$playable(BlockState state) {
        return ArrivalSoundQueue.isPlayable(state) || LoconauticsCompat.isPlayable(state);
    }

    @Redirect(method = "play", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerLevel;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"))
    private BlockState createHorns$arrival(ServerLevel level, BlockPos pos) {
        LoconauticsCompat.arrival(level, pos);
        return level.getBlockState(pos);
    }
}
