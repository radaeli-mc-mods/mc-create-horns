package com.radaeli.create_horns.client.render;

import java.util.HashMap;
import java.util.Map;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.createmod.catnip.animation.AnimationTickHolder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.common.asm.enumextension.EnumProxy;
import net.neoforged.neoforge.client.IArmPoseTransformer;
import net.neoforged.neoforge.client.event.RenderHandEvent;

import com.radaeli.create_horns.api.HornPhase;
import com.radaeli.create_horns.client.anim.BikeBellAnimator;
import com.radaeli.create_horns.client.anim.EnvelopeProgress;
import com.radaeli.create_horns.content.BikeBellPreviewItem;
import com.radaeli.create_horns.network.BikeBellGesturePayload;
import com.radaeli.create_horns.server.BikeBellCycle;

/** The carrying hand stays steady while the other hand follows the actual lever pivot. */
public final class BikeBellPose {
    public static final EnumProxy<HumanoidModel.ArmPose> HOLD = new EnumProxy<>(HumanoidModel.ArmPose.class,
            false, (IArmPoseTransformer) BikeBellPose::poseArms);
    public static final EnumProxy<HumanoidModel.ArmPose> POSE = new EnumProxy<>(HumanoidModel.ArmPose.class,
            true, (IArmPoseTransformer) BikeBellPose::poseArms);
    private static final Map<LivingEntity, BikeBellPose> ACTIVE = new HashMap<>();
    private final BikeBellAnimator animator = new BikeBellAnimator();
    private final EnvelopeProgress frame = new EnvelopeProgress();
    private InteractionHand hand;
    private float lift, previousLift;
    private boolean lowering;

    static boolean isBell(ItemStack stack) {
        return stack.getItem() instanceof BikeBellPreviewItem;
    }

    public static void receive(BikeBellGesturePayload payload) {
        var level = Minecraft.getInstance().level;
        if (level == null || !(level.getEntity(payload.playerId()) instanceof LivingEntity player)) return;
        BikeBellPose pose = ACTIVE.computeIfAbsent(player, key -> new BikeBellPose());
        pose.hand = payload.hand();
        pose.lowering = payload.stage() == BikeBellGesturePayload.Stage.LOWER;
        if (payload.stage() == BikeBellGesturePayload.Stage.PULL) {
            pose.frame.phase = HornPhase.ONESHOT;
            pose.frame.phaseStart++;
        }
    }

    static void tick() {
        if (Minecraft.getInstance().isPaused()) return;
        ACTIVE.entrySet().removeIf(entry -> {
            var player = entry.getKey();
            var pose = entry.getValue();
            if (player.isRemoved() || !player.isAlive() || !isBell(player.getItemInHand(pose.hand))) return true;
            pose.previousLift = pose.lift;
            pose.lift = Mth.clamp(pose.lift + (pose.lowering ? -1f : 1f) / BikeBellCycle.REACH, 0, 1);
            pose.animator.tick(pose.frame);
            return pose.lowering && pose.previousLift == 0 && pose.animator.isAtRest();
        });
    }

    static void clear() {
        ACTIVE.clear();
    }

    private float raised() {
        float t = Mth.lerp(AnimationTickHolder.getPartialTicks(), previousLift, lift);
        return t * t * (3 - 2 * t);
    }

    private static BikeBellPose carrier(LivingEntity player, boolean right) {
        var pose = ACTIVE.get(player);
        InteractionHand hand = right == (player.getMainArm() == HumanoidArm.RIGHT)
                ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
        return pose != null && pose.hand == hand ? pose : null;
    }

    public static boolean operating(LivingEntity player, InteractionHand hand) {
        var pose = ACTIVE.get(player);
        return pose != null && pose.hand != hand && (!pose.lowering || pose.previousLift > 0);
    }

    static HumanoidModel.ArmPose armPose(LivingEntity player, InteractionHand hand) {
        // A two-handed main pose overrides the offhand pose in PlayerRenderer.
        // Claim both arms only for the duration of a gesture.
        var pose = ACTIVE.get(player);
        if (pose == null || (pose.lowering && pose.previousLift == 0)) return HOLD.getValue();
        return pose.hand == hand ? POSE.getValue() : HumanoidModel.ArmPose.EMPTY;
    }

    static void onHand(RenderHandEvent event) {
        if (operating(Minecraft.getInstance().player, event.getHand())) event.setCanceled(true);
    }

    static void placeHand(PoseStack ms, LocalPlayer player, HumanoidArm arm, float equip) {
        var pose = carrier(player, arm == HumanoidArm.RIGHT);
        float up = pose == null ? 0 : pose.raised();
        int side = arm == HumanoidArm.RIGHT ? 1 : -1;
        ms.translate(side * (.405f - .235f * up), -.39f + .15f * up - (pose == null ? .6f * equip : 0),
                -.74f - .19f * up);
    }

    private static void poseArms(HumanoidModel<?> model, LivingEntity player, HumanoidArm arm) {
        if (HornRenderSetup.renderingEntity() == null) return;
        boolean right = arm == HumanoidArm.RIGHT;
        int side = right ? 1 : -1;
        var pose = carrier(player, right);
        float up = pose == null ? 0 : pose.raised();
        var support = right ? model.rightArm : model.leftArm;
        support.xRot = -(54 + 30 * up) * Mth.DEG_TO_RAD;
        support.yRot = -side * 12 * up * Mth.DEG_TO_RAD;
        if (up > 0) {
            var other = right ? model.leftArm : model.rightArm;
            Matrix4f lever = pose.animator.pose(pose.frame, AnimationTickHolder.getPartialTicks())[BikeBellAnimator.LEVER];
            float pull = -lever.m01() / .7071f;
            InteractionHand free = pose.hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
            float rest = isBell(player.getItemInHand(free)) ? -54 * Mth.DEG_TO_RAD : other.xRot;
            other.xRot = Mth.lerp(up, rest, -(94 + 3 * pull) * Mth.DEG_TO_RAD);
            other.yRot = side * up * (15 + 8 * pull) * Mth.DEG_TO_RAD;
        }
    }

    static void transform(Entity holder, ItemDisplayContext context, PoseStack ms, Matrix4f[] parts,
                          MultiBufferSource buffer, int light) {
        boolean right = context == ItemDisplayContext.FIRST_PERSON_RIGHT_HAND
                || context == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
        int side = right ? 1 : -1;
        var pose = holder instanceof LivingEntity entity ? carrier(entity, right) : null;
        float up = pose == null ? 0 : pose.raised();
        if (pose != null) {
            var matrices = pose.animator.pose(pose.frame, AnimationTickHolder.getPartialTicks());
            for (int i = 0; i < matrices.length; i++) parts[i].set(matrices[i]);
        }

        float scale = context.firstPerson() ? .68f : .85f;
        float yaw = right ? -155 : -25;
        if (context.firstPerson()) {
            if (holder instanceof AbstractClientPlayer player && !player.isInvisible()
                    && Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(player) instanceof PlayerRenderer renderer) {
                arm(ms, renderer, player, buffer, light, side, 0, -.095f, .045f, 21 + 12 * up);
                if (up > 0) {
                    // Track the paddle centre relative to the bottom of the mounting plate.
                    Vector3f tip = parts[BikeBellAnimator.LEVER].transformPosition(new Vector3f(13, 8.5f, 13.5f).div(16))
                            .sub(.5f, .5f, 1).rotateX(Mth.HALF_PI).rotateY(yaw * Mth.DEG_TO_RAD).mul(scale);
                    arm(ms, renderer, player, buffer, light, -side,
                            tip.x - side * (.09f + .58f * (1 - up)), tip.y - .44f * (1 - up), tip.z + .035f, 42);
                }
            }
        } else {
            ms.mulPose(Axis.XP.rotationDegrees(36 - 30 * up));
        }
        ms.mulPose(Axis.YP.rotationDegrees(yaw));
        ms.mulPose(Axis.XP.rotationDegrees(90));
        ms.scale(scale, scale, scale);
        ms.translate(0, 0, -.5f);
    }

    private static void arm(PoseStack ms, PlayerRenderer renderer, AbstractClientPlayer player, MultiBufferSource buffer,
                            int light, int side, float x, float y, float z, float yaw) {
        ms.pushPose();
        ms.translate(x, y, z);
        ms.mulPose(Axis.YP.rotationDegrees(side * yaw));
        ms.mulPose(Axis.XP.rotationDegrees(-65));
        ms.mulPose(Axis.YP.rotationDegrees(180));
        ms.translate(side * 6 / 16f, -11.5f / 16f, 0);
        if (side > 0) renderer.renderRightHand(ms, buffer, light, player);
        else renderer.renderLeftHand(ms, buffer, light, player);
        ms.popPose();
    }
}
