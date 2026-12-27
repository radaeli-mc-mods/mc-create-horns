package com.radaeli.create_horns.showcase.clip;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.IntFunction;
import java.util.function.Supplier;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Timeline of a {@link Clip}: what happens on each tick, where the camera and the mouse are, and what is on the screen. */
public final class Take {
    public enum Hud {
        /** Only the world. */
        NONE,
        /** The hand, the outline of the block it points at, and Create's hints. */
        HAND
    }

    /** Eyes of the player, which are the camera of every shot in first person. */
    public record Pose(Vec3 eyes, float yaw, float pitch) {
        /** Looks at a target. */
        public static Pose at(Vec3 eyes, Vec3 target) {
            Vec3 to = target.subtract(eyes);
            return new Pose(eyes, (float) Math.toDegrees(Math.atan2(-to.x, to.z)), (float) -Math.toDegrees(Math.atan2(to.y, to.horizontalDistance())));
        }

        /** Whether most of what the other one shows is in this picture too. */
        boolean sees(Pose other) {
            return eyes.distanceTo(other.eyes) < 6 && Math.abs(Mth.wrapDegrees(yaw - other.yaw)) < 20 && Math.abs(pitch - other.pitch) < 12;
        }
    }

    public record Point(double x, double y) {}

    public record Cue(int tick, Consumer<Minecraft> action) {}

    /** @param cut the picture jumps here instead of moving */
    private record Key(int tick, Pose pose, boolean cut) {}

    /** @param target in GUI pixels, asked while the mouse moves because the screen has to be open to know it */
    record Glide(int from, int to, Supplier<Point> target) {}

    private final BlockPos origin;
    private final List<Cue> cues = new ArrayList<>();
    private final List<Key> keys = new ArrayList<>();
    private final List<Glide> glides = new ArrayList<>();
    private final List<ItemStack> hotbar = new ArrayList<>();
    private Hud hud = Hud.NONE;
    private int fov = 60;
    private int chunks;
    private int guiScale;
    private boolean facingPlayer, ghost;
    private int length;
    private boolean cutting;

    Take(BlockPos origin) {
        this.origin = origin;
    }

    // --- writing ---

    /** A place on the stage. */
    public BlockPos at(int x, int y, int z) {
        return origin.offset(x, y, z);
    }

    public Vec3 point(double x, double y, double z) {
        return Vec3.atLowerCornerOf(origin).add(x, y, z);
    }

    public Take lasts(int ticks) {
        length = ticks;
        return this;
    }

    public Take hud(Hud hud) {
        this.hud = hud;
        return this;
    }

    /** Render distance, for a place that is closed anyway and changes while the camera rolls. */
    public Take chunks(int distance) {
        chunks = distance;
        return this;
    }

    public Take fov(int degrees) {
        fov = degrees;
        return this;
    }

    /** Size of the interface during the clip. Without it, the one of the player. */
    public Take guiScale(int scale) {
        guiScale = scale;
        return this;
    }

    /**
     * For a camera that goes close to blocks. The player behind it has a body, and the server sends back one that gets into
     * a block, so the picture would jump between two shots.
     */
    public Take ghost() {
        ghost = true;
        return this;
    }

    /** Films the player from the front instead of through their eyes. */
    public Take facingPlayer() {
        facingPlayer = true;
        return this;
    }

    /** First slots of the hotbar. The first one starts in the hand. */
    public Take hotbar(ItemStack... stacks) {
        hotbar.addAll(List.of(stacks));
        return this;
    }

    /** On the client. */
    public Take cue(int tick, Consumer<Minecraft> action) {
        cues.add(new Cue(tick, action));
        return this;
    }

    public Take server(int tick, BiConsumer<ServerLevel, ServerPlayer> action) {
        return cue(tick, mc -> ClipDirector.onServer(action));
    }

    public Take camera(int tick, Vec3 eyes, float yaw, float pitch) {
        keys.add(new Key(tick, new Pose(eyes, yaw, pitch), cutting));
        cutting = false;
        return this;
    }

    public Take camera(int tick, Vec3 eyes, Vec3 target) {
        Pose pose = Pose.at(eyes, target);
        return camera(tick, eyes, pose.yaw, pose.pitch);
    }

    /** Around a point: azimuth 0 is due south and positive to the east, elevation looks down at it. */
    public Take orbit(int tick, Vec3 target, double distance, double azimuth, double elevation) {
        double az = Math.toRadians(azimuth), el = Math.toRadians(elevation);
        return camera(tick, target.add(Math.sin(az) * Math.cos(el) * distance, Math.sin(el) * distance,
                Math.cos(az) * Math.cos(el) * distance), target);
    }

    /** A shot that somebody else works out tick by tick. */
    public Take shot(int from, int to, IntFunction<Pose> path) {
        for (int tick = from; tick <= to; tick++) keys.add(new Key(tick, path.apply(tick), tick == from));
        return this;
    }

    /** The next camera position starts another shot. */
    public Take cut() {
        cutting = true;
        return this;
    }

    public Take mouse(int from, int to, Supplier<Point> target) {
        glides.add(new Glide(from, to, target));
        return this;
    }

    // --- playing ---

    public Pose pose(int tick) {
        Key before = keys.get(0);
        for (Key key : keys) {
            if (key.tick > tick && key.cut) return before.pose;
            if (key.tick >= tick) {
                if (key.tick == before.tick) return key.pose;
                double t = ease((tick - before.tick) / (double) (key.tick - before.tick));
                return new Pose(before.pose.eyes.lerp(key.pose.eyes, t), Mth.rotLerp((float) t, before.pose.yaw, key.pose.yaw),
                        Mth.lerp((float) t, before.pose.pitch, key.pose.pitch));
            }
            before = key;
        }
        return before.pose;
    }

    /** Whether the picture jumped to where it is on this tick. */
    boolean cuts(int tick) {
        return keys.stream().anyMatch(key -> key.cut && key.tick == tick);
    }

    /** First picture of each shot, from the last one to the first, without those that see much the same as another. */
    List<Pose> shots() {
        List<Pose> shots = new ArrayList<>();
        for (int i = 0; i < keys.size(); i++) {
            Pose pose = keys.get(i).pose;
            if (i == 0 || keys.get(i).cut && shots.stream().noneMatch(pose::sees)) shots.add(0, pose);
        }
        return shots;
    }

    static double ease(double t) {
        double c = Mth.clamp(t, 0, 1);
        return c * c * (3 - 2 * c);
    }

    public List<Cue> cues() {
        return cues;
    }

    List<Glide> glides() {
        return glides;
    }

    public List<ItemStack> items() {
        return hotbar;
    }

    public Hud hud() {
        return hud;
    }

    /** 0 for the one of the player. */
    public int chunks() {
        return chunks;
    }

    public int fov() {
        return fov;
    }

    public int guiScale() {
        return guiScale;
    }

    public boolean isGhost() {
        return ghost;
    }

    public boolean filmsPlayer() {
        return facingPlayer;
    }

    public int length() {
        return length;
    }
}
