package com.radaeli.create_horns.compat.loconautics.mixin;

import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.lycoris.loconautics.content.boiler.BoilerStructure;
import com.radaeli.create_horns.compat.loconautics.LoconauticsCompat;

@Pseudo
@Mixin(targets = "com.lycoris.loconautics.content.boiler.firebox.BoilerWhistles", remap = false)
public abstract class BoilerWhistlesMixin {
    @Inject(method = "poweredOnBoiler", at = @At("RETURN"))
    private static void createHorns$powered(ServerLevel level, BoilerStructure boiler, CallbackInfoReturnable<Set<BlockPos>> cir) {
        LoconauticsCompat.addPoweredHorns(level, boiler, cir.getReturnValue());
    }
}
