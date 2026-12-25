package com.radaeli.create_horns.client.render;

import net.minecraft.client.model.HumanoidModel.ArmPose;
import net.neoforged.fml.common.asm.enumextension.EnumProxy;
import net.neoforged.neoforge.client.IArmPoseTransformer;

import com.radaeli.create_horns.client.render.HornArmPoses.Pose;

/** Parameters of the arm poses that {@code META-INF/enumextensions.json} adds to the game. */
public final class HornArmPoseParams {
    public static final EnumProxy<ArmPose> BELL_HOLD = proxy(Pose.BELL_HOLD, false);
    public static final EnumProxy<ArmPose> BELL_PULL = proxy(Pose.BELL_PULL, true);
    public static final EnumProxy<ArmPose> BULB = proxy(Pose.BULB, false);

    private HornArmPoseParams() {}

    private static EnumProxy<ArmPose> proxy(Pose pose, boolean twoHanded) {
        return new EnumProxy<>(ArmPose.class, twoHanded,
                (IArmPoseTransformer) (model, entity, arm) -> HornArmPoses.apply(pose, model, entity, arm));
    }

    static ArmPose get(Pose pose) {
        return switch (pose) {
            case BELL_HOLD -> BELL_HOLD.getValue();
            case BELL_PULL -> BELL_PULL.getValue();
            case BULB -> BULB.getValue();
            case FREE -> ArmPose.EMPTY;
        };
    }
}
