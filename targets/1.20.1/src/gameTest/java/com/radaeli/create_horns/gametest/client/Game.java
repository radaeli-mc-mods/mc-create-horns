package com.radaeli.create_horns.gametest.client;

import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletionException;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.NativeImage;

import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.GenericDirtMessageScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.config.ConfigTracker;
import net.minecraftforge.fml.config.ModConfig;

import com.radaeli.create_horns.api.HornDefinition;
import com.radaeli.create_horns.api.HornSource;
import com.radaeli.create_horns.client.sound.HornSoundInstance;
import com.radaeli.create_horns.config.HornsClientConfig;
import com.radaeli.create_horns.content.HornBlockEntity;
import com.radaeli.create_horns.registry.ModBlocks;

/** The running game, driven from the thread of the tests. Nothing here may be called from the threads of the game. */
final class Game {
    private static final String WORLD = "client-tests";
    /** Where everything is built: high in the air, so that only the sky is behind it. */
    static final BlockPos ORIGIN = new BlockPos(8, 120, 8);
    private static final int WIDTH = 1280, HEIGHT = 720;
    private static final int RANGE = 10;

    /** Clips the game started since the last {@link #reset()}, on any horn. */
    final List<HornSoundInstance> played = new CopyOnWriteArrayList<>();

    // --- checks ---

    static void that(boolean condition, String problem) {
        if (!condition) throw new AssertionError(problem);
    }

    static void equal(Object expected, Object actual, String what) {
        that(Objects.equals(expected, actual), what + ": expected " + expected + ", got " + actual);
    }

    // --- threads and time ---

    <T> T client(Supplier<T> action) {
        return join(() -> minecraft().submit(action).join());
    }

    void onClient(Runnable action) {
        client(() -> {
            action.run();
            return null;
        });
    }

    <T> T server(Supplier<T> action) {
        MinecraftServer server = minecraft().getSingleplayerServer();
        return join(() -> server.submit(action).join());
    }

    void onServer(Runnable action) {
        server(() -> {
            action.run();
            return null;
        });
    }

    private static <T> T join(Supplier<T> task) {
        try {
            return task.get();
        } catch (CompletionException e) {
            if (e.getCause() instanceof Error error) throw error;
            if (e.getCause() instanceof RuntimeException exception) throw exception;
            throw e;
        }
    }

    /** The loaders make the mod before there is a game. */
    private static Minecraft minecraft() {
        while (Minecraft.getInstance() == null) sleep();
        return Minecraft.getInstance();
    }

    private static void sleep() {
        try {
            Thread.sleep(5);
        } catch (InterruptedException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Waits for something that has to happen on the client. */
    void until(String what, int seconds, BooleanSupplier condition) {
        long end = System.nanoTime() + seconds * 1_000_000_000L;
        while (!client(condition::getAsBoolean)) {
            that(System.nanoTime() < end, "never happened in " + seconds + " s: " + what);
            sleep();
        }
    }

    void until(String what, BooleanSupplier condition) {
        until(what, 20, condition);
    }

    /** Lets the world of the client go on for a while. */
    void ticks(int ticks) {
        long end = client(() -> mc().level.getGameTime()) + ticks;
        until(ticks + " ticks", 20 + ticks, () -> mc().level.getGameTime() >= end);
    }

    /** Waits until this many frames were drawn from beginning to end. */
    void frames(int frames) {
        for (int i = 0; i <= frames; i++) {
            int last = client(() -> mc().getFrameTimer().getLogEnd());
            until("a frame", () -> mc().getFrameTimer().getLogEnd() != last);
        }
    }

    Minecraft mc() {
        return Minecraft.getInstance();
    }

    // --- the world ---

    void createWorld() {
        until("the title screen", 300, () -> mc().screen instanceof TitleScreen && mc().getOverlay() == null);
        onClient(() -> {
            mc().getSoundManager().addListener((sound, event) -> {
                if (sound instanceof HornSoundInstance horn) played.add(horn);
            });
            mc().getWindow().setWindowed(WIDTH, HEIGHT); // Forge opens its own window first
            GameRules rules = new GameRules();
            for (var off : List.of(GameRules.RULE_DAYLIGHT, GameRules.RULE_WEATHER_CYCLE, GameRules.RULE_DOMOBSPAWNING,
                    GameRules.RULE_ANNOUNCE_ADVANCEMENTS)) rules.getRule(off).set(false, null);
            mc().createWorldOpenFlows().createFreshLevel(WORLD,
                    new LevelSettings(WORLD, GameType.CREATIVE, false, Difficulty.PEACEFUL, true, rules, WorldDataConfiguration.DEFAULT),
                    new WorldOptions(1, false, false),
                    registries -> registries.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions());
        });
        entered();
        equal(WIDTH + "x" + HEIGHT, client(() -> mc().getMainRenderTarget().width + "x" + mc().getMainRenderTarget().height), "size of the picture");
        onServer(() -> level().setDayTime(6000));
        until("noon", () -> mc().level.getDayTime() == 6000);
    }

    private void entered() {
        until("the world", 120, () -> mc().level != null && mc().player != null && mc().screen == null && mc().getOverlay() == null);
    }

    /** Saves the world and goes back to the title screen, as the button of the pause menu does. */
    void leaveWorld() {
        onClient(() -> {
            mc().level.disconnect();
            mc().clearLevel(new GenericDirtMessageScreen(Component.literal("Saving")));
            mc().setScreen(new TitleScreen());
        });
    }

    void openWorld() {
        onClient(() -> mc().createWorldOpenFlows().loadLevel(new TitleScreen(), WORLD));
        entered();
    }

    /** Leaves nothing behind for the next scenario. */
    void reset() {
        if (client(() -> mc().level == null)) return;
        onClient(() -> {
            KeyMapping.releaseAll();
            mc().setScreen(null);
            mc().options.hideGui = false;
            mc().options.setCameraType(CameraType.FIRST_PERSON);
        });
        onServer(() -> {
            player().stopRiding();
            for (Entity entity : level().getEntities(player(), new AABB(ORIGIN).inflate(2 * RANGE))) entity.discard();
            BlockPos.betweenClosed(ORIGIN.offset(-RANGE, -RANGE, -RANGE), ORIGIN.offset(RANGE, RANGE, RANGE)).forEach(pos -> {
                if (!level().getBlockState(pos).isAir()) level().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            });
            player().getInventory().clearContent();
            player().getAbilities().flying = true;
            player().onUpdateAbilities();
        });
        stand(Vec3.atCenterOf(ORIGIN), 0, 0);
        until("silence", () -> played.stream().noneMatch(this::playing));
        played.clear();
    }

    void stop() {
        onClient(() -> mc().stop());
    }

    // --- on the server thread ---

    ServerLevel level() {
        return minecraft().getSingleplayerServer().overworld();
    }

    ServerPlayer player() {
        return minecraft().getSingleplayerServer().getPlayerList().getPlayers().get(0);
    }

    // --- building ---

    void set(BlockPos pos, BlockState state) {
        onServer(() -> level().setBlockAndUpdate(pos, state));
        until(state + " at " + pos, () -> mc().level.getBlockState(pos).getBlock() == state.getBlock());
    }

    HornSource horn(HornDefinition horn, BlockPos pos) {
        return horn(ModBlocks.get(horn).defaultBlockState(), pos);
    }

    /** Places a horn, both halves of it, and waits until the client has it. */
    HornSource horn(BlockState state, BlockPos pos) {
        onServer(() -> {
            level().setBlockAndUpdate(pos, state);
            state.getBlock().setPlacedBy(level(), pos, state, null, ItemStack.EMPTY);
        });
        until("a horn at " + pos, () -> mc().level.getBlockEntity(pos) instanceof HornBlockEntity);
        return client(() -> ((HornBlockEntity) mc().level.getBlockEntity(pos)).source());
    }

    void power(BlockPos pos, boolean on) {
        set(pos, (on ? Blocks.REDSTONE_BLOCK : Blocks.AIR).defaultBlockState());
    }

    void hold(InteractionHand hand, ItemStack stack) {
        onServer(() -> player().setItemInHand(hand, stack));
        until("the item in the hand", () -> ItemStack.matches(mc().player.getItemInHand(hand), stack));
    }

    /** Puts the eyes of the player at a place. */
    void stand(Vec3 eyes, float yaw, float pitch) {
        onServer(() -> player().connection.teleport(eyes.x, eyes.y - player().getEyeHeight(), eyes.z, yaw, pitch));
        until("the player at " + eyes, () -> mc().player.getEyePosition().distanceTo(eyes) < 0.1);
        face(yaw, pitch);
    }

    /** The mouse of whoever is at the computer may have turned the player. */
    void face(float yaw, float pitch) {
        onClient(() -> {
            mc().player.setYRot(yaw);
            mc().player.setXRot(pitch);
            mc().player.yRotO = yaw;
            mc().player.xRotO = pitch;
            mc().player.yHeadRot = mc().player.yHeadRotO = yaw;
            mc().player.yBodyRot = mc().player.yBodyRotO = yaw;
        });
    }

    /** Stands the player where they see the middle of a place from the given distance. */
    void look(Vec3 target, Vec3 from) {
        Vec3 to = target.subtract(from);
        stand(from, (float) Math.toDegrees(Math.atan2(-to.x, to.z)), (float) -Math.toDegrees(Math.atan2(to.y, to.horizontalDistance())));
    }

    // --- input ---

    private static InputConstants.Key key(KeyMapping mapping) {
        return InputConstants.getKey(mapping.saveString());
    }

    /** A short press, through the table where the game finds what a key does. */
    void press(KeyMapping mapping) {
        onClient(() -> KeyMapping.click(key(mapping)));
    }

    void hold(KeyMapping mapping, boolean down) {
        onClient(() -> KeyMapping.set(key(mapping), down));
    }

    // --- sound ---

    boolean playing(HornSoundInstance sound) {
        return mc().getSoundManager().isActive(sound);
    }

    /** The clips of a horn, in the order they started: start, loop, end, or oneshot. */
    List<HornSoundInstance> clips(HornDefinition horn) {
        return played.stream().filter(s -> s.getLocation().getPath().contains(horn.name())).toList();
    }

    // --- pictures ---

    /** What the game drew last, which is the whole frame when nothing moves. */
    Frame frame() {
        frames(1);
        return client(() -> {
            mc().getToasts().clear();
            try (NativeImage image = Screenshot.takeScreenshot(mc().getMainRenderTarget())) {
                return new Frame(image.getWidth(), image.getHeight(), image.getPixelsRGBA());
            }
        });
    }

    /** A frame once the chunks are ready and nothing changes any more. */
    Frame still() {
        frames(2);
        until("the chunks", () -> mc().levelRenderer.hasRenderedAllChunks());
        Frame last = frame();
        for (int i = 0; i < 100; i++) {
            Frame next = frame();
            if (next.different(last) == 0) return next;
            last = next;
        }
        throw new AssertionError("the picture never stops changing (" + frame().different(last) + " pixels)");
    }

    void screenshot(File file) {
        try {
            onClient(() -> {
                try (NativeImage image = Screenshot.takeScreenshot(mc().getMainRenderTarget())) {
                    image.writeToFile(file);
                } catch (java.io.IOException e) {
                    throw new java.io.UncheckedIOException(e);
                }
            });
        } catch (RuntimeException e) {
            // the failure itself is what matters
        }
    }

    // --- configuration and what is hidden ---

    /** Changes the client configuration in memory during a test. The watcher of the file would bring old values back. */
    void config(Map<String, ?> values, Runnable test) {
        ForgeConfigSpec spec = HornsClientConfig.SPEC.spec();
        CommentedConfig before = ConfigTracker.INSTANCE.configSets().get(ModConfig.Type.CLIENT).stream()
                .filter(c -> c.getSpec() == spec).findFirst().orElseThrow().getConfigData();
        CommentedConfig changed = CommentedConfig.inMemory();
        values.forEach(changed::set);
        onClient(() -> spec.setConfig(changed));
        try {
            test.run();
        } finally {
            onClient(() -> spec.setConfig(before));
        }
    }

    static Object field(Class<?> owner, Object object, String name) {
        try {
            Field field = owner.getDeclaredField(name);
            field.setAccessible(true);
            return field.get(object);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    static Object call(Object object, String name, Object... arguments) {
        try {
            for (Method method : object.getClass().getDeclaredMethods()) {
                if (!method.getName().equals(name) || method.getParameterCount() != arguments.length) continue;
                method.setAccessible(true);
                return method.invoke(object, arguments);
            }
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
        throw new AssertionError("no " + name + " in " + object.getClass());
    }
}
