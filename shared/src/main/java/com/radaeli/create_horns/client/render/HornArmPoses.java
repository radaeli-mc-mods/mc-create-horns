package com.radaeli.create_horns.client.render;

import org.jetbrains.annotations.Nullable;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** How players hold the Bike Bell and the Bulb Horn. Each loader has its own way to make the model use these. */
public final class HornArmPoses {
    public enum Pose {
        BELL_HOLD,
        /** Moves both arms. */
        BELL_PULL,
        BULB,
        /** The hand that pulls the lever: its own item does not pose it. */
        FREE
    }

    private HornArmPoses() {}

    /** The pose of the arm that carries {@code stack}, or {@code null} when it is not up to the mod. */
    public static @Nullable Pose of(LivingEntity entity, InteractionHand hand, ItemStack stack) {
        if (BikeBellPose.isBell(stack)) return BikeBellPose.armPose(entity, hand);
        return BulbHornPose.active(entity, hand) ? Pose.BULB : null;
    }

    public static void apply(Pose pose, HumanoidModel<?> model, LivingEntity entity, HumanoidArm arm) {
        switch (pose) {
            case BELL_HOLD, BELL_PULL -> BikeBellPose.poseArms(model, entity, arm);
            case BULB -> BulbHornPose.poseArm(model, entity, arm);
            case FREE -> {}
        }
    }
}
