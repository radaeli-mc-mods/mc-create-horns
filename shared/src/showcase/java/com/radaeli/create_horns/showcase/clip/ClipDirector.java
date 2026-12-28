package com.radaeli.create_horns.showcase.clip;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Predicate;

import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWCursorPosCallback;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.mojang.blaze3d.platform.Window;

import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Plays {@link Clip}s in a world of one player: darkness while the stage is built, the clip, darkness, and everything
 * back as it was. Runs on the client thread and hands the rest to the integrated server.
 */
public final class ClipDirector {
    private static final Logger LOGGER = LoggerFactory.getLogger("create_horns_showcase");
    private static final int DARK_BEFORE = 60;
    /** How long the terrain has to stay completely drawn before the picture opens. A new stage comes in a few batches. */
    private static final int STEADY = 30;
    /** Opens anyway: something else in the world may never let the terrain rest. */
    private static final int DARK_LIMIT = 300;
    private static final int DARK_AFTER = 20;
    private static final int TIMEOUT = 600;
    /** A rehearsal may leave out what comes before a tick, best the first one of a shot. */
    private static final int FROM = Integer.getInteger("create_horns_showcase.from", 0);

    private enum Phase { DARK, ROLLING, ENDING }

    /** What the player had before the first clip. */
    private record Before(ServerLevel level, Vec3 position, float yaw, float pitch, GameType mode, boolean flying,
                          List<ItemStack> hotbar, ItemStack offhand, int selected, boolean unsaved) {}

    private record Options(int fov, double fovEffects, int guiScale, boolean bobView, boolean hideGui, CameraType camera,
                           int chunks) {}

    private static final List<Clip> QUEUE = new ArrayList<>();
    private static @Nullable Clip clip;
    private static @Nullable Take take;
    private static Phase phase = Phase.DARK;
    private static int tick, steady;
    private static @Nullable Place place;
    /** Shots still to look at in the dark, so that the game has drawn all of them before the first one. */
    private static final List<Take.Pose> UNSEEN = new ArrayList<>();
    private static volatile boolean built;
    private static @Nullable Before before; // only touched by the server
    private static @Nullable Options options;
    private static Take.Pose last = new Take.Pose(Vec3.ZERO, 0, 0);
    private static Take.Pose now = last;
    private static Take.@Nullable Point mouse;
    private static int strays;

    private ClipDirector() {}

    public static boolean playing() {
        return clip != null;
    }

    /** Whether the picture is open and a clip moves. */
    public static boolean rolling() {
        return clip != null && phase == Phase.ROLLING;
    }

    /** Ticks on which the camera was not where the clip had it, in all clips since the game started. */
    static int strays() {
        return strays;
    }

    /** What is left on the screen, or null when no clip is on it. */
    public static Take.@Nullable Hud hud() {
        return take != null && phase == Phase.ROLLING ? take.hud() : null;
    }

    // --- commands ---

    public static void play(List<Clip> clips) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.getSingleplayerServer() == null || clips.isEmpty()) return;
        stop();
        options = new Options(mc.options.fov().get(), mc.options.fovEffectScale().get(), mc.options.guiScale().get(),
                mc.options.bobView().get(), mc.options.hideGui, mc.options.getCameraType(),
                mc.options.renderDistance().get());
        onServer((level, player) -> {
            List<ItemStack> hotbar = new ArrayList<>();
            for (int slot = 0; slot < 9; slot++) hotbar.add(player.getInventory().getItem(slot).copy());
            before = new Before(level, player.position(), player.getYRot(), player.getXRot(), player.gameMode.getGameModeForPlayer(),
                    player.getAbilities().flying, hotbar, player.getOffhandItem().copy(), player.getInventory().selected, level.noSave);
            // The world saves itself every five minutes, and the game stops for a moment
            saving(level, false);
        });
        QUEUE.addAll(clips);
        next(mc);
    }

    public static void stop() {
        QUEUE.clear();
        if (clip != null) finish(Minecraft.getInstance());
    }

    // --- playing ---

    private static void next(Minecraft mc) {
        clip = QUEUE.remove(0);
        place = clip.place() != null ? clip.place() : ClipStage.place(Clips.ALL.indexOf(clip));
        take = clip.take(place.origin());
        phase = Phase.DARK;
        tick = steady = 0;
        built = false;
        mouse = null;
        KeyMapping.releaseAll();
        mc.setScreen(new Darkness());
        chunks(mc, take.chunks() > 0 ? take.chunks() : options.chunks);
        UNSEEN.clear();
        UNSEEN.addAll(take.shots());
        now = last = UNSEEN.remove(0);
        Clip current = clip;
        Take staged = take;
        Place stage = place;
        onServer((level, player) -> {
            player.stopRiding();
            player.setGameMode(staged.isGhost() ? GameType.SPECTATOR : GameType.CREATIVE);
            for (int slot = 0; slot < 9; slot++) {
                player.getInventory().setItem(slot, slot < staged.items().size() ? staged.items().get(slot) : ItemStack.EMPTY);
            }
            player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
            player.getAbilities().flying = !staged.filmsPlayer();
            player.onUpdateAbilities();
            Take.Pose pose = staged.shots().get(0);
            player.teleportTo(level, pose.eyes().x, pose.eyes().y - player.getEyeHeight(), pose.eyes().z, pose.yaw(), pose.pitch());
            ClipStage.build(level, stage, current);
            built = true;
        });
        LOGGER.info("Clip {} starts", current.id());
    }

    /**
     * At the end of every client tick.
     *
     * @param drawn whether the game has drawn the terrain around a block, which each version asks by another name
     */
    public static void tick(Predicate<BlockPos> drawn) {
        if (clip == null || take == null) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.getSingleplayerServer() == null) {
            forget(mc);
            return;
        }
        switch (phase) {
            case DARK -> {
                tick++;
                if (!(mc.screen instanceof Darkness)) mc.setScreen(new Darkness()); // closed with Escape
                boolean ready = built && mc.player.getEyePosition().distanceTo(now.eyes()) < 1
                        && place.marks().stream().noneMatch(pos -> mc.level.getBlockState(pos).isAir());
                steady = ready && inView(mc).stream().allMatch(drawn) ? steady + 1 : 0;
                hold(mc.player);
                if (tick > TIMEOUT) {
                    LOGGER.error("The stage of clip {} never appeared", clip.id());
                    stop();
                } else if (ready && tick >= DARK_BEFORE && (steady >= (UNSEEN.isEmpty() ? STEADY : STEADY / 3) || tick >= DARK_LIMIT)) {
                    if (UNSEEN.isEmpty()) {
                        roll(mc);
                    } else {
                        now = last = UNSEEN.remove(0);
                        tick = DARK_BEFORE;
                        steady = 0;
                    }
                }
            }
            case ROLLING -> {
                double away = mc.player.getEyePosition().distanceTo(now.eyes());
                if (away > 0.05 && ++strays <= 5) LOGGER.error("Something moved the camera {} blocks away on tick {} of clip {}", away, tick, clip.id());
                tick++;
                run(mc);
            }
            case ENDING -> {
                hold(mc.player);
                if (++tick < DARK_AFTER) return;
                if (QUEUE.isEmpty()) {
                    finish(mc);
                } else {
                    Place left = place;
                    onServer((level, player) -> left.leave().accept(level));
                    next(mc);
                }
            }
        }
    }

    /** Blocks all over the first picture. The game draws only what the camera sees, so the rest of the stage does not count. */
    private static List<BlockPos> inView(Minecraft mc) {
        double up = take.fov() * 0.45, side = Math.toDegrees(Math.atan(Math.tan(Math.toRadians(up)) * 16 / 9));
        List<BlockPos> blocks = new ArrayList<>();
        for (int x = -1; x <= 1; x++) {
            for (int y = -1; y <= 1; y++) {
                Vec3 look = Vec3.directionFromRotation((float) (now.pitch() + y * up), (float) (now.yaw() + x * side));
                BlockHitResult hit = mc.level.clip(new ClipContext(now.eyes(), now.eyes().add(look.scale(30)),
                        ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, mc.player));
                if (hit.getType() == HitResult.Type.BLOCK) blocks.add(hit.getBlockPos());
            }
        }
        return blocks;
    }

    private static void roll(Minecraft mc) {
        phase = Phase.ROLLING;
        tick = 0;
        mc.options.hideGui = take.hud() == Take.Hud.NONE;
        mc.options.fov().set(take.fov());
        mc.options.fovEffectScale().set(0.0);
        mc.options.bobView().set(false);
        mc.options.setCameraType(take.filmsPlayer() ? CameraType.THIRD_PERSON_FRONT : CameraType.FIRST_PERSON);
        if (take.guiScale() > 0) scale(mc, take.guiScale());
        mc.player.getInventory().selected = 0;
        mc.setScreen(null);
        run(mc);
        if (FROM <= 0) return;
        tick = FROM;
        run(mc);
        last = now;
    }

    private static void run(Minecraft mc) {
        last = now;
        now = take.pose(tick);
        if (take.cuts(tick)) last = now;
        hold(mc.player);
        for (Take.Cue cue : take.cues()) if (cue.tick() == tick) cue.action().accept(mc);
        if (tick < take.length()) return;
        LOGGER.info("Clip {} ends after {} ticks", clip.id(), tick);
        phase = Phase.ENDING;
        tick = 0;
        KeyMapping.releaseAll();
        mc.setScreen(new Darkness());
        // The interface may be larger than the darkness of the next clip expects
        if (options != null && take.guiScale() > 0) scale(mc, options.guiScale);
    }

    private static void saving(ServerLevel level, boolean on) {
        level.getServer().getAllLevels().forEach(each -> each.noSave = !on);
    }

    /** Puts the player where the camera is. The game draws what is between the last tick and this one. */
    private static void hold(LocalPlayer player) {
        double height = player.getEyeHeight();
        player.setDeltaMovement(Vec3.ZERO);
        player.setPos(now.eyes().x, now.eyes().y - height, now.eyes().z);
        player.xo = player.xOld = last.eyes().x;
        player.yo = player.yOld = last.eyes().y - height;
        player.zo = player.zOld = last.eyes().z;
        player.setYRot(now.yaw());
        player.setXRot(now.pitch());
        player.yRotO = last.yaw();
        player.xRotO = last.pitch();
        player.yHeadRot = player.yBodyRot = now.yaw();
        player.yHeadRotO = player.yBodyRotO = last.yaw();
    }

    /** Where the camera looks, whatever the mouse on the desk does, or null when no clip plays. */
    public static Take.@Nullable Pose view(float partialTick) {
        if (take == null || phase != Phase.ROLLING || take.filmsPlayer()) return null;
        return new Take.Pose(now.eyes(), Mth.rotLerp(partialTick, last.yaw(), now.yaw()), Mth.lerp(partialTick, last.pitch(), now.pitch()));
    }

    /** The moment of the clip that a frame shows, in ticks. Like the camera, it is on its way from the last tick to this one. */
    public static double time(float partialTick) {
        return phase == Phase.ROLLING ? Math.max(0, tick - 1 + partialTick) : 0;
    }

    /** Before each frame of a screen: takes the real mouse to where the clip has it, so that a recording shows it. */
    public static void moveMouse(float partialTick) {
        if (take == null || phase != Phase.ROLLING) return;
        Minecraft mc = Minecraft.getInstance();
        Window window = mc.getWindow();
        Take.Point at = new Take.Point(window.getGuiScaledWidth() / 2.0, window.getGuiScaledHeight() / 2.0);
        double time = tick + partialTick;
        for (Take.Glide glide : take.glides()) {
            if (time < glide.from()) break;
            Take.Point to = glide.target().get();
            double t = Take.ease((time - glide.from()) / (glide.to() - glide.from()));
            at = new Take.Point(Mth.lerp(t, at.x(), to.x()), Mth.lerp(t, at.y(), to.y()));
        }
        if (at.equals(mouse)) return;
        mouse = at;
        double x = at.x() * window.getScreenWidth() / window.getGuiScaledWidth();
        double y = at.y() * window.getScreenHeight() / window.getGuiScaledHeight();
        if (focused(window)) GLFW.glfwSetCursorPos(window.getWindow(), x, y);
        // Windows does not always report a move that no hand made, so the game hears it from here
        GLFWCursorPosCallback game = GLFW.glfwSetCursorPosCallback(window.getWindow(), null);
        if (game == null) return;
        GLFW.glfwSetCursorPosCallback(window.getWindow(), game);
        game.invoke(window.getWindow(), x, y);
    }

    /** The game believes it is in front until it loses the focus for the first time, even when it never had it. */
    static boolean focused(Window window) {
        return GLFW.glfwGetWindowAttrib(window.getWindow(), GLFW.GLFW_FOCUSED) == GLFW.GLFW_TRUE;
    }

    // --- putting everything back ---

    private static void chunks(Minecraft mc, int distance) {
        if (mc.options.renderDistance().get() != distance) mc.options.renderDistance().set(distance);
    }

    private static void finish(Minecraft mc) {
        Place stage = place;
        onServer((level, player) -> {
            ClipStage.silence(level, stage);
            stage.leave().accept(level);
            Before was = before;
            before = null;
            if (was == null) return;
            saving(level, !was.unsaved);
            for (int slot = 0; slot < 9; slot++) player.getInventory().setItem(slot, was.hotbar.get(slot));
            player.setItemInHand(InteractionHand.OFF_HAND, was.offhand);
            player.setGameMode(was.mode);
            player.getAbilities().flying = was.flying && player.getAbilities().mayfly;
            player.onUpdateAbilities();
            player.teleportTo(was.level, was.position.x, was.position.y, was.position.z, was.yaw, was.pitch);
            Minecraft.getInstance().execute(() -> {
                LocalPlayer local = Minecraft.getInstance().player;
                if (local != null) local.getInventory().selected = was.selected;
            });
        });
        forget(mc);
        if (mc.player != null) mc.player.displayClientMessage(Component.literal("[Showcase] Done."), false);
    }

    private static void forget(Minecraft mc) {
        QUEUE.clear();
        clip = null;
        take = null;
        KeyMapping.releaseAll();
        Options was = options;
        options = null;
        if (was != null) {
            chunks(mc, was.chunks);
            mc.options.fov().set(was.fov);
            mc.options.fovEffectScale().set(was.fovEffects);
            mc.options.bobView().set(was.bobView);
            mc.options.hideGui = was.hideGui;
            mc.options.setCameraType(was.camera);
            if (!mc.options.guiScale().get().equals(was.guiScale)) scale(mc, was.guiScale);
        }
        if (mc.level != null && mc.screen != null) mc.setScreen(null);
    }

    private static void scale(Minecraft mc, int scale) {
        mc.options.guiScale().set(scale);
        mc.resizeDisplay();
    }

    static void onServer(BiConsumer<ServerLevel, ServerPlayer> action) {
        Minecraft mc = Minecraft.getInstance();
        IntegratedServer server = mc.getSingleplayerServer();
        if (server == null || mc.player == null) return;
        var id = mc.player.getUUID();
        server.execute(() -> {
            ServerPlayer player = server.getPlayerList().getPlayer(id);
            if (player != null) action.accept(server.overworld(), player);
        });
    }

    /** A black picture to cut on. It does not pause the game. */
    static final class Darkness extends Screen {
        Darkness() {
            super(Component.empty());
        }

        @Override
        public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            graphics.fill(0, 0, width, height, 0xFF000000);
        }

        @Override
        public boolean isPauseScreen() {
            return false;
        }
    }
}
