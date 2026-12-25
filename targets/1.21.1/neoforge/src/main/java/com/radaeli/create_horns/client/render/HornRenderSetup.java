package com.radaeli.create_horns.client.render;

import java.util.Map;

import org.jetbrains.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueSettingsPacket;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.event.sound.PlaySoundSourceEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import dev.engine_room.flywheel.lib.visualization.SimpleBlockEntityVisualizer;

import com.simibubi.create.foundation.item.render.CustomRenderedItemModel;

import com.radaeli.create_horns.CreateHorns;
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
 * Client entry point: events, partial models, the Flywheel visualizer (+ renderer fallback) for the horn block entity,
 * and the handheld item renderer.
 */
@Mod(value = CreateHorns.MOD_ID, dist = Dist.CLIENT)
public final class HornRenderSetup {
    private static final class ClientPlatform implements HornClientPlatform {
        @Override
        public void sendToServer(HornPacket packet) {
            PacketDistributor.sendToServer(HornNetwork.payload(packet));
        }

        @Override
        public void sendValueSettings(ValueSettingsPacket packet) {
            PacketDistributor.sendToServer(packet);
        }
    }

    public HornRenderSetup(IEventBus modBus) {
        HornClientPlatform.install(new ClientPlatform());
        HornBlockEntity.setTuningScreen(TuningScreen::open);
        HornPartials.init(); // before model loading, so Flywheel registers the partials
        modBus.addListener(HornRenderSetup::clientSetup);
        modBus.addListener(HornRenderSetup::registerRenderers);
        modBus.addListener(HornRenderSetup::registerItemExtensions);
        modBus.addListener(HornRenderSetup::wrapItemModels);
        modBus.addListener(HornRenderSetup::registerKeys);

        IEventBus bus = NeoForge.EVENT_BUS;
        bus.addListener(ClientTickEvent.Post.class, e -> HornClientHooks.tick());
        bus.addListener(ClientPlayerNetworkEvent.LoggingOut.class, e -> HornClientHooks.disconnect());
        bus.addListener(LevelEvent.Unload.class, e -> {
            if (e.getLevel().isClientSide()) HornClientHooks.levelUnloaded();
        });
        bus.addListener(ViewportEvent.ComputeCameraAngles.class, HornRenderSetup::shakeCamera);
        bus.addListener(PlaySoundSourceEvent.class, e -> PulseLock.onPlay(e.getSound(), e.getChannel())); // on the sound thread
        bus.addListener(RenderHandEvent.class, e -> {
            if (BikeBellPose.hidesHand(e.getHand())) e.setCanceled(true);
        });
        bus.addListener(PlayerInteractEvent.RightClickItem.class, e -> BulbHornPose.onUse(e.getEntity(), e.getHand()));
        bus.addListener(RenderLivingEvent.Pre.class, e -> RenderedEntity.begin(e.getEntity()));
        bus.addListener(RenderLivingEvent.Post.class, e -> RenderedEntity.end());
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

    private static void registerItemExtensions(RegisterClientExtensionsEvent event) {
        HandheldHornItemRenderer renderer = new HandheldHornItemRenderer();
        IClientItemExtensions extensions = new IClientItemExtensions() {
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
                HornArmPoses.Pose pose = HornArmPoses.of(entity, hand, stack);
                return pose == null ? null : HornArmPoseParams.get(pose);
            }

            @Override
            public HandheldHornItemRenderer getCustomRenderer() {
                return renderer;
            }
        };
        HornPartials.handheldModels().map(BuiltInRegistries.ITEM::get)
                .filter(item -> item != Items.AIR).forEach(item -> event.registerItem(extensions, item));
    }

    /** Marks handheld horn item models as custom-rendered (the wrapper keeps the item.json display transforms). */
    private static void wrapItemModels(ModelEvent.ModifyBakingResult event) {
        Map<ModelResourceLocation, BakedModel> models = event.getModels();
        HornPartials.handheldModels().forEach(id -> {
            ModelResourceLocation key = ModelResourceLocation.inventory(id);
            BakedModel original = models.get(key);
            if (original != null && !(original instanceof CustomRenderedItemModel)) {
                models.put(key, new CustomRenderedItemModel(original));
            }
        });
    }
}
