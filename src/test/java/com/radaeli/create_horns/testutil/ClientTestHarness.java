package com.radaeli.create_horns.testutil;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.Font;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.TickableSoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.util.RandomSource;
import net.minecraft.world.TickRateManager;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import com.radaeli.create_horns.client.ClientHornManager;
import com.radaeli.create_horns.client.ClientTickBridge;
import com.radaeli.create_horns.client.render.ClientRenderBridge;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Headless client environment mocking {@link Minecraft}, {@link SoundManager}, {@link Camera}, and
 * {@link ClientLevel} for deterministic audio, particle, camera-shake, and animation tests.
 */
public final class ClientTestHarness implements AutoCloseable {
    public record EmittedParticle(ParticleOptions type, Vec3 pos, Vec3 velocity) {}

    private final MockedStatic<Minecraft> minecraftStatic;
    private final Minecraft minecraft;
    private final SoundManager soundManager;
    private final GameRenderer gameRenderer;
    private final Camera camera;
    private final Options options;
    private final ClientPacketListener connection;
    private ClientLevel level;

    private final List<SoundInstance> playedSounds = new ArrayList<>();
    private final List<SoundInstance> stoppedSounds = new ArrayList<>();
    private final Set<SoundInstance> activeSounds = new HashSet<>();
    private final Map<BlockPos, BlockState> blocks = new HashMap<>();
    private final Map<BlockPos, BlockEntity> blockEntities = new HashMap<>();
    private final Map<Integer, Entity> entities = new HashMap<>();
    private final Set<BlockPos> unloaded = new HashSet<>();
    private final List<EmittedParticle> particles = new ArrayList<>();

    private long time;
    private final TickRateManager tickRate = new TickRateManager();
    private Entity listener;
    private Vec3 listenerPos = Vec3.ZERO;
    private Vec3 cameraPos = Vec3.ZERO;
    private FogType cameraFluid = FogType.NONE;
    private boolean paused;
    private boolean failNextPlay;

    public ClientTestHarness() {
        this.minecraft = mock(Minecraft.class);
        this.soundManager = mock(SoundManager.class);
        this.gameRenderer = mock(GameRenderer.class);
        this.camera = mock(Camera.class);
        this.options = mock(Options.class);
        this.connection = mock(ClientPacketListener.class);
        this.level = newClientLevel();

        setField(this.minecraft, net.minecraft.client.Minecraft.class, "gameRenderer", gameRenderer);
        setField(this.minecraft, net.minecraft.client.Minecraft.class, "options", options);
        setField(this.minecraft, net.minecraft.client.Minecraft.class, "font", mock(Font.class));
        this.minecraft.level = level;

        when(minecraft.getSoundManager()).thenReturn(soundManager);
        when(minecraft.getConnection()).thenReturn(connection);
        when(minecraft.isPaused()).thenAnswer(inv -> paused);
        when(minecraft.getCameraEntity()).thenAnswer(inv -> listener);
        this.listener = newListener();
        when(gameRenderer.getMainCamera()).thenReturn(camera);
        when(camera.getPosition()).thenAnswer(inv -> cameraPos);
        when(camera.getFluidInCamera()).thenAnswer(inv -> cameraFluid);

        doAnswer(inv -> {
            SoundInstance instance = inv.getArgument(0);
            playedSounds.add(instance);
            instance.resolve(soundManager);
            if (!failNextPlay) activeSounds.add(instance);
            else failNextPlay = false;
            return null;
        }).when(soundManager).play(any(SoundInstance.class));
        doAnswer(inv -> {
            SoundInstance instance = inv.getArgument(0);
            activeSounds.remove(instance);
            stoppedSounds.add(instance);
            return null;
        }).when(soundManager).stop(any(SoundInstance.class));
        when(soundManager.isActive(any(SoundInstance.class))).thenAnswer(inv -> activeSounds.contains(inv.getArgument(0)));
        WeighedSoundEvents weighed = mock(WeighedSoundEvents.class);
        Sound dummySound = mock(Sound.class);
        when(dummySound.getVolume()).thenReturn(net.minecraft.util.valueproviders.ConstantFloat.of(1.0f));
        when(dummySound.getPitch()).thenReturn(net.minecraft.util.valueproviders.ConstantFloat.of(1.0f));
        when(weighed.getSound(any())).thenReturn(dummySound);
        when(soundManager.getSoundEvent(any())).thenReturn(weighed);

        this.minecraftStatic = Mockito.mockStatic(Minecraft.class);
        this.minecraftStatic.when(Minecraft::getInstance).thenReturn(minecraft);
    }

    private Entity newListener() {
        Entity entity = mock(Entity.class);
        when(entity.getId()).thenReturn(-100);
        when(entity.getX()).thenAnswer(inv -> listenerPos.x);
        when(entity.getY()).thenAnswer(inv -> listenerPos.y);
        when(entity.getZ()).thenAnswer(inv -> listenerPos.z);
        return entity;
    }

    private ClientLevel newClientLevel() {
        ClientLevel cl = mock(ClientLevel.class);
        setField(cl, net.minecraft.world.level.Level.class, "random", RandomSource.create(42L));
        when(cl.getRandom()).thenReturn(RandomSource.create(42L));
        when(cl.getGameTime()).thenAnswer(inv -> time);
        when(cl.isClientSide()).thenReturn(true);
        when(cl.tickRateManager()).thenReturn(tickRate);
        when(cl.isLoaded(any(BlockPos.class))).thenAnswer(inv -> !unloaded.contains(inv.getArgument(0)));
        when(cl.getBlockState(any(BlockPos.class))).thenAnswer(inv ->
                blocks.getOrDefault(inv.getArgument(0), Blocks.AIR.defaultBlockState()));
        when(cl.getBlockEntity(any(BlockPos.class))).thenAnswer(inv -> blockEntities.get(inv.getArgument(0)));
        when(cl.getEntity(anyInt())).thenAnswer(inv -> entities.get(inv.getArgument(0)));
        doAnswer(inv -> {
            particles.add(new EmittedParticle(
                    inv.getArgument(0),
                    new Vec3(inv.getArgument(1), inv.getArgument(2), inv.getArgument(3)),
                    new Vec3(inv.getArgument(4), inv.getArgument(5), inv.getArgument(6))));
            return null;
        }).when(cl).addParticle(any(ParticleOptions.class), anyDouble(), anyDouble(), anyDouble(), anyDouble(), anyDouble(), anyDouble());
        return cl;
    }

    public Minecraft minecraft() { return minecraft; }
    public ClientLevel level() { return level; }
    public SoundManager soundManager() { return soundManager; }
    public List<SoundInstance> playedSounds() { return playedSounds; }
    public List<SoundInstance> stoppedSounds() { return stoppedSounds; }
    public Set<SoundInstance> activeSounds() { return activeSounds; }
    public List<EmittedParticle> particles() { return particles; }

    public void setTime(long time) { this.time = time; }
    public void setCameraPos(Vec3 pos) { this.cameraPos = pos; }
    /** The camera entity, whose tick position is what the Doppler effect follows. */
    public Entity listener() { return listener; }
    public TickRateManager tickRate() { return tickRate; }

    /** Moves the listening entity and the camera, keeping the previous tick position as the game does. */
    public void moveListener(Vec3 pos) {
        listener.xo = listenerPos.x;
        listener.yo = listenerPos.y;
        listener.zo = listenerPos.z;
        listenerPos = pos;
        cameraPos = pos;
    }

    /** Switches the camera to another entity (spectating, respawning). */
    public Entity replaceListener(Vec3 pos) {
        listener = newListener();
        listenerPos = pos;
        moveListener(pos);
        return listener;
    }

    public void setCameraFluid(FogType fluid) { this.cameraFluid = fluid; }
    public void setPaused(boolean paused) { this.paused = paused; }
    public void setFailNextPlay(boolean fail) { this.failNextPlay = fail; }
    public void setLocalPlayer(LocalPlayer player) { minecraft.player = player; }

    public void setBlock(BlockPos pos, BlockState state) {
        if (state.isAir()) blocks.remove(pos.immutable());
        else blocks.put(pos.immutable(), state);
    }

    public void setBlockEntity(BlockPos pos, BlockEntity be) {
        if (be == null) blockEntities.remove(pos.immutable());
        else blockEntities.put(pos.immutable(), be);
    }

    public void setLoaded(BlockPos pos, boolean loaded) {
        if (loaded) unloaded.remove(pos.immutable());
        else unloaded.add(pos.immutable());
    }

    public void registerEntity(int id, Entity entity) {
        entities.put(id, entity);
    }

    public ClientLevel switchLevel() {
        this.level = newClientLevel();
        this.minecraft.level = this.level;
        return this.level;
    }

    public void tickClient() {
        time++;
        for (SoundInstance s : List.copyOf(activeSounds)) {
            if (s instanceof TickableSoundInstance tickable) {
                tickable.tick();
                if (tickable.isStopped()) activeSounds.remove(s);
            }
        }
        ClientTickBridge.tickAll();
        ClientRenderBridge.tickPose();
    }

    public void advance(int ticks) {
        for (int i = 0; i < ticks; i++) tickClient();
    }

    @Override
    public void close() {
        ClientHornManager.clear();
        ClientRenderBridge.clearPose();
        minecraftStatic.close();
    }

    private static void setField(Object target, Class<?> owner, String name, Object value) {
        try {
            var field = owner.getDeclaredField(name);
            field.setAccessible(true);
            field.set(target, value);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
    }
}
