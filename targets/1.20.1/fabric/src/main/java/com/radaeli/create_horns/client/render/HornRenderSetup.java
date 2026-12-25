package com.radaeli.create_horns.client.render;

import java.util.Set;
import java.util.stream.Collectors;

import com.simibubi.create.AllPackets;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueSettingsPacket;
import com.simibubi.create.foundation.item.render.CustomRenderedItemModel;

import dev.engine_room.flywheel.lib.visualization.SimpleBlockEntityVisualizer;

import fuzs.forgeconfigapiport.api.config.v2.ForgeConfigRegistry;

import io.github.fabricators_of_create.porting_lib.event.client.CameraSetupCallback;
import io.github.fabricators_of_create.porting_lib.event.client.ClientWorldEvents;
import io.github.fabricators_of_create.porting_lib.event.client.LivingEntityRenderEvents;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.BuiltinItemRendererRegistry;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionResultHolder;
import net.minecraftforge.fml.config.ModConfig;

import com.radaeli.create_horns.CreateHorns;
import com.radaeli.create_horns.client.CameraShake;
import com.radaeli.create_horns.client.HornClientHooks;
import com.radaeli.create_horns.client.HornClientPackets;
import com.radaeli.create_horns.client.VehicleHornKeys;
import com.radaeli.create_horns.client.platform.HornClientPlatform;
import com.radaeli.create_horns.client.tuning.TuningScreen;
import com.radaeli.create_horns.config.HornsClientConfig;
import com.radaeli.create_horns.content.HornBlockEntity;
import com.radaeli.create_horns.network.HornNetwork;
import com.radaeli.create_horns.network.HornPacket;
import com.radaeli.create_horns.network.HornPackets;
import com.radaeli.create_horns.registry.ModBlockEntities;

/**
 * Client entry point: events, partial models, the Flywheel visualizer (+ renderer fallback) of the horn block entity,
 * and the items. The sound engine and the arms have no events and go through {@code client.mixin}.
 */
public final class HornRenderSetup implements ClientModInitializer {
    private static final class ClientPlatform implements HornClientPlatform {
        /** Fabric does not turn away a server that has not got the packet, so it is not sent there. */
        @Override
        public void sendToServer(HornPacket packet) {
            if (ClientPlayNetworking.canSend(packet.id())) ClientPlayNetworking.send(packet.id(), HornNetwork.buffer(packet));
        }

        @Override
        public void sendValueSettings(ValueSettingsPacket packet) {
            AllPackets.getChannel().sendToServer(packet);
        }
    }

    @Override
    public void onInitializeClient() {
        ForgeConfigRegistry.INSTANCE.register(CreateHorns.MOD_ID, ModConfig.Type.CLIENT, HornsClientConfig.SPEC.spec());
        HornClientPlatform.install(new ClientPlatform());
        HornBlockEntity.setTuningScreen(TuningScreen::open);
        HornPartials.init(); // before model loading, so Flywheel registers the partials
        HornPackets.CLIENTBOUND.forEach(HornRenderSetup::receive);
        KeyBindingHelper.registerKeyBinding(VehicleHornKeys.VEHICLE_HORN);
        registerRenderers();
        registerItems();

        ClientTickEvents.END_CLIENT_TICK.register(mc -> HornClientHooks.tick());
        ClientPlayConnectionEvents.DISCONNECT.register((connection, mc) -> mc.execute(HornClientHooks::disconnect));
        ClientWorldEvents.UNLOAD.register((mc, level) -> HornClientHooks.levelUnloaded());
        CameraSetupCallback.EVENT.register(HornRenderSetup::shakeCamera);
        UseItemCallback.EVENT.register((player, level, hand) -> {
            BulbHornPose.onUse(player, hand);
            return InteractionResultHolder.pass(player.getItemInHand(hand));
        });
        LivingEntityRenderEvents.PRE.register((entity, renderer, partialTick, ms, buffers, light) -> {
            RenderedEntity.begin(entity);
            return false;
        });
        LivingEntityRenderEvents.POST.register((entity, renderer, partialTick, ms, buffers, light) -> RenderedEntity.end());
    }

    private static <P extends HornPacket> void receive(HornPackets.Clientbound<P> packet) {
        ClientPlayNetworking.registerGlobalReceiver(packet.id(), (mc, connection, buf, responses) -> {
            P message = packet.reader().apply(buf);
            mc.execute(() -> HornClientPackets.handle(message));
        });
    }

    private static boolean shakeCamera(CameraSetupCallback.CameraInfo info) {
        CameraShake.Angles shake = CameraShake.angles(info.partialTicks);
        info.yaw += shake.yaw();
        info.pitch += shake.pitch();
        info.roll += shake.roll();
        return false;
    }

    private static void registerRenderers() {
        BlockEntityRenderers.register(ModBlockEntities.HORN.get(), HornBlockEntityRenderer::new);
        SimpleBlockEntityVisualizer.builder(ModBlockEntities.HORN.get())
                .factory(HornVisual::new)
                .skipVanillaRender(be -> true)
                .apply();
    }

    /** Marks handheld horn item models as custom-rendered (the wrapper keeps the item.json display transforms). */
    private static void registerItems() {
        HandheldHornItemRenderer renderer = new HandheldHornItemRenderer();
        HornPartials.handheldModels().forEach(id -> BuiltinItemRendererRegistry.INSTANCE.register(BuiltInRegistries.ITEM.get(id), renderer));
        Set<ResourceLocation> models = HornPartials.handheldModels().map(id -> new ModelResourceLocation(id, "inventory"))
                .collect(Collectors.toUnmodifiableSet());
        ModelLoadingPlugin.register(plugin -> plugin.modifyModelAfterBake().register((model, context) ->
                model != null && models.contains(context.id()) ? new CustomRenderedItemModel(model) : model));
    }
}
