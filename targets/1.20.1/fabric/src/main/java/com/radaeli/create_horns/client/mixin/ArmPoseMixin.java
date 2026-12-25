package com.radaeli.create_horns.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import com.radaeli.create_horns.client.render.BikeBellPose;
import com.radaeli.create_horns.client.render.HornArmPoses;

/** Poses the arms of a player with the Bike Bell or the Bulb Horn in place of the game. */
@Mixin(HumanoidModel.class)
abstract class ArmPoseMixin {
    @Inject(method = "poseRightArm", at = @At("HEAD"), cancellable = true)
    private void createHorns$right(LivingEntity entity, CallbackInfo ci) {
        createHorns$pose(entity, HumanoidArm.RIGHT, ci);
    }

    @Inject(method = "poseLeftArm", at = @At("HEAD"), cancellable = true)
    private void createHorns$left(LivingEntity entity, CallbackInfo ci) {
        createHorns$pose(entity, HumanoidArm.LEFT, ci);
    }

    private void createHorns$pose(LivingEntity entity, HumanoidArm arm, CallbackInfo ci) {
        if (!(entity instanceof Player)) return;
        InteractionHand hand = arm == entity.getMainArm() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
        // The arm at the lever belongs to the arm that carries the bell, whichever the game poses first
        if (BikeBellPose.operating(entity, hand)) {
            ci.cancel();
            return;
        }
        HornArmPoses.Pose pose = HornArmPoses.of(entity, hand, entity.getItemInHand(hand));
        if (pose == null) return;
        HornArmPoses.apply(pose, (HumanoidModel<?>) (Object) this, entity, arm);
        ci.cancel();
    }
}
