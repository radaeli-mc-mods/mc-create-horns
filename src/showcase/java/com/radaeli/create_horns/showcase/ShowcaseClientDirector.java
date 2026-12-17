package com.radaeli.create_horns.showcase;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.platform.InputConstants;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Client-side showcase director: drives smooth frame-interpolated subtle orbital camera (at HIGH priority
 * so Tier-4 CameraShake layers naturally on top), overrides FOV for 9:16 vertical framing, selectively
 * hides HUD layers (keeping hand + Note action bar in Wrench scenes), renders crisp black cuts, handles
 * the F8 one-key trigger, and writes exact OBS chapter timestamps.
 */
@EventBusSubscriber(modid = CreateHornsShowcaseMod.MOD_ID, value = Dist.CLIENT)
public final class ShowcaseClientDirector {
    private static final Logger LOGGER = LoggerFactory.getLogger(CreateHornsShowcaseMod.MOD_ID);

    public static final KeyMapping TOGGLE_KEY = new KeyMapping(
            "key.create_horns_showcase.toggle",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_F8,
            "key.categories.create_horns"
    );

    private static ShowcaseNetwork.ShowcaseStatePayload state = ShowcaseNetwork.ShowcaseStatePayload.idle();
    private static boolean savedHideGui;
    private static boolean hasSavedHideGui;
    private static CameraType savedCameraType;

    private static int sceneTicks;
    private static Vec3 prevCamPos;
    private static Vec3 currCamPos;
    private static float prevYaw;
    private static float prevPitch;
    private static float currYaw;
    private static float currPitch;

    // Sky outro (sceneTicks when it started, -1 = none); the sky intro rides on the state payload.
    private static int skyOutroStartTick = -1;
    private static int skyOutroMoveTicks = 1;

    // Timestamp logging
    private static long runStartNanos = -1L;
    private static String openSceneId;
    private static String openSceneName;
    private static long openSceneStartNanos = -1L;
    private static final List<TimestampEntry> timestamps = new ArrayList<>();

    private record TimestampEntry(String id, String name, double startSec, double endSec) {}

    private ShowcaseClientDirector() {}

    public static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(TOGGLE_KEY);
    }

    public static void onStatePacket(ShowcaseNetwork.ShowcaseStatePayload payload) {
        Minecraft mc = Minecraft.getInstance();
        int prevMode = state.mode();
        int nextMode = payload.mode();

        // Timestamp bookkeeping
        long now = System.nanoTime();
        if (prevMode == ShowcaseNetwork.MODE_CINEMA || prevMode == ShowcaseNetwork.MODE_WRENCH) {
            closeOpenTimestamp(now);
        }
        if ((prevMode == ShowcaseNetwork.MODE_IDLE || prevMode == ShowcaseNetwork.MODE_COUNTDOWN)
                && nextMode == ShowcaseNetwork.MODE_BLACK_CUT && runStartNanos < 0L) {
            timestamps.clear();
            runStartNanos = now;
        }
        if (nextMode == ShowcaseNetwork.MODE_CINEMA || nextMode == ShowcaseNetwork.MODE_WRENCH) {
            if (runStartNanos < 0L) {
                timestamps.clear();
                runStartNanos = now;
            }
            openSceneId = payload.sceneId();
            openSceneName = payload.displayName();
            openSceneStartNanos = now;
        }
        if (nextMode == ShowcaseNetwork.MODE_IDLE) {
            if (!timestamps.isEmpty()) {
                writeTimestampsFile();
            }
            runStartNanos = -1L;
            openSceneId = null;
            openSceneName = null;
            openSceneStartNanos = -1L;
        }

        // Save/restore hideGui and camera perspective cleanly
        if (nextMode != ShowcaseNetwork.MODE_IDLE && !hasSavedHideGui) {
            savedHideGui = mc.options.hideGui;
            savedCameraType = mc.options.getCameraType();
            hasSavedHideGui = true;
        }

        state = payload;
        sceneTicks = 0;
        skyOutroStartTick = -1;

        if (nextMode == ShowcaseNetwork.MODE_IDLE) {
            if (hasSavedHideGui) {
                mc.options.hideGui = savedHideGui;
                if (savedCameraType != null) {
                    mc.options.setCameraType(savedCameraType);
                    savedCameraType = null;
                }
                hasSavedHideGui = false;
            }
            prevCamPos = null;
            currCamPos = null;
            if (mc.player != null) {
                mc.player.noPhysics = false;
            }
            return;
        }

        if (mc.options.getCameraType() != CameraType.FIRST_PERSON) {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
        }

        if (nextMode == ShowcaseNetwork.MODE_CINEMA) {
            mc.options.hideGui = true;
        } else if (nextMode == ShowcaseNetwork.MODE_BLACK_CUT
                || nextMode == ShowcaseNetwork.MODE_WRENCH
                || nextMode == ShowcaseNetwork.MODE_PREVIEW
                || nextMode == ShowcaseNetwork.MODE_COUNTDOWN) {
            // Keep hideGui=false so RenderGuiEvent (black screen / 9:16 guides) and Wrench hand + action bar render
            mc.options.hideGui = false;
        }

        if (isCameraControlled(nextMode)) {
            Pose start = poseAt(payload, 0.0, skyBlend(payload, 0.0));
            prevCamPos = start.pos();
            currCamPos = start.pos();
            prevYaw = currYaw = start.yaw();
            prevPitch = currPitch = start.pitch();
            snapLocalPlayer(mc.player, start, nextMode != ShowcaseNetwork.MODE_WRENCH);
        }
    }

    public static void onSkyOutro(ShowcaseNetwork.ShowcaseSkyOutroPayload payload) {
        skyOutroStartTick = sceneTicks;
        skyOutroMoveTicks = Math.max(1, payload.moveTicks());
    }

    public static void onWrenchSwing(ShowcaseNetwork.ShowcaseWrenchSwingPayload payload) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            mc.player.swing(InteractionHand.MAIN_HAND);
        }
        if (mc.level != null) {
            SoundEvent wrenchSound = BuiltInRegistries.SOUND_EVENT.get(
                    ResourceLocation.fromNamespaceAndPath("create", "wrench_rotate"));
            if (wrenchSound == null) {
                wrenchSound = SoundEvents.LEVER_CLICK;
            }
            mc.level.playLocalSound(payload.x(), payload.y(), payload.z(),
                    wrenchSound, SoundSource.PLAYERS, 0.7f, 1.0f, false);
        }
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;

        while (TOGGLE_KEY.consumeClick()) {
            PacketDistributor.sendToServer(new ShowcaseNetwork.ShowcaseCommandPayload(
                    ShowcaseNetwork.CMD_TOGGLE_START_STOP));
        }

        if (!isCameraControlled(state.mode())) return;

        double progress = (state.mode() == ShowcaseNetwork.MODE_CINEMA)
                ? Mth.clamp((double) (sceneTicks - state.moveDelayTicks()) / Math.max(1, state.moveDurationTicks()), 0.0, 1.0)
                : 0.0;

        Pose next = poseAt(state, progress, skyBlend(state, sceneTicks));
        if (currCamPos == null) {
            prevCamPos = next.pos();
            prevYaw = next.yaw();
            prevPitch = next.pitch();
        } else {
            prevCamPos = currCamPos;
            prevYaw = currYaw;
            prevPitch = currPitch;
        }
        currCamPos = next.pos();
        currYaw = next.yaw();
        currPitch = next.pitch();
        sceneTicks++;

        applyLocalPlayerPose(mc.player, state.mode() != ShowcaseNetwork.MODE_WRENCH);
    }

    /**
     * Runs at HIGH priority (before CreateHornsClient's CameraShake at NORMAL) so Tier-4 camera shake
     * layers cleanly on top of the locked cinematic orbit!
     */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        if (!isCameraControlled(state.mode()) || prevCamPos == null || currCamPos == null) return;
        float pt = (float) event.getPartialTick();
        event.setYaw(Mth.rotLerp(pt, prevYaw, currYaw));
        event.setPitch(Mth.lerp(pt, prevPitch, currPitch));
        event.setRoll(0.0f);
    }

    /** Slides the Wrench hand out of frame while the camera cranes up to the sky outro. */
    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        if (state.mode() != ShowcaseNetwork.MODE_WRENCH || skyOutroStartTick < 0) return;
        double b = skyBlend(state, sceneTicks - 2 + event.getPartialTick());
        if (b >= 0.999) {
            event.setCanceled(true);
            return;
        }
        event.getPoseStack().translate(0.0, -0.9 * b, 0.0);
    }

    @SubscribeEvent
    public static void onComputeFov(ViewportEvent.ComputeFov event) {
        int m = state.mode();
        if (m == ShowcaseNetwork.MODE_CINEMA || m == ShowcaseNetwork.MODE_WRENCH || m == ShowcaseNetwork.MODE_PREVIEW) {
            event.setFOV(state.fov());
        }
    }

    @SubscribeEvent
    public static void onRenderGuiLayerPre(RenderGuiLayerEvent.Pre event) {
        int m = state.mode();
        if (m == ShowcaseNetwork.MODE_BLACK_CUT) {
            event.setCanceled(true);
            return;
        }
        if (m == ShowcaseNetwork.MODE_WRENCH) {
            if (skyOutroStartTick >= 0) {
                event.setCanceled(true); // clean sky background: no Note action bar either
                return;
            }
            // Keep ONLY the action bar ("Note: High (3/3)") alongside the first-person Wrench hand!
            if (!event.getName().equals(VanillaGuiLayers.OVERLAY_MESSAGE)) {
                event.setCanceled(true);
            }
            return;
        }
        if (m == ShowcaseNetwork.MODE_PREVIEW) {
            if (!event.getName().equals(VanillaGuiLayers.OVERLAY_MESSAGE)
                    && !event.getName().equals(VanillaGuiLayers.CHAT)) {
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public static void onRenderGuiPost(RenderGuiEvent.Post event) {
        int m = state.mode();
        GuiGraphics graphics = event.getGuiGraphics();
        int width = graphics.guiWidth();
        int height = graphics.guiHeight();

        if (m == ShowcaseNetwork.MODE_BLACK_CUT) {
            graphics.fill(0, 0, width, height, 0xFF000000);
            return;
        }

        if (m == ShowcaseNetwork.MODE_PREVIEW) {
            // Draw translucent 1:1 square guides for logo_* scenes, or 9:16 vertical guides for all other scenes
            boolean square = state.sceneId().startsWith("logo_");
            int targetWidth = square ? height : Math.round(height * (9.0f / 16.0f));
            if (targetWidth < width - 4) {
                int sideBar = (width - targetWidth) / 2;
                graphics.fill(0, 0, sideBar, height, 0x88000000);
                graphics.fill(width - sideBar, 0, width, height, 0x88000000);
                graphics.fill(sideBar - 1, 0, sideBar, height, 0xCCFFFFFF);
                graphics.fill(width - sideBar, 0, width - sideBar + 1, height, 0xCCFFFFFF);
            }
            Minecraft mc = Minecraft.getInstance();
            String aspectLabel = square ? "1:1" : "9:16";
            graphics.drawString(mc.font, "PREVIEW " + aspectLabel + " | " + state.sceneId() + " (" + state.displayName() + ")",
                    8, 8, 0xFFFFFFFF, true);
        }
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        Minecraft mc = Minecraft.getInstance();
        if (hasSavedHideGui) {
            mc.options.hideGui = savedHideGui;
            if (savedCameraType != null) {
                mc.options.setCameraType(savedCameraType);
                savedCameraType = null;
            }
            hasSavedHideGui = false;
        }
        state = ShowcaseNetwork.ShowcaseStatePayload.idle();
        prevCamPos = null;
        currCamPos = null;
        skyOutroStartTick = -1;
        runStartNanos = -1L;
        timestamps.clear();
    }

    // --- Helpers ---

    private static boolean isCameraControlled(int mode) {
        return mode == ShowcaseNetwork.MODE_BLACK_CUT
                || mode == ShowcaseNetwork.MODE_CINEMA
                || mode == ShowcaseNetwork.MODE_WRENCH
                || mode == ShowcaseNetwork.MODE_PREVIEW;
    }

    private record Pose(Vec3 pos, float yaw, float pitch) {}

    /**
     * Scene camera pose blended toward the sky pose by {@code sky01} (1 = only clouds): the camera cranes up
     * {@link ShowcaseScenes#SKY_RISE_BLOCKS} and tilts up to {@link ShowcaseScenes#SKY_PITCH_DEG}, keeping its yaw.
     */
    private static Pose poseAt(ShowcaseNetwork.ShowcaseStatePayload p, double progress01, double sky01) {
        Vec3 base = cameraPosAt(p, progress01);
        float[] angles = lookAngles(base, targetOf(p));
        if (sky01 <= 0.0) {
            return new Pose(base, angles[0], angles[1]);
        }
        Vec3 pos = base.add(0.0, ShowcaseScenes.SKY_RISE_BLOCKS * sky01, 0.0);
        float pitch = (float) Mth.lerp(sky01, angles[1], ShowcaseScenes.SKY_PITCH_DEG);
        return new Pose(pos, angles[0], pitch);
    }

    /** How much of the sky pose is on screen at scene time {@code t} (ticks): intro hold/descent, outro ascent. */
    private static double skyBlend(ShowcaseNetwork.ShowcaseStatePayload p, double t) {
        double blend = 0.0;
        if (p.skyIntroHoldTicks() > 0) {
            double move = Math.max(1, p.skyIntroMoveTicks());
            blend = 1.0 - smootherstep((t - p.skyIntroHoldTicks()) / move);
        }
        if (skyOutroStartTick >= 0) {
            blend = Math.max(blend, smootherstep((t - skyOutroStartTick) / skyOutroMoveTicks));
        }
        return blend;
    }

    private static double smootherstep(double t) {
        double c = Mth.clamp(t, 0.0, 1.0);
        return c * c * c * (c * (c * 6.0 - 15.0) + 10.0);
    }

    private static Vec3 targetOf(ShowcaseNetwork.ShowcaseStatePayload p) {
        return new Vec3(p.targetX(), p.targetY(), p.targetZ());
    }

    private static Vec3 cameraPosAt(ShowcaseNetwork.ShowcaseStatePayload p, double progress01) {
        double c = Mth.clamp(progress01, 0.0, 1.0);
        double smooth = c * c * (3.0 - 2.0 * c);
        if (Math.abs(p.distanceEnd() - p.distanceStart()) > 1e-4) {
            // Straight-line Cartesian dolly between exact start and end points (avoids vertical arching on pullbacks)
            return sphericalPoint(p, p.distanceStart(), p.azStartDeg(), p.elevationStartDeg())
                    .lerp(sphericalPoint(p, p.distanceEnd(), p.azEndDeg(), p.elevationEndDeg()), smooth);
        }
        double az = p.azStartDeg() + (p.azEndDeg() - p.azStartDeg()) * smooth;
        double el = p.elevationStartDeg() + (p.elevationEndDeg() - p.elevationStartDeg()) * smooth;
        return sphericalPoint(p, p.distanceStart(), az, el);
    }

    private static Vec3 sphericalPoint(ShowcaseNetwork.ShowcaseStatePayload p, double dist, double azDeg, double elDeg) {
        double az = Math.toRadians(azDeg);
        double el = Math.toRadians(elDeg);
        double horiz = dist * Math.cos(el);
        return new Vec3(
                p.targetX() + Math.sin(az) * horiz,
                p.targetY() + Math.sin(el) * dist,
                p.targetZ() + Math.cos(az) * horiz
        );
    }

    private static void snapLocalPlayer(LocalPlayer player, Pose pose, boolean noclip) {
        if (player == null) return;
        Vec3 cam = pose.pos();
        double footY = cam.y - player.getEyeHeight();
        float[] angles = {pose.yaw(), pose.pitch()};
        player.noPhysics = noclip;
        player.setDeltaMovement(Vec3.ZERO);
        player.xo = cam.x;
        player.yo = footY;
        player.zo = cam.z;
        player.xOld = cam.x;
        player.yOld = footY;
        player.zOld = cam.z;
        player.setPos(cam.x, footY, cam.z);
        player.yRotO = angles[0];
        player.xRotO = angles[1];
        player.setYRot(angles[0]);
        player.setXRot(angles[1]);
        player.yHeadRotO = angles[0];
        player.yHeadRot = angles[0];
    }

    private static void applyLocalPlayerPose(LocalPlayer player, boolean noclip) {
        Vec3 prevCam = prevCamPos;
        Vec3 currCam = currCamPos;
        double eye = player.getEyeHeight();
        float[] prevAngles = {prevYaw, prevPitch};
        float[] currAngles = {currYaw, currPitch};
        player.noPhysics = noclip;
        player.getAbilities().flying = true;
        player.setDeltaMovement(Vec3.ZERO);
        player.xo = prevCam.x;
        player.yo = prevCam.y - eye;
        player.zo = prevCam.z;
        player.setPos(currCam.x, currCam.y - eye, currCam.z);
        player.yRotO = prevAngles[0];
        player.xRotO = prevAngles[1];
        player.setYRot(currAngles[0]);
        player.setXRot(currAngles[1]);
        player.yHeadRotO = prevAngles[0];
        player.yHeadRot = currAngles[0];
    }

    private static float[] lookAngles(Vec3 from, Vec3 to) {
        double dx = to.x - from.x;
        double dy = to.y - from.y;
        double dz = to.z - from.z;
        double horiz = Math.sqrt(dx * dx + dz * dz);
        float yaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
        float pitch = (float) (-Math.toDegrees(Math.atan2(dy, horiz)));
        return new float[]{yaw, pitch};
    }

    private static void closeOpenTimestamp(long nowNanos) {
        if (openSceneId == null || runStartNanos < 0L || openSceneStartNanos < 0L) return;
        double startSec = (openSceneStartNanos - runStartNanos) / 1_000_000_000.0;
        double endSec = (nowNanos - runStartNanos) / 1_000_000_000.0;
        timestamps.add(new TimestampEntry(openSceneId, openSceneName, startSec, endSec));
        openSceneId = null;
        openSceneName = null;
        openSceneStartNanos = -1L;
    }

    private static void writeTimestampsFile() {
        try {
            Path dir = Minecraft.getInstance().gameDirectory.toPath().resolve("showcase");
            Files.createDirectories(dir);
            Path out = dir.resolve("timestamps.txt");
            StringBuilder sb = new StringBuilder();
            sb.append("# Create: Horns & Whistles - Showcase Recording Timestamps\n");
            sb.append("# Recorded: ").append(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))).append("\n");
            sb.append("# Reference 00:00.000 = start of the first black cut (right after countdown)\n\n");
            int idx = 1;
            for (TimestampEntry e : timestamps) {
                sb.append(String.format("%02d. [%s -> %s] (%5.2fs)  %-24s  %s%n",
                        idx++, formatTime(e.startSec()), formatTime(e.endSec()),
                        e.endSec() - e.startSec(), e.id(), e.name()));
            }
            Files.writeString(out, sb.toString(), StandardCharsets.UTF_8);
            LOGGER.info("Saved showcase timestamps to {}", out.toAbsolutePath());
        } catch (IOException ex) {
            LOGGER.error("Failed to write showcase timestamps", ex);
        }
    }

    private static String formatTime(double seconds) {
        int totalMs = Math.max(0, (int) Math.round(seconds * 1000.0));
        int mins = totalMs / 60000;
        int secs = (totalMs % 60000) / 1000;
        int ms = totalMs % 1000;
        return String.format("%02d:%02d.%03d", mins, secs, ms);
    }
}
