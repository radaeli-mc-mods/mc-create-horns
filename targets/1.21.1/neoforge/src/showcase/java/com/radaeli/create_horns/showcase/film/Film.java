package com.radaeli.create_horns.showcase.film;

import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.Channels;
import java.nio.channels.WritableByteChannel;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL21;
import org.lwjgl.opengl.GL32;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.GlStateManager;

import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

import com.radaeli.create_horns.showcase.CreateHornsShowcaseMod;
import com.radaeli.create_horns.showcase.clip.ClipDirector;

/**
 * Films the first clip that plays, picture by picture and without sound, with {@code -Dcreate_horns_showcase.film=file.mp4}.
 * No picture is lost on a slow computer: the clip takes longer. With {@code -Dcreate_horns_showcase.live=true} it plays at
 * its real speed, and pictures that the game was too late for are repeated. Needs ffmpeg. With
 * {@code -Dcreate_horns_showcase.encoder=nvenc} an NVIDIA card packs the film instead of the processor.
 *
 * <p>The graphics card copies each picture to a buffer of its own while the game goes on to the next one. When the copy is
 * ready, the writer reads it straight from there. Only the render thread talks to OpenGL.
 */
@EventBusSubscriber(modid = CreateHornsShowcaseMod.MOD_ID, value = Dist.CLIENT)
final class Film {
    private static final Logger LOGGER = LoggerFactory.getLogger("create_horns_film");
    private static final String FILE = System.getProperty("create_horns_showcase.film");
    private static final boolean LIVE = Boolean.getBoolean("create_horns_showcase.live");
    private static final String ENCODER = System.getProperty("create_horns_showcase.encoder", "x264");
    private static final List<String> X264 = List.of("-c:v", "libx264", "-preset", "veryfast", "-crf", "8");
    private static final List<String> NVENC = List.of("-c:v", "hevc_nvenc", "-preset", "p4", "-tune", "hq", "-rc", "vbr", "-cq", "12",
            "-b:v", "0", "-maxrate", "800M", "-bufsize", "1600M", "-bf", "0", "-tag:v", "hvc1");
    /** Live, enough for half a second in which ffmpeg does not get to work. */
    private static final int BUFFERS = LIVE ? 32 : 6;
    private static final long PATIENCE = TimeUnit.MILLISECONDS.toNanos(100);

    /** A buffer of the graphics card with one picture on its way to the film. */
    private static final class Picture {
        final int buffer;
        /** Of the copy, 0 when it is ready. */
        long fence;
        /** Only while the writer has it. */
        @Nullable ByteBuffer pixels;
        /** How often it is in the film. 0 ends the film. */
        int times;

        Picture(int buffer) {
            this.buffer = buffer;
        }
    }

    private static @Nullable Film film;
    private static boolean done;

    private final Process ffmpeg;
    private final int width, height;
    /** A picture goes from free to copied, full and written, and back. The first two are of the render thread. */
    private final Deque<Picture> free = new ArrayDeque<>(), copied = new ArrayDeque<>();
    private final BlockingQueue<Picture> full = new ArrayBlockingQueue<>(BUFFERS + 1), written = new ArrayBlockingQueue<>(BUFFERS);
    private final Thread writer;
    private final long started = System.nanoTime();
    private volatile @Nullable IOException failure;
    private int frames, late, repeated;

    private Film(RenderTarget picture) throws IOException {
        width = picture.width;
        height = picture.height;
        File file = new File(FILE).getAbsoluteFile();
        file.getParentFile().mkdirs();
        // The first row of OpenGL is the lowest one. All the color stays, and short groups of pictures are quick to look up
        List<String> command = new ArrayList<>(List.of("ffmpeg", "-y", "-loglevel", "warning",
                "-f", "rawvideo", "-pixel_format", "bgr0", "-video_size", width + "x" + height,
                "-framerate", String.valueOf(FrameClock.FPS), "-i", "-",
                "-vf", "vflip,scale=in_range=pc:out_range=tv:out_color_matrix=bt709:flags=accurate_rnd+full_chroma_int,format=yuv444p"));
        command.addAll(switch (ENCODER) {
            case "x264" -> X264;
            case "nvenc" -> NVENC;
            default -> throw new IOException("No encoder is called " + ENCODER);
        });
        command.addAll(List.of("-g", "30", "-color_primaries", "bt709", "-color_trc", "bt709", "-colorspace", "bt709", "-color_range", "tv",
                "-movflags", "+faststart", file.getPath()));
        ffmpeg = new ProcessBuilder(command).redirectErrorStream(true).redirectOutput(new File(file.getPath() + ".log")).start();
        for (int i = 0; i < BUFFERS; i++) {
            Picture buffer = new Picture(GlStateManager._glGenBuffers());
            GlStateManager._glBindBuffer(GL21.GL_PIXEL_PACK_BUFFER, buffer.buffer);
            GL15.glBufferData(GL21.GL_PIXEL_PACK_BUFFER, width * height * 4L, GL15.GL_STREAM_READ);
            free.add(buffer);
        }
        GlStateManager._glBindBuffer(GL21.GL_PIXEL_PACK_BUFFER, 0);
        writer = new Thread(this::write, "Film writer");
        writer.setDaemon(true);
        writer.start();
        LOGGER.info("Films {} x {} to {} with {}", width, height, file, ENCODER);
    }

    private void write() {
        try (WritableByteChannel out = Channels.newChannel(ffmpeg.getOutputStream())) {
            for (Picture picture = full.take(); picture.times > 0; picture = full.take()) {
                for (int i = 0; i < picture.times; i++) {
                    while (picture.pixels.hasRemaining()) out.write(picture.pixels);
                    picture.pixels.clear();
                }
                written.put(picture);
            }
        } catch (IOException e) {
            failure = e;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private void take(RenderTarget picture) throws IOException, InterruptedException {
        if (picture.width != width || picture.height != height) throw new IOException("The picture changed its size");
        while (!copied.isEmpty() && pass(0)) {}
        for (Picture back = written.poll(); back != null; back = written.poll()) release(back);
        while (free.isEmpty()) {
            if (failure != null) throw failure;
            // One is with the writer, or else all of them wait for the graphics card
            if (copied.size() == BUFFERS) pass(PATIENCE);
            else {
                Picture back = written.poll(PATIENCE, TimeUnit.NANOSECONDS);
                if (back != null) release(back);
            }
        }
        Picture next = free.remove();
        GlStateManager._bindTexture(picture.getColorTextureId());
        GlStateManager._pixelStore(GL11.GL_PACK_ALIGNMENT, 4);
        GlStateManager._pixelStore(GL11.GL_PACK_ROW_LENGTH, 0);
        GlStateManager._glBindBuffer(GL21.GL_PIXEL_PACK_BUFFER, next.buffer);
        GL11.glGetTexImage(GL11.GL_TEXTURE_2D, 0, GL12.GL_BGRA, GL11.GL_UNSIGNED_BYTE, 0L);
        GlStateManager._glBindBuffer(GL21.GL_PIXEL_PACK_BUFFER, 0);
        next.fence = GL32.glFenceSync(GL32.GL_SYNC_GPU_COMMANDS_COMPLETE, 0);
        int times = FrameClock.step();
        next.times = times;
        copied.add(next);
        frames += times;
        if (times == 1) return;
        late++;
        repeated += times - 1;
        LOGGER.info("Picture {} came {} late, at tick {}", frames, times - 1, (int) ClipDirector.time(0));
    }

    /** Gives the oldest copy to the writer. False when it is not ready after so many nanoseconds. */
    private boolean pass(long patience) throws IOException, InterruptedException {
        Picture oldest = copied.element();
        int state = GL32.glClientWaitSync(oldest.fence, GL32.GL_SYNC_FLUSH_COMMANDS_BIT, patience);
        if (state == GL32.GL_TIMEOUT_EXPIRED) return false;
        if (state == GL32.GL_WAIT_FAILED) throw new IOException("The graphics card lost a picture");
        GL32.glDeleteSync(oldest.fence);
        oldest.fence = 0;
        GlStateManager._glBindBuffer(GL21.GL_PIXEL_PACK_BUFFER, oldest.buffer);
        oldest.pixels = GL15.glMapBuffer(GL21.GL_PIXEL_PACK_BUFFER, GL15.GL_READ_ONLY, width * height * 4L, null);
        GlStateManager._glBindBuffer(GL21.GL_PIXEL_PACK_BUFFER, 0);
        if (oldest.pixels == null) throw new IOException("The graphics card does not show a picture");
        full.put(copied.remove());
        return true;
    }

    /** Takes a buffer back from the writer. */
    private void release(Picture picture) {
        GlStateManager._glBindBuffer(GL21.GL_PIXEL_PACK_BUFFER, picture.buffer);
        GL15.glUnmapBuffer(GL21.GL_PIXEL_PACK_BUFFER);
        GlStateManager._glBindBuffer(GL21.GL_PIXEL_PACK_BUFFER, 0);
        picture.pixels = null;
        free.add(picture);
    }

    private void close() {
        try {
            try {
                while (failure == null && !copied.isEmpty()) pass(PATIENCE);
            } catch (IOException e) {
                LOGGER.error("The last pictures are missing", e);
            }
            full.put(new Picture(0));
            writer.join();
            for (Picture back = written.poll(); back != null; back = written.poll()) release(back);
            for (Picture lost : copied) GL32.glDeleteSync(lost.fence);
            free.forEach(picture -> GlStateManager._glDeleteBuffers(picture.buffer));
            copied.forEach(picture -> GlStateManager._glDeleteBuffers(picture.buffer));
            int exit = ffmpeg.waitFor();
            LOGGER.info("Filmed {} pictures in {} s, {} of them repeated in {} places, ffmpeg ended with {}", frames,
                    (System.nanoTime() - started) / 1_000_000_000, repeated, late, exit);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static void end() {
        FrameClock.stop();
        done = true;
        if (film != null) film.close();
        film = null;
    }

    /** After the clip has moved. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void onClientTick(ClientTickEvent.Post event) {
        if (FILE == null || done) return;
        if (FrameClock.running()) {
            if (ClipDirector.rolling()) FrameClock.clientTicked();
            else end();
        } else if (ClipDirector.rolling()) {
            try {
                film = new Film(Minecraft.getInstance().getMainRenderTarget());
                FrameClock.start(LIVE);
            } catch (IOException e) {
                LOGGER.error("No film. Is ffmpeg installed?", e);
                done = true;
            }
        }
    }

    @SubscribeEvent
    static void onFrame(RenderFrameEvent.Post event) {
        if (film == null || FrameClock.frame() < 0) return;
        try {
            film.take(Minecraft.getInstance().getMainRenderTarget());
        } catch (IOException e) {
            LOGGER.error("The film stops at picture {}", film.frames, e);
            end();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    @SubscribeEvent
    static void onServerTick(ServerTickEvent.Pre event) {
        FrameClock.awaitClient();
    }
}
