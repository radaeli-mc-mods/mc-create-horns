package com.radaeli.create_horns.client;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import com.radaeli.create_horns.CreateHorns;
import com.radaeli.create_horns.api.AudioMode;
import com.radaeli.create_horns.api.HornDefinition;
import com.radaeli.create_horns.api.HornPhase;
import com.radaeli.create_horns.api.HornRegistry;
import com.radaeli.create_horns.api.HornSource;
import com.radaeli.create_horns.api.PositionResolver;
import com.radaeli.create_horns.api.PositionResolvers;
import com.radaeli.create_horns.client.sound.HornSoundInstance;
import com.radaeli.create_horns.network.HornPositionsPayload;
import com.radaeli.create_horns.network.HornStartPayload;
import com.radaeli.create_horns.network.HornStopPayload;
import com.radaeli.create_horns.registry.HornDefinitions;
import com.radaeli.create_horns.testutil.ClientTestHarness;
import com.radaeli.create_horns.testutil.ConfigTestSupport;
import com.radaeli.create_horns.tuning.HornTuning;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/** Matrix IDs DOP-04..DOP-13 and EST-03: the Doppler effect heard through real voices, and its cost. */
class DopplerIntegrationTest {
    private static final ResourceLocation VEHICLE = CreateHorns.id("test_doppler_vehicle");
    /** 28 blocks per second, Create's default train top speed. */
    private static final double TRAIN = 1.4;

    private ClientTestHarness client;
    /** Vehicle id ({@code entityId}) -> position now and one tick ago. */
    private final Map<Integer, Vec3> now = new HashMap<>();
    private final Map<Integer, Vec3> before = new HashMap<>();
    private int ridden = -1;
    private boolean resolvable = true;
    private int resolverCalls;

    @BeforeEach
    void setup() {
        ConfigTestSupport.loadDefaults();
        client = new ClientTestHarness();
        PositionResolvers.register(VEHICLE, new PositionResolver() {
            @Override public Vec3 resolve(Level l, HornSource s) {
                resolverCalls++;
                return resolvable ? now.get(s.entityId()).add(0, s.pos().getY(), 0) : null;
            }
            @Override public Vec3 previousPosition(Level l, HornSource s) {
                return before.get(s.entityId()).add(0, s.pos().getY(), 0);
            }
            @Override public boolean sharesVehicle(Level l, HornSource s, Entity e) { return s.entityId() == ridden; }
            @Override public boolean syncsPosition() { return true; }
        });
    }

    @AfterEach
    void teardown() {
        client.close();
        ConfigTestSupport.resetAll();
    }

    private void place(int vehicle, Vec3 pos, Vec3 velocity) {
        now.put(vehicle, pos);
        before.put(vehicle, pos.subtract(velocity));
    }

    private void drive(int vehicle, Vec3 velocity) {
        before.put(vehicle, now.get(vehicle));
        now.put(vehicle, now.get(vehicle).add(velocity));
    }

    private static HornSource on(int vehicle, int slot) {
        return HornSource.of(VEHICLE, new BlockPos(0, slot, 0), vehicle, null);
    }

    private void start(HornSource source, HornDefinition def, HornPhase phase, Vec3 pos) {
        ClientHornManager.onStart(new HornStartPayload(source, def.id(), pos, HornTuning.DEFAULT.encode(), 1f, phase, 0, 2000f, 1f, false));
    }

    private SoundInstance lastSound() {
        return client.playedSounds().get(client.playedSounds().size() - 1);
    }

    /** Pitch of the newest clip once this tick's factor reached it. */
    private float pitch() {
        SoundInstance sound = lastSound();
        ((net.minecraft.client.resources.sounds.TickableSoundInstance) sound).tick();
        return sound.getPitch();
    }

    static List<HornDefinition> audibleHorns() {
        return HornRegistry.all().stream().filter(def -> !def.silent()).toList();
    }

    @ParameterizedTest
    @MethodSource("audibleHorns")
    @DisplayName("DOP-04: Every horn sounds higher approaching and lower receding, right from its first moment")
    void dop04HornMoving(HornDefinition def) {
        HornPhase phase = def.audioMode() == AudioMode.ONESHOT ? HornPhase.ONESHOT : HornPhase.SUSTAIN;
        Vec3 velocity = new Vec3(TRAIN, 0, 0);
        place(1, new Vec3(-100, 0, 0), velocity);
        start(on(1, 0), def, phase, now.get(1));
        assertEquals(1.0889f, lastSound().getPitch(), 0.002f);

        ClientHornManager.clear();
        place(1, new Vec3(100, 0, 0), velocity);
        start(on(1, 0), def, phase, now.get(1));
        assertEquals(0.9245f, lastSound().getPitch(), 0.002f);
    }

    @Test
    @DisplayName("DOP-05: A listener riding past a placed horn hears the same effect")
    void dop05ListenerMoving() {
        client.moveListener(new Vec3(-100 - TRAIN, 0, 0));
        client.moveListener(new Vec3(-100, 0, 0));
        start(HornSource.block(BlockPos.ZERO), HornDefinitions.SHIP_FOGHORN, HornPhase.SUSTAIN, Vec3.ZERO);
        assertEquals(1.0816f, lastSound().getPitch(), 0.002f);
        float previous = pitch();
        for (double x = -100 + TRAIN; x < 100; x += TRAIN) {
            client.moveListener(new Vec3(x, 0, 0));
            client.tickClient();
            assertTrue(pitch() <= previous + 1e-4f);
            previous = pitch();
        }
        assertEquals(0.9184f, previous, 0.002f);
        // Stopping settles back on the plain note
        client.advance(40);
        assertEquals(1f, pitch());
    }

    @Test
    @DisplayName("DOP-06: Moving in formation or riding the vehicle is neutral, whatever the per-frame camera does")
    void dop06NoRelativeMotion() {
        Vec3 velocity = new Vec3(TRAIN, 0, 0);
        place(1, new Vec3(0, 0, 0), velocity);
        client.moveListener(new Vec3(-3 - TRAIN, 0, 0));
        client.moveListener(new Vec3(-3, 0, 0));
        start(on(1, 0), HornDefinitions.DIESEL_TRAIN_HORN, HornPhase.SUSTAIN, now.get(1));
        for (int t = 0; t < 60; t++) {
            drive(1, velocity);
            client.moveListener(now.get(1).add(-3, 0, 0));
            client.setCameraPos(now.get(1).add(-3 - TRAIN * ((t * 37 % 100) / 100.0), 0, 0)); // partial-tick camera
            client.tickClient();
            assertEquals(1f, pitch(), 1e-6f);
        }

        // On the same vehicle a spinning part would still shift the pitch, unless the listener rides it
        ridden = 1;
        for (int t = 0; t < 20; t++) {
            drive(1, new Vec3(0, 0, t % 2 == 0 ? 2 : -2));
            client.tickClient();
            assertEquals(1f, pitch(), 1e-6f);
        }
    }

    @Test
    @DisplayName("DOP-07: Teleports, camera switches and re-created vehicles never spike the pitch")
    void dop07Discontinuities() {
        Vec3 velocity = new Vec3(TRAIN, 0, 0);
        place(1, new Vec3(-200, 0, 5), velocity);
        start(on(1, 0), HornDefinitions.AIRSHIP_TYFON, HornPhase.SUSTAIN, now.get(1));
        float previous = pitch();
        for (int t = 0; t < 120; t++) {
            drive(1, velocity);
            if (t == 20) client.moveListener(new Vec3(-900, 40, 300));
            if (t == 40) client.replaceListener(new Vec3(700, 0, 0));
            if (t == 60) now.put(1, new Vec3(-1200, 0, 0));
            if (t == 80) client.moveListener(Vec3.ZERO);
            client.tickClient();
            float current = pitch();
            assertTrue(current > 0.92f && current < 1.09f, "tick " + t + ": " + current);
            assertTrue(Math.abs(current - previous) < 0.08f, "step at tick " + t);
            previous = current;
        }
    }

    @Test
    @DisplayName("DOP-08: Server updates drive the effect while the client cannot resolve the horn, with clean hand-overs")
    void dop08ServerFallback() {
        resolvable = false;
        Vec3 velocity = new Vec3(TRAIN, 0, 0);
        place(1, new Vec3(-400, 0, 0), velocity);
        HornSource src = on(1, 0);
        start(src, HornDefinitions.AIRSHIP_TYFON, HornPhase.SUSTAIN, now.get(1));
        for (int t = 1; t <= 160; t++) {
            drive(1, velocity);
            if (t % 4 == 0 && t < 120) ClientHornManager.onPositions(new HornPositionsPayload(List.of(
                    new HornPositionsPayload.Update(src, now.get(1).add(0.9, 0, 0), velocity))));
            if (t == 60) resolvable = true; // vehicle enters tracking range, 0.9 blocks off the server's idea
            if (t == 100) resolvable = false;
            client.tickClient();
            if (t > 20 && t < 118) assertEquals(1.0889f, pitch(), 0.004f, "tick " + t);
        }
        // Updates ceased: treated as stopped
        assertEquals(1f, pitch(), 1e-3f);
    }

    @Test
    @DisplayName("DOP-09: Pause freezes the factor, tick rate scales it, and config switches it smoothly")
    void dop09PauseRateAndConfig() {
        Vec3 velocity = new Vec3(TRAIN, 0, 0);
        place(1, new Vec3(-900, 0, 0), velocity);
        start(on(1, 0), HornDefinitions.AIRSHIP_TYFON, HornPhase.SUSTAIN, now.get(1));
        client.setPaused(true);
        client.advance(30);
        assertEquals(1.0889f, pitch(), 0.002f);
        client.setPaused(false);

        client.tickRate().setTickRate(40);
        for (int t = 0; t < 30; t++) { drive(1, velocity); client.tickClient(); }
        assertEquals(343f / (343f - 56f), pitch(), 0.002f);
        client.tickRate().setTickRate(20);

        ConfigTestSupport.setClient("sound.dopplerStrength", 2.0);
        for (int t = 0; t < 30; t++) { drive(1, velocity); client.tickClient(); }
        assertEquals(1.0889f * 1.0889f, pitch(), 0.003f);

        ConfigTestSupport.setClient("sound.dopplerEnabled", false);
        float previous = pitch();
        for (int t = 0; t < 40; t++) {
            drive(1, velocity);
            client.tickClient();
            assertTrue(pitch() <= previous && previous - pitch() < 0.08f);
            previous = pitch();
        }
        assertEquals(1f, previous);
    }

    @Test
    @DisplayName("DOP-10: Clip hand-overs follow the audio actually played, so no gap when raised nor cut when lowered")
    void dop10ClipTiming() {
        assertEquals(6, attackTicks(0)); // truck airhorn: 8 ticks minus the 3-tick crossfade, counted from the start
        assertTrue(attackTicks(4.9) < attackTicks(0));
        assertTrue(attackTicks(-4.9) > attackTicks(0));
    }

    /** Ticks until the start clip hands over to the loop with the horn moving at {@code speed} blocks per tick. */
    private int attackTicks(double speed) {
        ClientHornManager.clear();
        Vec3 velocity = new Vec3(speed, 0, 0);
        place(1, new Vec3(-1000, 0, 0), velocity);
        start(on(1, 0), HornDefinitions.TRUCK_AIRHORN, HornPhase.ATTACK, now.get(1));
        for (int t = 1; t < 40; t++) {
            drive(1, velocity);
            client.tickClient();
            if (lastSound().getLocation().getPath().contains("loop")) return t + 1;
        }
        return fail("never reached the loop");
    }

    @Test
    @DisplayName("DOP-11: The same packets sound different to each player: ahead, behind and on board")
    void dop11PerListener() {
        float ahead = heardFrom(new Vec3(300, 0, 0), false);
        float behind = heardFrom(new Vec3(-300, 0, 0), false);
        float aboard = heardFrom(new Vec3(1, 0, 0), true);
        assertEquals(1.0889f, ahead, 0.002f);
        assertEquals(0.9245f, behind, 0.002f);
        assertEquals(1f, aboard);
    }

    private float heardFrom(Vec3 listener, boolean aboard) {
        ClientHornManager.clear();
        ridden = aboard ? 1 : -1;
        client.replaceListener(listener);
        Vec3 velocity = new Vec3(TRAIN, 0, 0);
        place(1, Vec3.ZERO, velocity);
        start(on(1, 0), HornDefinitions.DIESEL_TRAIN_HORN, HornPhase.SUSTAIN, Vec3.ZERO);
        for (int t = 0; t < 40; t++) {
            drive(1, velocity);
            client.tickClient();
        }
        return pitch();
    }

    @Test
    @DisplayName("DOP-12: Handheld horns shift for others but never for whoever holds them")
    void dop12Handheld() {
        Entity holder = mock(Entity.class);
        when(holder.getBbHeight()).thenReturn(1.8f);
        when(holder.position()).thenReturn(new Vec3(-50, 0, 0));
        holder.xo = -50.5;
        client.registerEntity(7, holder);
        start(HornSource.entity(7), HornDefinitions.BIKE_BELL, HornPhase.ONESHOT, holder.position());
        assertTrue(lastSound().getPitch() > 1.02f);

        ClientHornManager.clear();
        client.registerEntity(client.listener().getId(), holder);
        start(HornSource.entity(client.listener().getId()), HornDefinitions.BIKE_BELL, HornPhase.ONESHOT, holder.position());
        assertEquals(1f, lastSound().getPitch());
    }

    @Test
    @DisplayName("DOP-13: Nothing is sampled while no horn sounds, nor for voices without a channel")
    void dop13IdleCostsNothing() {
        clearInvocations(client.minecraft(), client.listener());
        client.advance(200);
        verify(client.minecraft(), never()).getCameraEntity();
        verifyNoInteractions(client.listener());
        assertEquals(0, resolverCalls);

        // Same after horns came and went
        place(1, new Vec3(-50, 0, 0), Vec3.ZERO);
        start(on(1, 0), HornDefinitions.SCOOTER_BEEP, HornPhase.SUSTAIN, now.get(1));
        client.advance(5);
        ClientHornManager.onStop(new HornStopPayload(on(1, 0)));
        client.advance(20);
        clearInvocations(client.minecraft(), client.listener());
        resolverCalls = 0;
        client.advance(200);
        verify(client.minecraft(), never()).getCameraEntity();
        verifyNoInteractions(client.listener());
        assertEquals(0, resolverCalls);
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 10})
    @DisplayName("EST-03: 100 horns starting on one tick, on one or ten vehicles, stay within the channel budget and clean up")
    void est03HundredHorns(int vehicles) {
        List<HornSource> sources = new ArrayList<>();
        for (int v = 0; v < vehicles; v++) place(v, new Vec3(-120 - v * 12, 0, 4 + v), new Vec3(TRAIN, 0, 0));
        for (int i = 0; i < 100; i++) {
            HornSource src = on(i % vehicles, i);
            sources.add(src);
            start(src, HornDefinitions.DIESEL_TRAIN_HORN, HornPhase.ATTACK, now.get(i % vehicles));
        }
        int peak = client.activeSounds().size();
        for (int t = 0; t < 200; t++) {
            for (int v = 0; v < vehicles; v++) drive(v, new Vec3(TRAIN, 0, 0));
            client.moveListener(new Vec3(0, 0, t * 0.2));
            client.tickClient();
            peak = Math.max(peak, client.activeSounds().size());
            for (SoundInstance sound : client.activeSounds()) {
                float p = sound.getPitch();
                assertTrue(p > 0.9f && p < 1.12f, "tick " + t + ": " + p);
            }
        }
        assertTrue(peak <= 48, "channels in use: " + peak);
        assertTrue(client.activeSounds().size() >= 24);
        sources.forEach(s -> ClientHornManager.onStop(new HornStopPayload(s)));
        client.advance(12);
        assertTrue(client.activeSounds().isEmpty());
        for (HornSource s : sources) assertNull(ClientHornManager.stateFor(s));
    }

    @Test
    @DisplayName("EST-03: 100 horns with players spread around, one also moving, each hearing its own side")
    void est03ManyListeners() {
        for (int player = 0; player < 6; player++) {
            boolean ahead = player % 2 == 0;
            ClientHornManager.clear();
            client.replaceListener(new Vec3(ahead ? 600 : -600, 0, player * 5));
            place(1, Vec3.ZERO, new Vec3(TRAIN, 0, 0));
            for (int i = 0; i < 100; i++) start(on(1, i), HornDefinitions.AIRSHIP_TYFON, HornPhase.SUSTAIN, Vec3.ZERO);
            for (int t = 0; t < 40; t++) {
                drive(1, new Vec3(TRAIN, 0, 0));
                client.tickClient();
            }
            assertEquals(24, client.activeSounds().size());
            for (SoundInstance sound : client.activeSounds()) assertEquals(ahead, sound.getPitch() > 1.05f);
        }
    }

    /** Draws a frame. */
    private void frame(float partialTick) {
        ClientHornManager.onCamera(client.minecraft().gameRenderer.getMainCamera(), partialTick);
    }

    @Test
    @DisplayName("DOP-14: A horn riding along stays put beside the camera, frame after frame, ticks in between or not")
    void dop14FrameFollow() {
        Vec3 velocity = new Vec3(TRAIN, 0, 0);
        ridden = 1;
        place(1, new Vec3(0, 0, 3), velocity);
        start(on(1, 0), HornDefinitions.AIRSHIP_TYFON, HornPhase.SUSTAIN, now.get(1));
        HornSoundInstance sound = null;
        double listener = Double.NaN;
        for (int frame = 0; frame < 120; frame++) {
            // six frames a tick, as at 120 fps; the game ticks, then moves the listener to the last camera, then draws
            if (frame % 6 == 0) {
                drive(1, velocity);
                client.tickClient();
                sound = (HornSoundInstance) lastSound();
                sound.tick();
                if (!Double.isNaN(listener)) {
                    assertEquals(listener, sound.getX(), 1e-9, "a tick moves the horn, but not the listener");
                }
            }
            double camera = client.minecraft().gameRenderer.getMainCamera().getPosition().x;
            assertTrue(ClientHornManager.onListener());
            sound.reposition();
            if (frame > 0) {
                listener = camera;
                assertEquals(listener, sound.getX(), 1e-9, "frame " + frame);
            }
            float partialTick = (frame % 6 + 0.5f) / 6;
            client.setCameraPos(before.get(1).add(velocity.scale(partialTick)));
            frame(partialTick);
        }
    }

    @Test
    @DisplayName("DOP-15: A horn standing still is left where it is, and only the player's own camera counts")
    void dop15FrameStill() {
        place(1, new Vec3(5, 0, 0), Vec3.ZERO);
        start(on(1, 0), HornDefinitions.AIRSHIP_TYFON, HornPhase.SUSTAIN, now.get(1));
        client.tickClient();
        HornSoundInstance sound = (HornSoundInstance) lastSound();
        frame(0.5f);
        assertTrue(ClientHornManager.onListener());
        assertNull(sound.reposition());

        drive(1, new Vec3(TRAIN, 0, 0));
        client.tickClient();
        ClientHornManager.onCamera(mock(net.minecraft.client.Camera.class), 1f);
        ClientHornManager.onListener();
        assertNull(sound.reposition(), "a camera of another mod is not the listener");
        frame(1f);
        ClientHornManager.onListener();
        assertNotNull(sound.reposition());
        assertEquals(now.get(1).x, sound.getX(), 1e-9);
    }
}
