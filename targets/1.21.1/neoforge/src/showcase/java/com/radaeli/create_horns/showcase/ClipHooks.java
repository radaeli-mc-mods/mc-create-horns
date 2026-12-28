package com.radaeli.create_horns.showcase;

import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvents;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

import com.radaeli.create_horns.showcase.clip.ClipDirector;
import com.radaeli.create_horns.showcase.clip.ClipRehearsal;
import com.radaeli.create_horns.showcase.clip.Take;
import com.radaeli.create_horns.showcase.symphony.FlatSound;

/** Takes the events of NeoForge to the clips. */
@EventBusSubscriber(modid = CreateHornsShowcaseMod.MOD_ID, value = Dist.CLIENT)
public final class ClipHooks {
    private ClipHooks() {}

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        ClipDirector.tick(pos -> Minecraft.getInstance().levelRenderer.isSectionCompiled(pos));
        ClipRehearsal.tick(() -> ClipDirector.playing() || ShowcaseServerController.running());
    }

    @SubscribeEvent
    public static void onScreenRender(ScreenEvent.Render.Pre event) {
        ClipDirector.moveMouse(event.getPartialTick());
    }

    /** Before the camera shake of the horns, which adds to it. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        Take.Pose view = ClipDirector.view((float) event.getPartialTick());
        if (view == null) return;
        event.setYaw(view.yaw());
        event.setPitch(view.pitch());
    }

    /** Leaves Create's hints and the line where the Clipboard tells what it did. */
    @SubscribeEvent
    public static void onGuiLayer(RenderGuiLayerEvent.Pre event) {
        if (ClipDirector.hud() == null) return;
        boolean kept = event.getName().getNamespace().equals("create") || event.getName().equals(VanillaGuiLayers.OVERLAY_MESSAGE);
        if (!kept) event.setCanceled(true);
    }

    /** In a concert no sound fades with the distance, and dozens of candles would crackle right at the ear. */
    @SubscribeEvent
    public static void onSound(PlaySoundEvent event) {
        if (FlatSound.on() && event.getOriginalSound().getLocation().equals(SoundEvents.CANDLE_AMBIENT.getLocation())) event.setSound(null);
    }
}
