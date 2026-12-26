package com.radaeli.create_horns.client.render;

import java.util.function.Consumer;

import org.jetbrains.annotations.Nullable;
import org.joml.FrustumIntersection;
import org.joml.Matrix4f;

import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

import dev.engine_room.flywheel.api.instance.Instance;
import dev.engine_room.flywheel.api.visual.DynamicVisual;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.lib.instance.InstanceTypes;
import dev.engine_room.flywheel.lib.instance.TransformedInstance;
import dev.engine_room.flywheel.lib.model.Models;
import dev.engine_room.flywheel.lib.visual.AbstractBlockEntityVisual;
import dev.engine_room.flywheel.lib.visual.SimpleDynamicVisual;

import com.radaeli.create_horns.api.HornDefinition;
import com.radaeli.create_horns.api.HornMultiblock;
import com.radaeli.create_horns.client.anim.HornAnimationCache;
import com.radaeli.create_horns.content.HornBlockEntity;
import com.radaeli.create_horns.content.LargeHornBlock;

/**
 * Flywheel visual of a horn (Create 6 pattern): one {@link TransformedInstance} per moving partial, always
 * present (the baked block model holds only the static parts), posed every frame from the horn's
 * {@link com.radaeli.create_horns.client.anim.HornAnimator}. Also created by Create for horns inside
 * contraptions (in the contraption's visual embedding), which read the state of the contraption's copy of the BE.
 * Pose updates are skipped while the horn rests.
 */
public class HornVisual extends AbstractBlockEntityVisual<HornBlockEntity> implements SimpleDynamicVisual {
    private final TransformedInstance[] instances;
    private final Matrix4f[] model;
    private final boolean[] emissive;
    private final @Nullable HornAnimationCache.Entry entry;
    private final boolean twoBlock;
    private final float reach;
    private final Matrix4f facing = new Matrix4f();
    private final Matrix4f scratch = new Matrix4f();
    private boolean drawnAtRest;

    public HornVisual(VisualizationContext ctx, HornBlockEntity blockEntity, float partialTick) {
        super(ctx, blockEntity, partialTick);
        HornDefinition def = blockEntity.definition();
        HornPartials.Set set = def == null || !HornPartials.drawsParts(blockState) ? null : HornPartials.get(blockState);
        twoBlock = def != null && def.multiblock() == HornMultiblock.TWO_BLOCK;
        reach = def == null ? 0 : (float) def.reach();
        if (set == null) {
            instances = new TransformedInstance[0];
            model = new Matrix4f[0];
            emissive = new boolean[0];
            entry = null;
            return;
        }
        instances = new TransformedInstance[set.parts().length];
        for (int i = 0; i < instances.length; i++) {
            instances[i] = instancerProvider().instancer(InstanceTypes.TRANSFORMED, Models.partial(set.parts()[i])).createInstance();
        }
        model = HornPartials.matrices(instances.length);
        emissive = new boolean[instances.length];
        entry = HornAnimationCache.get(blockEntity.hornClientState(), def);
        animate(partialTick, true);
    }

    @Override
    public void beginFrame(DynamicVisual.Context ctx) {
        animate(ctx.partialTick(), false);
    }

    private void animate(float partialTick, boolean force) {
        if (instances.length == 0) return;
        boolean rest;
        if (entry != null) {
            rest = entry.sample(blockEntity.hornClientState(), HornPartials.gameTime(), partialTick, model);
        } else {
            for (Matrix4f m : model) m.identity();
            rest = true;
        }
        if (rest && drawnAtRest && !force) return;
        drawnAtRest = rest;
        BlockState state = blockEntity.getBlockState();
        HornPartials.facing(state, facing);
        boolean hasEmissive = entry != null && entry.hasEmissiveParts();
        for (int i = 0; i < instances.length; i++) {
            scratch.translation(visualPos.getX(), visualPos.getY(), visualPos.getZ()).mul(facing).mul(model[i]);
            instances[i].setTransform(scratch);
            if (hasEmissive) {
                boolean nowEmissive = entry.isPartEmissive(i);
                if (nowEmissive != emissive[i]) {
                    emissive[i] = nowEmissive;
                    if (nowEmissive) instances[i].light(LightTexture.FULL_BRIGHT);
                    else relight(instances[i]);
                }
            }
            instances[i].setChanged();
        }
    }

    @Override
    public void update(float partialTick) {
        animate(partialTick, true);
    }

    @Override
    public boolean isVisible(FrustumIntersection frustum) {
        if (reach > 0) return frustum.testSphere(visualPos.getX() + 0.5f, visualPos.getY() + 0.5f, visualPos.getZ() + 0.5f, 0.87f + reach);
        if (!twoBlock || !blockState.hasProperty(LargeHornBlock.FACING)) return super.isVisible(frustum);
        // the bell reaches into the front block: test a sphere around both blocks
        Direction dir = blockState.getValue(LargeHornBlock.FACING);
        float x = visualPos.getX() + 0.5f + dir.getStepX() * 0.5f;
        float y = visualPos.getY() + 0.5f;
        float z = visualPos.getZ() + 0.5f + dir.getStepZ() * 0.5f;
        return frustum.testSphere(x, y, z, 1.25f);
    }

    @Override
    public void updateLight(float partialTick) {
        relight(instances);
        for (int i = 0; i < instances.length; i++) {
            if (emissive[i]) instances[i].light(LightTexture.FULL_BRIGHT).setChanged();
        }
    }

    @Override
    public void collectCrumblingInstances(Consumer<@Nullable Instance> consumer) {
        for (TransformedInstance instance : instances) consumer.accept(instance);
    }

    @Override
    protected void _delete() {
        for (TransformedInstance instance : instances) instance.delete();
    }
}
