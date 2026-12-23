package com.radaeli.create_horns.client.tuning;

import org.lwjgl.glfw.GLFW;

import com.simibubi.create.AllSoundEvents;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueBoxTransform;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueSettingsBehaviour.ValueSettings;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueSettingsScreen;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec2;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;

import com.radaeli.create_horns.CreateHorns;
import com.radaeli.create_horns.tuning.HornTuning;
import com.radaeli.create_horns.tuning.TuningPanel;

/** Adapts Create's settings screen to the wide tuning track, where one note spans several values. */
@EventBusSubscriber(modid = CreateHorns.MOD_ID, value = Dist.CLIENT)
final class TuningPanelInput {
    private TuningPanelInput() {}

    private static boolean isTuning(Screen screen) {
        Minecraft mc = Minecraft.getInstance();
        if (!(screen instanceof ValueSettingsScreen) || mc.level == null || !(mc.hitResult instanceof BlockHitResult hit)) return false;
        TuningPanel panel = BlockEntityBehaviour.get(mc.level, hit.getBlockPos(), TuningPanel.TYPE);
        if (panel == null) return false;
        if (panel.getSlotPositioning() instanceof ValueBoxTransform.Sided slot) slot.fromSide(hit.getDirection());
        return panel.testHit(hit.getLocation());
    }

    /** One wheel notch moves a whole note (an octave with Shift), not one of the values inside it. */
    @SubscribeEvent
    public static void onScroll(ScreenEvent.MouseScrolled.Pre event) {
        if (!isTuning(event.getScreen())) return;
        event.setCanceled(true);
        ValueSettingsScreen screen = (ValueSettingsScreen) event.getScreen();
        ValueSettings from = screen.getClosestCoordinate((int) event.getMouseX(), (int) event.getMouseY());
        int step = (int) Math.signum(event.getScrollDeltaY()) * (Screen.hasShiftDown() ? HornTuning.OCTAVE : 1);
        Vec2 to = screen.getCoordinateOfValue(from.row(), TuningPanel.scroll(from.value(), step));
        var window = Minecraft.getInstance().getWindow();
        GLFW.glfwSetCursorPos(window.getWindow(), to.x * window.getGuiScale(), to.y * window.getGuiScale());
    }

    /** Create's rising tick would play over the notes being compared, several times per note. */
    @SubscribeEvent
    public static void onSound(PlaySoundEvent event) {
        if (event.getSound() != null && event.getSound().getLocation().equals(AllSoundEvents.SCROLL_VALUE.getMainEvent().getLocation())
                && isTuning(Minecraft.getInstance().screen)) event.setSound(null);
    }
}
