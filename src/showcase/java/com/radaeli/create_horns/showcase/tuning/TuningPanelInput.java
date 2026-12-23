package com.radaeli.create_horns.showcase.tuning;

import com.simibubi.create.AllSoundEvents;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueSettingsBehaviour.ValueSettings;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueSettingsScreen;

import org.lwjgl.glfw.GLFW;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec2;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;

import com.radaeli.create_horns.showcase.CreateHornsShowcaseMod;

/** Adapts Create's settings screen to the wide tuning track, where one note spans several values. */
@EventBusSubscriber(modid = CreateHornsShowcaseMod.MOD_ID, value = Dist.CLIENT)
final class TuningPanelInput {
    private TuningPanelInput() {}

    private static boolean isTuning(Screen screen) {
        Minecraft mc = Minecraft.getInstance();
        return screen instanceof ValueSettingsScreen && mc.level != null && mc.hitResult instanceof BlockHitResult hit
                && hit.getDirection().getAxis().isHorizontal()
                && mc.level.getBlockEntity(hit.getBlockPos()) instanceof TuningBellBlockEntity;
    }

    /** One wheel notch moves a whole note (an octave with Shift), not one of the values inside it. */
    @SubscribeEvent
    public static void onScroll(ScreenEvent.MouseScrolled.Pre event) {
        if (!isTuning(event.getScreen())) return;
        event.setCanceled(true);
        ValueSettingsScreen screen = (ValueSettingsScreen) event.getScreen();
        ValueSettings from = screen.getClosestCoordinate((int) event.getMouseX(), (int) event.getMouseY());
        int step = (int) Math.signum(event.getScrollDeltaY()) * (Screen.hasShiftDown() ? BellTuning.OCTAVE : 1);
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
