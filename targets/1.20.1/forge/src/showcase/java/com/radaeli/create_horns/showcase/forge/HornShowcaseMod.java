package com.radaeli.create_horns.showcase.forge;

import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;

import com.radaeli.create_horns.showcase.clip.ClipCommand;
import com.radaeli.create_horns.showcase.clip.ClipDirector;
import com.radaeli.create_horns.showcase.clip.ClipRehearsal;
import com.radaeli.create_horns.showcase.clip.Clips;
import com.radaeli.create_horns.showcase.clip.Take;

@Mod("create_horns_showcase")
public final class HornShowcaseMod {
    public HornShowcaseMod() {
        if (FMLEnvironment.dist != Dist.CLIENT) return;
        IEventBus bus = MinecraftForge.EVENT_BUS;
        bus.addListener((RegisterCommandsEvent event) -> ClipCommand.register(event.getDispatcher(), List.of(Clips.PORT_FORGE)));
        bus.addListener((TickEvent.ClientTickEvent event) -> {
            if (event.phase != TickEvent.Phase.END) return;
            ClipDirector.tick(pos -> Minecraft.getInstance().levelRenderer.isChunkCompiled(pos));
            ClipRehearsal.tick(ClipDirector::playing);
        });
        bus.addListener((ScreenEvent.Render.Pre event) -> ClipDirector.moveMouse(event.getPartialTick()));
        // before the camera shake of the horns, which adds to it
        bus.addListener(EventPriority.HIGH, (ViewportEvent.ComputeCameraAngles event) -> {
            Take.Pose view = ClipDirector.view((float) event.getPartialTick());
            if (view == null) return;
            event.setYaw(view.yaw());
            event.setPitch(view.pitch());
        });
    }
}
