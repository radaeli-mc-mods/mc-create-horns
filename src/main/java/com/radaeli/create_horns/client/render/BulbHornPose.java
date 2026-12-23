package com.radaeli.create_horns.client.render;

import java.util.HashMap;
import java.util.Map;

import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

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
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import com.radaeli.create_horns.api.HornPhase;
import com.radaeli.create_horns.client.anim.BulbHornAnimator;
import com.radaeli.create_horns.client.anim.EnvelopeProgress;
import com.radaeli.create_horns.client.anim.SpringDamper;
import com.radaeli.create_horns.content.HandheldHornItem;
import com.radaeli.create_horns.network.BulbHonkPayload;
import com.radaeli.create_horns.network.BulbReleasePayload;
import com.radaeli.create_horns.registry.HornDefinitions;

/** One gesture per player, advanced even when their hand is outside the camera frustum. */
public final class BulbHornPose {
    public static final EnumProxy<HumanoidModel.ArmPose> POSE = new EnumProxy<>(HumanoidModel.ArmPose.class,
            false, (IArmPoseTransformer) BulbHornPose::poseArm);

    private static final Map<LivingEntity, BulbHornPose> ACTIVE = new HashMap<>();
    private static final float RAISE_DEGREES = 58;
    private static final int TAP_TICKS = 4;
    private static final int HOLD_GAP_TICKS = 1; // 50 ms at 20 TPS
    private static final int EQUIP_TICKS = 4; // use tick plus three interpolated steps of 0.4
    private static InteractionHand localHand;
    private static InteractionHand equipHand;
    private static int equipTicks;
    private static int inputTicks;
    private final Squeeze main = new Squeeze();
    private final Squeeze off = new Squeeze();
    private final SpringDamper lift = new SpringDamper(32, 0.72f);
    private InteractionHand hand;
    private boolean dual;
    private int interval;
    private int age;

    private static final class Squeeze {
        final BulbHornAnimator animator = new BulbHornAnimator();
        final EnvelopeProgress frame = new EnvelopeProgress();

        void press() {
            frame.phase = HornPhase.ONESHOT;
            frame.phaseStart++;
        }
    }

    private Squeeze squeeze(InteractionHand hand) {
        return hand == InteractionHand.MAIN_HAND ? main : off;
    }

    static void onUse(PlayerInteractEvent.RightClickItem event) {
        if (!(event.getEntity() instanceof LocalPlayer player) || !holding(player, event.getHand())) return;
        equipHand = localHand = event.getHand();
        equipTicks = EQUIP_TICKS;
        inputTicks = HOLD_GAP_TICKS;
    }

    static boolean suppressEquip(LocalPlayer player, HumanoidArm arm, ItemStack stack) {
        InteractionHand hand = arm == player.getMainArm() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
        return equipTicks > 0 && equipHand == hand && holding(player, hand) && player.getItemInHand(hand) == stack;
    }

    public static void start(BulbHonkPayload payload) {
        var level = Minecraft.getInstance().level;
        if (level == null || !(level.getEntity(payload.playerId()) instanceof LivingEntity player)) return;
        BulbHornPose pose = ACTIVE.computeIfAbsent(player, ignored -> new BulbHornPose());
        pose.hand = payload.hand();
        pose.dual = payload.dual();
        pose.interval = payload.interval();
        pose.squeeze(pose.hand).press();
        pose.age = 0;
        pose.lift.tune(32, 0.72f).target(1);
    }

    static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.isPaused()) return;
        if (equipTicks > 0) equipTicks--;
        if (localHand != null) {
            boolean cancelled = mc.player == null || mc.screen != null || !holding(mc.player, localHand);
            if (cancelled || inputTicks == 0) {
                if (mc.getConnection() != null) PacketDistributor.sendToServer(BulbReleasePayload.INSTANCE);
                localHand = null;
                inputTicks = 0;
            }
        }
        ACTIVE.entrySet().removeIf(entry -> {
            LivingEntity player = entry.getKey();
            BulbHornPose pose = entry.getValue();
            if (player.isRemoved() || !(active(player, InteractionHand.MAIN_HAND)
                    || active(player, InteractionHand.OFF_HAND))) return true;
            // Remote observers receive accepted honks, not the raw key state.
            boolean waitingForSecond = pose.dual && pose.hand == InteractionHand.MAIN_HAND;
            boolean held = player == mc.player && !waitingForSecond ? localHand != null
                    : pose.age < pose.interval + HOLD_GAP_TICKS;
            if (pose.age++ >= TAP_TICKS && !held && pose.lift.target() != 0) {
                pose.lift.tune(20, 0.82f).target(0);
            }
            pose.lift.tick();
            pose.main.animator.tick(pose.main.frame);
            pose.off.animator.tick(pose.off.frame);
            return pose.lift.target() == 0 && pose.lift.isSettled()
                    && pose.main.animator.isAtRest() && pose.off.animator.isAtRest();
        });
        if (inputTicks > 0 && !mc.options.keyUse.isDown()) inputTicks--;
    }

    static void clear() {
        ACTIVE.clear();
        localHand = null;
        equipTicks = 0;
        inputTicks = 0;
    }

    private static boolean holding(LivingEntity entity, InteractionHand hand) {
        return entity.getItemInHand(hand).getItem() instanceof HandheldHornItem item
                && item.hornDefinition().base() == HornDefinitions.BULB_HORN;
    }

    static boolean active(LivingEntity entity, InteractionHand hand) {
        BulbHornPose pose = ACTIVE.get(entity);
        return pose != null && (pose.dual || pose.hand == hand) && holding(entity, hand);
    }

    private static void poseArm(HumanoidModel<?> model, LivingEntity entity, HumanoidArm arm) {
        BulbHornPose pose = ACTIVE.get(entity);
        if (pose == null) return;
        float up = pose.lift.value(AnimationTickHolder.getPartialTicks());
        var limb = arm == HumanoidArm.RIGHT ? model.rightArm : model.leftArm;
        // Blend from vanilla ITEM and damp walking as the player steadies the horn.
        limb.xRot = limb.xRot * 0.5f * (1 - up) - (18 + RAISE_DEGREES * up) * Mth.DEG_TO_RAD;
        limb.yRot = 0;
    }

    static void transform(@Nullable Entity holder, ItemDisplayContext context, PoseStack ms, Matrix4f[] parts,
                          MultiBufferSource buffer, int light) {
        boolean right = context == ItemDisplayContext.FIRST_PERSON_RIGHT_HAND
                || context == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
        float up = 0;
        if (holder instanceof LivingEntity entity) {
            InteractionHand hand = right == (entity.getMainArm() == HumanoidArm.RIGHT)
                    ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
            if (active(entity, hand)) {
                BulbHornPose pose = ACTIVE.get(entity);
                float partial = AnimationTickHolder.getPartialTicks();
                up = pose.lift.value(partial);
                Squeeze squeeze = pose.squeeze(hand);
                Matrix4f[] animated = squeeze.animator.pose(squeeze.frame, partial);
                for (int i = 0; i < animated.length; i++) parts[i].set(animated[i]);
            }
        }

        if (context.firstPerson()) {
            int side = right ? 1 : -1;
            ms.translate(-side * 0.09f * up, 0.18f * up, -0.06f * up);
            if (holder instanceof AbstractClientPlayer player && !player.isInvisible()) {
                renderHand(player, right, up, ms, buffer, light);
            }
            ms.mulPose(Axis.YP.rotationDegrees(side * (32 - 8 * up)));
            ms.mulPose(Axis.XP.rotationDegrees(-12 + 17 * up));
        } else {
            // Counter-rotate the wrist so the bell faces forward as the arm rises.
            ms.mulPose(Axis.XP.rotationDegrees(82 - (RAISE_DEGREES + 14) * up));
        }
        // Place the bulb centre (8, 9, 12.5) at the grip instead of the model centre.
        ms.translate(0, -1 / 16f, -4.5f / 16f);
    }

    private static void renderHand(AbstractClientPlayer player, boolean right, float up, PoseStack ms,
                                   MultiBufferSource buffer, int light) {
        if (!(Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(player) instanceof PlayerRenderer renderer)) return;
        int side = right ? 1 : -1;
        // The player model is shoulder-relative. Bring the palm under the rubber, leaving its top visible.
        ms.pushPose();
        ms.translate(side * 0.045f, -0.11f, 0.025f);
        ms.mulPose(Axis.YP.rotationDegrees(side * 22));
        ms.mulPose(Axis.XP.rotationDegrees(-54 + 12 * up));
        ms.mulPose(Axis.YP.rotationDegrees(180));
        ms.translate(side * 6 / 16f, -10 / 16f, 0);
        if (right) renderer.renderRightHand(ms, buffer, light, player);
        else renderer.renderLeftHand(ms, buffer, light, player);
        ms.popPose();
    }
}
