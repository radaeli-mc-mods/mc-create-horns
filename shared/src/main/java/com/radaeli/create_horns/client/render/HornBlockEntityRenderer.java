package com.radaeli.create_horns.client.render;

import org.joml.Matrix4f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import dev.engine_room.flywheel.api.visualization.VisualizationManager;

import com.radaeli.create_horns.api.HornDefinition;
import com.radaeli.create_horns.client.McVersion;
import com.radaeli.create_horns.client.anim.HornAnimationCache;
import com.radaeli.create_horns.content.HornBlockEntity;

/**
 * Fallback renderer for when Flywheel visualization is unavailable (Flywheel off, or a level that does not
 * support it, including a contraption's render world in that case). Same animator math as {@link HornVisual};
 * Flywheel skips this renderer whenever the visual is active.
 */
public class HornBlockEntityRenderer implements BlockEntityRenderer<HornBlockEntity> {
    private final Matrix4f facing = new Matrix4f();
    private Matrix4f[] model = new Matrix4f[0];

    public HornBlockEntityRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(HornBlockEntity be, float partialTick, PoseStack ms, MultiBufferSource buffer, int light, int overlay) {
        if (be.getLevel() == null || VisualizationManager.supportsVisualization(be.getLevel())) return;
        BlockState state = be.getBlockState();
        HornDefinition def = be.definition();
        if (def == null || !HornPartials.drawsParts(state)) return;
        HornPartials.Set set = HornPartials.get(state);
        if (set == null) return;
        if (model.length < set.parts().length) model = HornPartials.matrices(set.parts().length);
        HornAnimationCache.Entry entry = HornAnimationCache.get(be.hornClientState(), def);
        if (entry != null) entry.sample(be.hornClientState(), HornPartials.gameTime(), partialTick, model);
        else for (Matrix4f m : model) m.identity();

        HornPartials.facing(state, facing);
        VertexConsumer vc = buffer.getBuffer(RenderType.solid());
        ModelBlockRenderer renderer = Minecraft.getInstance().getBlockRenderer().getModelRenderer();
        for (int i = 0; i < set.parts().length; i++) {
            BakedModel baked = set.parts()[i].get();
            if (baked == null) continue;
            int partLight = entry != null && entry.isPartEmissive(i) ? LightTexture.FULL_BRIGHT : light;
            ms.pushPose();
            McVersion.mulPose(ms, facing);
            McVersion.mulPose(ms, model[i]);
            renderer.renderModel(ms.last(), vc, state, baked, 1f, 1f, 1f, partLight, overlay);
            ms.popPose();
        }
    }

    /** Asked of the renderer on 1.21 and of the block entity before that, so there is nothing to override in 1.20.1. */
    public AABB getRenderBoundingBox(HornBlockEntity be) {
        return be.getRenderBoundingBox();
    }
}
