package com.radaeli.create_horns.client.anim;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ShortBuffer;
import java.util.ArrayList;
import java.util.List;

import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import net.minecraft.client.sounds.JOrbisAudioStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

import com.radaeli.create_horns.api.HornClientState;
import com.radaeli.create_horns.api.HornDefinition;
import com.radaeli.create_horns.api.HornPhase;
import com.radaeli.create_horns.api.HornRegistry;
import com.radaeli.create_horns.api.HornSource;
import com.radaeli.create_horns.client.ClientHornManager;
import com.radaeli.create_horns.content.HornBlock;
import com.radaeli.create_horns.content.HornBlockEntity;
import com.radaeli.create_horns.network.HornPhasePayload;
import com.radaeli.create_horns.network.HornStartPayload;
import com.radaeli.create_horns.registry.HornDefinitions;
import com.radaeli.create_horns.registry.ModBlocks;
import com.radaeli.create_horns.testutil.ClientTestHarness;
import com.radaeli.create_horns.testutil.ConfigTestSupport;
import com.radaeli.create_horns.tuning.BlastStyle;
import com.radaeli.create_horns.tuning.HornTuning;
import com.radaeli.create_horns.tuning.HornTuning.Mood;

import static org.junit.jupiter.api.Assertions.*;

/** Matrix ID VIS-09: the propeller of the Jericho Siren turns as fast as the siren sounds. */
class JerichoSirenAnimatorTest {
    private static final BlockPos POS = new BlockPos(2, 64, 2);
    private static final float RPM = 360 / 60f / 20; // degrees per tick
    private static final double FASTEST = 256 * RPM + 0.01;
    private static final double TONE_HZ = 410;

    private ClientTestHarness client;

    @BeforeEach
    void setup() {
        ConfigTestSupport.loadDefaults();
        client = new ClientTestHarness();
    }

    @AfterEach
    void teardown() {
        client.close();
        HornAnimationCache.clear();
        ConfigTestSupport.resetAll();
    }

    // --- the speed curves are the pitch of the shipped clips ---

    private static short[] clip(String part) throws IOException {
        String path = "/assets/create_horns/sounds/horns/jericho_siren/" + part + ".ogg";
        try (InputStream in = HornDefinition.class.getResourceAsStream(path); var stream = new JOrbisAudioStream(in)) {
            assertEquals(44100, (int) stream.getFormat().getSampleRate());
            ShortBuffer data = stream.readAll().asShortBuffer();
            short[] clip = new short[data.remaining()];
            data.get(clip);
            return clip;
        }
    }

    /** Strongest tone and its first overtones around a moment of the clip. */
    private static double pitchAt(short[] clip, double seconds) {
        int size = 44100 / 8, from = (int) (seconds * 44100) - size / 2;
        double best = 0, found = 0;
        for (double hz = 200; hz <= 430; hz += 1) {
            double power = 0;
            for (int harmonic = 1; harmonic <= 3; harmonic++) {
                double re = 0, im = 0, turn = 2 * Math.PI * hz * harmonic / 44100;
                for (int i = 0; i < size; i++) {
                    double x = clip[from + i] * (0.5 - 0.5 * Math.cos(2 * Math.PI * i / size));
                    re += x * Math.cos(turn * i);
                    im += x * Math.sin(turn * i);
                }
                power += re * re + im * im;
            }
            if (power > best) {
                best = power;
                found = hz;
            }
        }
        return found;
    }

    @Test
    @DisplayName("VIS-09: the speed of the rotor is the pitch measured in the start and end clips")
    void speedIsThePitchOfTheClips() throws IOException {
        short[] start = clip("start"), end = clip("end");
        double silent = 0.5; // the start glides in from an octave below
        for (double t : new double[] {0.45, 0.75, 1.05, 1.35, 1.7, 1.9}) {
            assertEquals((pitchAt(start, t) / TONE_HZ - silent) / (1 - silent), JerichoSirenAnimator.SPIN_UP.speed((float) t), 0.03, "start at " + t);
        }
        silent = Math.pow(2, -930 / 1200.0);
        for (double t : new double[] {0.1, 0.4, 0.8, 1.2, 1.6, 2.0}) {
            assertEquals((pitchAt(end, t) / TONE_HZ - silent) / (1 - silent), JerichoSirenAnimator.SPIN_DOWN.speed((float) t), 0.03, "end at " + t);
        }
        assertEquals(0, JerichoSirenAnimator.SPIN_UP.speed(0));
        assertEquals(0, JerichoSirenAnimator.SPIN_DOWN.speed(end.length / 44100f), 1e-6);
    }

    // --- the propeller follows them ---

    private static EnvelopeProgress env(HornPhase phase, int ticks, float rate, float pressure) {
        var env = new EnvelopeProgress();
        env.phase = phase;
        env.phaseStart = phase.ordinal() + 1;
        env.clipSeconds = phase == HornPhase.IDLE ? 0 : ticks / 20f * rate;
        env.pressure = pressure;
        return env;
    }

    /** Clockwise angle of the picture, 0..360. */
    private static double angle(Matrix4f pose) {
        var tip = pose.transformDirection(new Vector3f(0, 1, 0));
        return (Math.toDegrees(Math.atan2(tip.x, tip.y)) + 360) % 360;
    }

    private static double angle(HornAnimator animator, float partial) {
        return angle(animator.pose(new EnvelopeProgress(), partial)[JerichoSirenAnimator.PROPELLER]);
    }

    /** Degrees turned in the tick, after checking that the picture carries on from the tick before. */
    private static double turn(HornAnimator animator, EnvelopeProgress env, double[] last) {
        animator.tick(env);
        double jump = Math.abs(angle(animator, 0) - last[0]);
        assertEquals(0, Math.min(jump, 360 - jump), 0.01, "The picture jumps between ticks");
        double now = angle(animator, 1), step = (now - last[0] + 360) % 360;
        last[0] = now;
        return step > 359.9 ? 0 : step;
    }

    @ParameterizedTest
    @CsvSource({"1, 1", "1, 0.84", "1, 1.19", "0.5333, 1", "0.2, 0.9", "0.0667, 0.89"})
    @DisplayName("VIS-09: 256 RPM times the pressure at the peak, on the curve of the sound on both sides, and still when it ends")
    void followsTheSound(float pressure, float rate) {
        double top = 256 * RPM * pressure;
        double most = 0;
        for (int sustain = 0; sustain < 12; sustain++) {
            var animator = new JerichoSirenAnimator();
            double[] last = {0};
            double before = 0;
            int attack = Math.round(37 / rate);
            for (int tick = 0; tick < attack + 6 + sustain; tick++) {
                boolean rising = tick < attack;
                double step = turn(animator, rising ? env(HornPhase.ATTACK, tick, rate, pressure) : env(HornPhase.SUSTAIN, tick - attack, rate, pressure), last);
                if (rising) assertEquals(top * JerichoSirenAnimator.SPIN_UP.speed((tick + 0.5f) / 20 * rate), step, top * 0.05, "Spin-up");
                assertTrue(step >= before - 0.01 && step - before < 5, "Jolt: " + before + " -> " + step);
                before = step;
                most = Math.max(most, step);
            }
            assertEquals(top, before, top * 0.01, "Peak");
            int ticks = Math.round(55 / rate);
            for (int tick = 0; tick < ticks; tick++) {
                double step = turn(animator, env(HornPhase.RELEASE, tick, rate, pressure), last);
                assertEquals(top * JerichoSirenAnimator.SPIN_DOWN.speed((tick + 0.5f) / 20 * rate), step, 18 * RPM, "Spin-down"); // room to end on a half turn
                assertTrue(Math.abs(step - before) < 5, "Jolt: " + before + " -> " + step);
                before = step;
            }
            assertTrue(animator.isAtRest(), "Turns on after the sound");
            assertEquals(0, last[0] % 180, 0.01, "Stops off the outline");
        }
        assertTrue(most <= top * 1.01, "Too fast: " + most);
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 3, 11, 24, 37, 61})
    @DisplayName("VIS-09: a cut-off, a quick tap and a new blast never turn it back, and the pixels stay where they stopped")
    void stopsAndStaysPut(int ticks) {
        for (HornPhase next : new HornPhase[] {HornPhase.IDLE, HornPhase.RELEASE, HornPhase.ATTACK}) {
            var animator = new JerichoSirenAnimator();
            assertTrue(animator.isAtRest());
            double[] last = {0};
            for (int tick = 0; tick < ticks; tick++) {
                assertTrue(turn(animator, env(tick < 37 ? HornPhase.ATTACK : HornPhase.SUSTAIN, tick, 1, 1), last) <= FASTEST);
                assertFalse(animator.isAtRest());
            }
            if (next == HornPhase.ATTACK) {
                for (int tick = 0; tick < 6; tick++) turn(animator, env(HornPhase.RELEASE, tick, 1, 1), last);
                for (int tick = 0; tick < 37; tick++) {
                    var env = env(HornPhase.ATTACK, tick, 1, 1);
                    env.phaseStart = 99;
                    assertTrue(turn(animator, env, last) <= FASTEST);
                }
            }
            int settled = 0;
            for (int tick = 0; tick < 70; tick++) {
                assertTrue(turn(animator, next == HornPhase.RELEASE && tick < 55 ? env(next, tick, 1, 1) : env(HornPhase.IDLE, tick, 1, 1), last) <= FASTEST);
                if (!animator.isAtRest()) settled = tick + 1;
            }
            assertTrue(settled < (next == HornPhase.RELEASE ? 55 : 30), "Settled after " + settled);
            assertEquals(0, last[0] % 180, 0.01, "Stops off the outline");
        }
    }

    // --- through the client ---

    private record Spun(double rpm, boolean stopped) {}

    /** Holds a horn with a redstone strength, lets go, and samples it the way the renderers do. */
    private Spun spin(HornDefinition def, int note, float pitch, int signal) {
        ClientHornManager.clear();
        var block = ModBlocks.get(def).defaultBlockState().setValue(HornBlock.FACING, Direction.NORTH);
        var horn = new HornBlockEntity(POS, block);
        client.setBlock(POS, block);
        horn.setLevel(client.level());
        client.setBlockEntity(POS, horn);
        client.setCameraPos(POS.getCenter());
        HornClientState state = horn.hornClientState();
        state.setSignal(signal);
        HornSource source = HornSource.block(POS);
        var pose = new Matrix4f[] {new Matrix4f()};
        var entry = HornAnimationCache.get(state, def);
        var resting = block.getShape(client.level(), POS);
        ClientHornManager.onStart(new HornStartPayload(source, def.id(), POS.getCenter(), note, pitch, HornPhase.ATTACK, 0, def.maxDistance(), 1f, false));
        double last = 0;
        List<Double> steps = new ArrayList<>();
        for (int tick = 0; tick < 170; tick++) {
            if (tick == 80) {
                state.setSignal(0);
                ClientHornManager.onPhase(new HornPhasePayload(source, HornPhase.RELEASE));
            }
            client.tickClient();
            entry.sample(state, client.level().getGameTime(), 1, pose);
            double now = angle(pose[0]);
            steps.add((now - last + 360) % 360);
            last = now;
            // the outline drops the blades for as long as they turn, and no longer
            assertEquals(state.moving(), block.getShape(client.level(), POS).max(Direction.Axis.Y) < 0.8, "Outline at tick " + tick);
            if (tick == 60) assertTrue(state.moving());
        }
        assertEquals(resting, block.getShape(client.level(), POS));
        return new Spun(steps.get(75) / RPM, !state.moving());
    }

    @Test
    @DisplayName("VIS-09: always 256 RPM, on every note and style, but in proportion to the redstone in Expressive")
    void redstoneSetsTheSpeedOnlyInExpressive() {
        for (var note : HornDefinitions.JERICHO_SIREN.notes()) {
            var spun = spin(HornDefinitions.JERICHO_SIREN, HornDefinitions.JERICHO_SIREN.notes().indexOf(note), note.pitch(), 0);
            assertEquals(256, spun.rpm(), 1, note.key());
            assertTrue(spun.stopped());
        }
        HornDefinition tunable = HornRegistry.commandOnly().stream().filter(d -> d.base() == HornDefinitions.JERICHO_SIREN).findFirst().orElseThrow();
        for (int signal : new int[] {1, 4, 8, 15}) {
            for (BlastStyle style : new BlastStyle[] {BlastStyle.NORMAL, BlastStyle.EXPRESSIVE}) {
                int note = HornTuning.withSignal(new HornTuning(Mood.HAPPY, 12, style).encode(), signal);
                var spun = spin(tunable, note, 1f, signal);
                assertEquals(style == BlastStyle.EXPRESSIVE ? 256 * signal / 15.0 : 256, spun.rpm(), 1, style + " at " + signal);
                assertTrue(spun.stopped());
            }
        }
    }
}
