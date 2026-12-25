package com.radaeli.create_horns.gametest.mixin;

import java.util.Collection;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.gametest.framework.GameTestRegistry;
import net.minecraft.gametest.framework.TestFunction;

/** Create registers GameTests too, and Fabric has no setting to leave them out. */
@Mixin(GameTestRegistry.class)
abstract class GameTestRegistryMixin {
    @Inject(method = "getAllTestFunctions", at = @At("RETURN"), cancellable = true)
    private static void createHorns$onlyOurs(CallbackInfoReturnable<Collection<TestFunction>> cir) {
        cir.setReturnValue(cir.getReturnValue().stream().filter(test -> test.getTestName().startsWith("create_horns.")).toList());
    }
}
