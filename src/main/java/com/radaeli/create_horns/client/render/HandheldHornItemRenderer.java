package com.radaeli.create_horns.client.render;

import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

import com.mojang.blaze3d.vertex.PoseStack;

import net.createmod.catnip.animation.AnimationTickHolder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

import com.simibubi.create.foundation.item.render.CustomRenderedItemModel;
import com.simibubi.create.foundation.item.render.CustomRenderedItemModelRenderer;
import com.simibubi.create.foundation.item.render.PartialItemModelRenderer;

import com.radaeli.create_horns.api.HornClientState;
import com.radaeli.create_horns.api.HornDefinition;
import com.radaeli.create_horns.api.HornSource;
import com.radaeli.create_horns.client.ClientHornManager;
import com.radaeli.create_horns.client.anim.HornAnimationCache;
import com.radaeli.create_horns.content.HornDefinitionHolder;
import com.radaeli.create_horns.registry.HornDefinitions;
import com.radaeli.create_horns.registry.ModBlocks;

/**
 * Item renderer of handheld horns (Create's {@code CustomRenderedItemModel} pattern): draws the static body plus
 * the moving partials. The bulb horn follows the synchronized hand gesture, other horns follow the
 * holder's sound state. GUI, ground and frames show the rest pose.
 */
public class HandheldHornItemRenderer extends CustomRenderedItemModelRenderer {
    private Matrix4f[] model = new Matrix4f[0];

    @Override
    protected void render(ItemStack stack, CustomRenderedItemModel itemModel, PartialItemModelRenderer renderer,
                          ItemDisplayContext context, PoseStack ms, MultiBufferSource buffer, int light, int overlay) {
        HornDefinition def = stack.getItem() instanceof HornDefinitionHolder holder ? holder.hornDefinition() : null;
        var modelId = BuiltInRegistries.ITEM.getKey(stack.getItem());
        HornPartials.Set set = def == null ? null : HornPartials.get(modelId);
        if (set == null || set.body() == null || set.body().get() == null) {
            renderer.render(itemModel.getOriginalModel(), light);
            return;
        }
        if (model.length < set.parts().length) model = HornPartials.matrices(set.parts().length);
        for (Matrix4f m : model) m.identity();

        Entity holder = holder(context);
        boolean heldBulb = def == HornDefinitions.BULB_HORN && (context.firstPerson()
                || context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND || context == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND);
        if (BikeBellPose.isBell(stack) && (context.firstPerson()
                || context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND || context == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND)) {
            BikeBellPose.transform(holder, context, ms, model, buffer, light);
        } else if (heldBulb) {
            BulbHornPose.transform(holder, context, ms, model, buffer, light);
        } else if (holder != null) {
            HornAnimationCache.Entry entry = HornAnimationCache.get(holder, def);
            HornClientState state = ClientHornManager.stateFor(HornSource.entity(holder.getId()));
            if (entry != null) entry.sample(state, HornPartials.gameTime(), AnimationTickHolder.getPartialTicks(), model);
        }

        var grip = ModBlocks.NEW_BULB_HORN.equals(modelId) ? HornPartials.NEW_BULB_GRIP : HornPartials.BULB_GRIP;
        renderer.renderSolid(heldBulb ? grip.get() : set.body().get(), light);
        for (int i = 0; i < set.parts().length; i++) {
            BakedModel part = set.parts()[i].get();
            if (part == null) continue;
            ms.pushPose();
            // PartialItemModelRenderer works around the item centre; the part matrices are in block space
            ms.translate(-0.5f, -0.5f, -0.5f);
            ms.mulPose(model[i]);
            ms.translate(0.5f, 0.5f, 0.5f);
            renderer.renderSolid(part, light);
            ms.popPose();
        }
    }

    private static @Nullable Entity holder(ItemDisplayContext context) {
        if (context.firstPerson()) return Minecraft.getInstance().getCameraEntity();
        if (context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND || context == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND) {
            return HornRenderSetup.renderingEntity();
        }
        return null;
    }
}
