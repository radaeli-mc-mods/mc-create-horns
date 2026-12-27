package com.radaeli.create_horns.showcase.clip;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BooleanSupplier;

import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.mojang.blaze3d.platform.NativeImage;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEventListener;

import com.radaeli.create_horns.client.tuning.TuningScreen;

/**
 * Plays showcase commands by itself, keeps a picture of every few ticks and the time of every horn sound, and closes the
 * game. Started with {@code -Dcreate_horns_showcase.rehearse="release 4;release 5"} on a client that opens a world.
 */
public final class ClipRehearsal {
    private static final Logger LOGGER = LoggerFactory.getLogger("create_horns_rehearsal");
    private static final String COMMANDS = System.getProperty("create_horns_showcase.rehearse");
    private static final int EVERY = Integer.getInteger("create_horns_showcase.pictures", 5);
    /** For the world to appear, and for a command to take effect. */
    private static final int SETTLE = 60;

    private static final Deque<String> LEFT = new ArrayDeque<>();
    private static boolean started;
    private static String current = "";
    private static int wait, tick, session;

    private static final Map<File, NativeImage> PICTURES = new LinkedHashMap<>();

    private ClipRehearsal() {}

    /** A proxy, because the listener takes one more argument on 1.21.1 than on 1.20.1. */
    private static void listen(Minecraft mc) {
        InvocationHandler heard = (proxy, method, args) -> {
            if (args != null && args.length > 0 && args[0] instanceof SoundInstance sound
                    && sound.getLocation().getNamespace().equals("create_horns")) {
                LOGGER.info("{} tick {}: {} ({} FPS)", current, tick, sound.getLocation(), mc.getFps());
            }
            return switch (method.getName()) {
                case "equals" -> proxy == args[0];
                case "hashCode" -> System.identityHashCode(proxy);
                case "toString" -> "ClipRehearsal listener";
                default -> null;
            };
        };
        mc.getSoundManager().addListener((SoundEventListener) Proxy.newProxyInstance(
                SoundEventListener.class.getClassLoader(), new Class<?>[] { SoundEventListener.class }, heard));
    }

    /** At the end of every client tick. */
    public static void tick(BooleanSupplier busy) {
        if (COMMANDS == null) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.getOverlay() != null) return;
        if (!started) {
            started = true;
            LEFT.addAll(Arrays.asList(COMMANDS.split(";")));
            listen(mc);
            GLFW.glfwFocusWindow(mc.getWindow().getWindow()); // the cursor of the system only moves over the window in front
            wait = SETTLE;
        }
        if (busy.getAsBoolean()) {
            wait = SETTLE; // for the player to get everything back
            if (EVERY > 0 && tick % EVERY == 0 && !(mc.screen instanceof ClipDirector.Darkness)) picture(mc);
            tick++;
        } else if (wait > 0) {
            write();
            wait--;
        } else if (LEFT.isEmpty()) {
            LOGGER.info("Rehearsal over");
            LOGGER.info("Player after: {}", state(mc));
            mc.stop();
        } else {
            if (session == 0) LOGGER.info("Player before: {}", state(mc));
            current = LEFT.remove();
            session++;
            tick = 0;
            wait = SETTLE;
            mc.player.connection.sendCommand("showcase " + current);
        }
    }

    /** What a clip changes and has to give back. */
    private static String state(Minecraft mc) {
        var inventory = mc.player.getInventory();
        return mc.player.position() + ", slot " + inventory.selected + ", " + inventory.items.subList(0, 9) + ", flying "
                + mc.player.getAbilities().flying + ", FOV " + mc.options.fov().get() + ", GUI " + mc.options.guiScale().get()
                + ", bobbing " + mc.options.bobView().get() + ", hidden " + mc.options.hideGui + ", " + mc.options.getCameraType();
    }

    private static void picture(Minecraft mc) {
        if (mc.screen instanceof TuningScreen) {
            LOGGER.info("{} tick {}: mouse at {}, {}, window {}", current, tick, (int) mc.mouseHandler.xpos(),
                    (int) mc.mouseHandler.ypos(), ClipDirector.focused(mc.getWindow()) ? "in front" : "behind another, which keeps the cursor of the system still");
        }
        File file = new File(mc.gameDirectory, String.format("rehearsal/%02d-%s-%04d.png", session, current.replace(' ', '_'), tick));
        file.getParentFile().mkdirs();
        PICTURES.put(file, Screenshot.takeScreenshot(mc.getMainRenderTarget()));
    }

    /** After the clip, because writing one takes longer than a tick and would hold the clip back. */
    private static void write() {
        PICTURES.forEach((file, picture) -> {
            try (NativeImage image = picture) {
                image.writeToFile(file);
            } catch (IOException e) {
                LOGGER.error("No picture", e);
            }
        });
        PICTURES.clear();
    }
}
