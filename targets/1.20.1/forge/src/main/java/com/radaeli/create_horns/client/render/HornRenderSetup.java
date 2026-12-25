package com.radaeli.create_horns.client.render;

import java.util.Map;

import com.simibubi.create.AllPackets;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueSettingsPacket;
import com.simibubi.create.foundation.item.render.CustomRenderedItemModel;

import dev.engine_room.flywheel.lib.visualization.SimpleBlockEntityVisualizer;

import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.client.event.sound.PlaySoundSourceEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

import com.radaeli.create_horns.client.CameraShake;
import com.radaeli.create_horns.client.HornClientHooks;
import com.radaeli.create_horns.client.VehicleHornKeys;
import com.radaeli.create_horns.client.platform.HornClientPlatform;
import com.radaeli.create_horns.client.sound.PulseLock;
import com.radaeli.create_horns.client.tuning.TuningScreen;
import com.radaeli.create_horns.content.HornBlockEntity;
import com.radaeli.create_horns.network.HornNetwork;
import com.radaeli.create_horns.network.HornPacket;
import com.radaeli.create_horns.registry.ModBlockEntities;

/**
 * What the mod does on the client: events, partial models, and the Flywheel visualizer (+ renderer fallback) of the
 * horn block entity. {@link HornItemExtensions} has the items.
 */
public final class HornRenderSetup {
    private static final class ClientPlatform implements HornClientPlatform {
        @Override
        public void sendToServer(HornPacket packet) {
            HornNetwork.CHANNEL.sendToServer(packet);
        }

        @Override
        public void sendValueSettings(ValueSettingsPacket packet) {
            AllPackets.getChannel().sendToServer(packet);
        }
    }

    private HornRenderSetup() {}

    public static void init(IEventBus modBus) {
        HornClientPlatform.install(new ClientPlatform());
        HornBlockEntity.setTuningScreen(TuningScreen::open);
        HornPartials.init(); // before model loading, so Flywheel registers the partials
        modBus.addListener(HornRenderSetup::clientSetup);
        modBus.addListener(HornRenderSetup::registerRenderers);
        modBus.addListener(HornRenderSetup::wrapItemModels);
        modBus.addListener(HornRenderSetup::registerKeys);

        IEventBus bus = MinecraftForge.EVENT_BUS;
        bus.addListener((TickEvent.ClientTickEvent e) -> {
            if (e.phase == TickEvent.Phase.END) HornClientHooks.tick();
        });
        bus.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> HornClientHooks.disconnect());
        bus.addListener((LevelEvent.Unload e) -> {
            if (e.getLevel().isClientSide()) HornClientHooks.levelUnloaded();
        });
        bus.addListener(HornRenderSetup::shakeCamera);
        bus.addListener((PlaySoundSourceEvent e) -> PulseLock.onPlay(e.getSound(), e.getChannel())); // on the sound thread
        bus.addListener((RenderHandEvent e) -> {
            if (BikeBellPose.hidesHand(e.getHand())) e.setCanceled(true);
        });
        bus.addListener((PlayerInteractEvent.RightClickItem e) -> BulbHornPose.onUse(e.getEntity(), e.getHand()));
        bus.addListener((RenderLivingEvent.Pre<?, ?> e) -> RenderedEntity.begin(e.getEntity()));
        bus.addListener((RenderLivingEvent.Post<?, ?> e) -> RenderedEntity.end());
    }

    private static void shakeCamera(ViewportEvent.ComputeCameraAngles event) {
        CameraShake.Angles shake = CameraShake.angles(event.getPartialTick());
        event.setYaw(event.getYaw() + shake.yaw());
        event.setPitch(event.getPitch() + shake.pitch());
        event.setRoll(event.getRoll() + shake.roll());
    }

    private static void registerKeys(RegisterKeyMappingsEvent event) {
        VehicleHornKeys.VEHICLE_HORN.setKeyConflictContext(KeyConflictContext.IN_GAME);
        event.register(VehicleHornKeys.VEHICLE_HORN);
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

    /** Marks handheld horn item models as custom-rendered (the wrapper keeps the item.json display transforms). */
    private static void wrapItemModels(ModelEvent.ModifyBakingResult event) {
        Map<ResourceLocation, BakedModel> models = event.getModels();
        HornPartials.handheldModels().forEach(id -> {
            ModelResourceLocation key = new ModelResourceLocation(id, "inventory");
            BakedModel original = models.get(key);
            if (original != null && !(original instanceof CustomRenderedItemModel)) {
                models.put(key, new CustomRenderedItemModel(original));
            }
        });
    }
}
