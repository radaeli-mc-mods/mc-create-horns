package com.radaeli.create_horns.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

import com.radaeli.create_horns.client.render.BikeBellPose;
import com.radaeli.create_horns.client.render.BulbHornPose;

/** Where the horns that go in a hand sit in first person. */
@Mixin(ItemInHandRenderer.class)
abstract class FirstPersonHandMixin {
    @Shadow
    public abstract void renderItem(LivingEntity entity, ItemStack stack, ItemDisplayContext context, boolean left, PoseStack ms,
                                    MultiBufferSource buffers, int light);

    /** The Bike Bell has a place of its own, and the hand at its lever draws nothing else. */
    @Inject(method = "renderArmWithItem", at = @At("HEAD"), cancellable = true)
    private void createHorns$bell(AbstractClientPlayer player, float partialTick, float pitch, InteractionHand hand, float swing,
                                  ItemStack stack, float equip, PoseStack ms, MultiBufferSource buffers, int light, CallbackInfo ci) {
        if (BikeBellPose.hidesHand(hand)) {
            ci.cancel();
            return;
        }
        if (!BikeBellPose.isBell(stack) || !(player instanceof LocalPlayer local) || player.isScoping()) return;
        HumanoidArm arm = createHorns$arm(player, hand);
        boolean right = arm == HumanoidArm.RIGHT;
        ms.pushPose();
        BikeBellPose.placeHand(ms, local, arm, equip);
        renderItem(player, stack, right ? ItemDisplayContext.FIRST_PERSON_RIGHT_HAND : ItemDisplayContext.FIRST_PERSON_LEFT_HAND,
                !right, ms, buffers, light);
        ms.popPose();
        ci.cancel();
    }

    /** The hand does not dip each time the Bulb Horn is squeezed. */
    @ModifyVariable(method = "renderArmWithItem", at = @At("HEAD"), argsOnly = true, ordinal = 3)
    private float createHorns$bulb(float equip, AbstractClientPlayer player, float partialTick, float pitch, InteractionHand hand,
                                   float swing, ItemStack stack) {
        return player instanceof LocalPlayer local && BulbHornPose.suppressEquip(local, createHorns$arm(player, hand), stack) ? 0 : equip;
    }

    private static HumanoidArm createHorns$arm(AbstractClientPlayer player, InteractionHand hand) {
        return hand == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
    }
}
