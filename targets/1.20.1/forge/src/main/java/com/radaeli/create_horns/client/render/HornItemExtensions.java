package com.radaeli.create_horns.client.render;

import java.util.EnumMap;
import java.util.Map;

import org.jetbrains.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

import com.radaeli.create_horns.client.render.HornArmPoses.Pose;

/** How the horns that go in a hand are drawn and held. */
public final class HornItemExtensions implements IClientItemExtensions {
    private static final Map<Pose, HumanoidModel.ArmPose> POSES = new EnumMap<>(Pose.class);

    static {
        add(Pose.BELL_HOLD, "CREATE_HORNS_BIKE_BELL_HOLD", false);
        add(Pose.BELL_PULL, "CREATE_HORNS_BIKE_BELL", true);
        add(Pose.BULB, "CREATE_HORNS_BULB_HONK", false);
        POSES.put(Pose.FREE, HumanoidModel.ArmPose.EMPTY);
    }

    private @Nullable HandheldHornItemRenderer renderer;

    private static void add(Pose pose, String name, boolean twoHanded) {
        POSES.put(pose, HumanoidModel.ArmPose.create(name, twoHanded, (model, entity, arm) -> HornArmPoses.apply(pose, model, entity, arm)));
    }

    @Override
    public boolean applyForgeHandTransform(PoseStack ms, LocalPlayer player, HumanoidArm arm, ItemStack stack,
                                           float partialTick, float equipProcess, float swingProcess) {
        if (BikeBellPose.isBell(stack)) {
            BikeBellPose.placeHand(ms, player, arm, equipProcess);
            return true;
        }
        // Cancel only the vertical equip dip from itemUsed(). Keep vanilla's other transforms.
        if (BulbHornPose.suppressEquip(player, arm, stack)) ms.translate(0, 0.6f * equipProcess, 0);
        return false;
    }

    @Override
    public HumanoidModel.@Nullable ArmPose getArmPose(LivingEntity entity, InteractionHand hand, ItemStack stack) {
        Pose pose = HornArmPoses.of(entity, hand, stack);
        return pose == null ? null : POSES.get(pose);
    }

    @Override
    public BlockEntityWithoutLevelRenderer getCustomRenderer() {
        if (renderer == null) renderer = new HandheldHornItemRenderer();
        return renderer;
    }
}
