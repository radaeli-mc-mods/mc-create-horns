package com.radaeli.create_horns.showcase.clip;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;

import javax.imageio.ImageIO;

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
    /** Stops each command after its picture was open for this many ticks, to look at the start of a long clip. */
    private static final int UNTIL = Integer.getInteger("create_horns_showcase.until", Integer.MAX_VALUE);
    /** Like 3840x2160: what the game draws, whatever the window is. Windows keeps a window as small as the screen. */
    private static final String SIZE = System.getProperty("create_horns_showcase.size");
    /** For the world to appear, and for a command to take effect. */
    private static final int SETTLE = 60;

    private static final Deque<String> LEFT = new ArrayDeque<>();
    private static boolean started;
    private static String current = "";
    private static int wait, tick, shown, session;
    private static long opened;

    /** Each takes some 8 MB. */
    private static final int MOST_PICTURES = 250;
    private static final Map<File, NativeImage> PICTURES = new LinkedHashMap<>();
    /** One picture on every tick is a video: too much to keep, so smaller ones go to the disk while the clip plays. */
    private static final boolean VIDEO = EVERY == 1;
    private static final ExecutorService FRAMES = Executors.newFixedThreadPool(2, task -> {
        Thread thread = new Thread(task, "Rehearsal frames");
        thread.setDaemon(true);
        thread.setPriority(Thread.MIN_PRIORITY);
        return thread;
    });

    private ClipRehearsal() {}

    /** A proxy, because the listener takes one more argument on 1.21.1 than on 1.20.1. */
    private static void listen(Minecraft mc) {
        InvocationHandler heard = (proxy, method, args) -> {
            if (args != null && args.length > 0 && args[0] instanceof SoundInstance sound
                    && sound.getLocation().getNamespace().equals("create_horns")) {
                LOGGER.info("{} tick {}, {} ms after the picture opened: {} ({} FPS)", current, tick, (System.nanoTime() - opened) / 1_000_000,
                        sound.getLocation(), mc.getFps());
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
            if (SIZE != null) resize(mc);
            GLFW.glfwFocusWindow(mc.getWindow().getWindow()); // the cursor of the system only moves over the window in front
            wait = SETTLE;
        }
        if (busy.getAsBoolean()) {
            wait = SETTLE; // for the player to get everything back
            if (EVERY > 0 && tick % EVERY == 0 && !(mc.screen instanceof ClipDirector.Darkness)) picture(mc);
            tick++;
            if (ClipDirector.rolling() && shown == 0) opened = System.nanoTime();
            if (ClipDirector.rolling() && ++shown == UNTIL) mc.player.connection.sendCommand("showcase stop");
        } else if (wait > 0) {
            write();
            wait--;
        } else if (LEFT.isEmpty()) {
            LOGGER.info("Rehearsal over");
            report(mc);
            FRAMES.shutdown();
            try {
                if (!FRAMES.awaitTermination(2, TimeUnit.MINUTES)) LOGGER.error("Some frames are missing");
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            LOGGER.info("Player after: {}", state(mc));
            mc.stop();
        } else {
            if (session == 0) LOGGER.info("Player before: {}", state(mc));
            current = LEFT.remove();
            session++;
            tick = shown = 0;
            wait = SETTLE;
            mc.player.connection.sendCommand("showcase " + current);
        }
    }

    private static void resize(Minecraft mc) {
        String[] size = SIZE.split("x");
        mc.getWindow().setWidth(Integer.parseInt(size[0]));
        mc.getWindow().setHeight(Integer.parseInt(size[1]));
        mc.resizeDisplay();
        LOGGER.info("Draws {} x {}", mc.getMainRenderTarget().width, mc.getMainRenderTarget().height);
    }

    /** A file that makes the Gradle task fail. */
    private static void report(Minecraft mc) {
        File file = new File(mc.gameDirectory, "rehearsal/failed.txt");
        try {
            Files.deleteIfExists(file.toPath());
            if (ClipDirector.strays() == 0) return;
            file.getParentFile().mkdirs();
            Files.writeString(file.toPath(), "The camera left the script on " + ClipDirector.strays() + " ticks. The log tells which.");
        } catch (IOException e) {
            LOGGER.error("No report", e);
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
        File file = new File(mc.gameDirectory, String.format("rehearsal/%02d-%s-%04d.%s", session, current.replace(' ', '_'), tick,
                VIDEO ? "jpg" : "png"));
        file.getParentFile().mkdirs();
        NativeImage picture = Screenshot.takeScreenshot(mc.getMainRenderTarget());
        if (VIDEO) {
            FRAMES.execute(() -> frame(picture, file));
            return;
        }
        PICTURES.put(file, picture);
        if (PICTURES.size() >= MOST_PICTURES) write();
    }

    /** Half the size, each dot from four. */
    private static void frame(NativeImage picture, File file) {
        try (NativeImage image = picture) {
            BufferedImage half = new BufferedImage(image.getWidth() / 2, image.getHeight() / 2, BufferedImage.TYPE_INT_RGB);
            for (int y = 0; y < half.getHeight(); y++) {
                for (int x = 0; x < half.getWidth(); x++) {
                    int red = 0, green = 0, blue = 0;
                    for (int dot = 0; dot < 4; dot++) {
                        int color = image.getPixelRGBA(2 * x + dot % 2, 2 * y + dot / 2); // blue comes first
                        red += color & 255;
                        green += color >> 8 & 255;
                        blue += color >> 16 & 255;
                    }
                    half.setRGB(x, y, red / 4 << 16 | green / 4 << 8 | blue / 4);
                }
            }
            ImageIO.write(half, "jpg", file);
        } catch (IOException e) {
            LOGGER.error("No frame", e);
        }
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
