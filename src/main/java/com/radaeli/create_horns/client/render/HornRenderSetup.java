package com.radaeli.create_horns.client.render;

import java.util.Map;

import org.jetbrains.annotations.Nullable;

import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.common.NeoForge;

import dev.engine_room.flywheel.lib.visualization.SimpleBlockEntityVisualizer;

import com.simibubi.create.foundation.item.render.CustomRenderedItemModel;

import com.radaeli.create_horns.CreateHorns;
import com.radaeli.create_horns.api.HornDefinition;
import com.radaeli.create_horns.api.HornRegistry;
import com.radaeli.create_horns.client.anim.HornAnimationCache;
import com.radaeli.create_horns.registry.ModBlockEntities;

/**
 * Client-only entry point of the render module: partial models, the Flywheel visualizer (+ renderer fallback)
 * for the horn block entity, and the handheld item renderer.
 */
@Mod(value = CreateHorns.MOD_ID, dist = Dist.CLIENT)
public final class HornRenderSetup {
    /** Entity whose model is being rendered, so third-person held items know who holds them. */
    private static final ThreadLocal<Entity> RENDERING_ENTITY = new ThreadLocal<>();

    public HornRenderSetup(IEventBus modBus) {
        HornPartials.init(); // before model loading, so Flywheel registers the partials
        modBus.addListener(HornRenderSetup::clientSetup);
        modBus.addListener(HornRenderSetup::registerRenderers);
        modBus.addListener(HornRenderSetup::registerItemExtensions);
        modBus.addListener(HornRenderSetup::wrapItemModels);
        NeoForge.EVENT_BUS.addListener(RenderLivingEvent.Pre.class, e -> RENDERING_ENTITY.set(e.getEntity()));
        NeoForge.EVENT_BUS.addListener(RenderLivingEvent.Post.class, e -> RENDERING_ENTITY.remove());
        NeoForge.EVENT_BUS.addListener(net.neoforged.neoforge.event.level.LevelEvent.Unload.class, e -> {
            if (e.getLevel().isClientSide()) HornAnimationCache.clear();
        });
    }

    static @Nullable Entity renderingEntity() {
        return RENDERING_ENTITY.get();
    }

    private static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> SimpleBlockEntityVisualizer.builder(ModBlockEntities.HORN.get())
                .factory(HornVisual::new)
                .skipVanillaRender(be -> true)
                .apply());
    }

    private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlockEntities.HORN.get(), HornBlockEntityRenderer::new);
    }

    private static void registerItemExtensions(RegisterClientExtensionsEvent event) {
        HandheldHornItemRenderer renderer = new HandheldHornItemRenderer();
        IClientItemExtensions extensions = new IClientItemExtensions() {
            @Override
            public HandheldHornItemRenderer getCustomRenderer() {
                return renderer;
            }
        };
        for (HornDefinition def : HornRegistry.all()) {
            Item item = handheldItem(def);
            if (item != null) event.registerItem(extensions, item);
        }
    }

    /** Marks handheld horn item models as custom-rendered (the wrapper keeps the item.json display transforms). */
    private static void wrapItemModels(ModelEvent.ModifyBakingResult event) {
        Map<ModelResourceLocation, BakedModel> models = event.getModels();
        for (HornDefinition def : HornRegistry.all()) {
            if (handheldItem(def) == null) continue;
            ModelResourceLocation key = ModelResourceLocation.inventory(def.id());
            BakedModel original = models.get(key);
            if (original != null && !(original instanceof CustomRenderedItemModel)) {
                models.put(key, new CustomRenderedItemModel(original));
            }
        }
    }

    private static @Nullable Item handheldItem(HornDefinition def) {
        if (!def.handheld() || HornPartials.get(def) == null) return null;
        Item item = BuiltInRegistries.ITEM.get(def.id());
        return item == Items.AIR ? null : item;
    }
}
