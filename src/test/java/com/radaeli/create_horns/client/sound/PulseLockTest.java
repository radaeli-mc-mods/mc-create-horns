package com.radaeli.create_horns.client.sound;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ShortBuffer;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.lwjgl.BufferUtils;
import org.lwjgl.openal.AL;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.AL11;
import org.lwjgl.openal.ALC;
import org.lwjgl.openal.ALC10;
import org.lwjgl.openal.EXTThreadLocalContext;
import org.lwjgl.openal.SOFTLoopback;

import com.mojang.blaze3d.audio.Channel;

import net.minecraft.client.sounds.JOrbisAudioStream;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.sound.PlaySoundSourceEvent;

import com.radaeli.create_horns.api.HornDefinition;
import com.radaeli.create_horns.api.HornNote;
import com.radaeli.create_horns.api.HornRegistry;
import com.radaeli.create_horns.registry.HornDefinitions;
import com.radaeli.create_horns.registry.ModSounds;
import com.radaeli.create_horns.tuning.BlastStyle;
import com.radaeli.create_horns.tuning.HornTuning;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/** Matrix ID CLI-08: clips of a horn with a pulse are crossfaded in step, checked on what OpenAL really mixes. */
class PulseLockTest {
    private static final int RATE = 48000;
    private static final int CLIP_RATE = 44100;
    private static final int TICK = RATE / 20;
    private static final int FADE_TICKS = 3;
    private static final double PULSE = 82;
    private static final double PERIOD = RATE / PULSE;

    private long device;
    private long context;

    @BeforeEach
    void openLoopback() {
        device = SOFTLoopback.alcLoopbackOpenDeviceSOFT((java.nio.ByteBuffer) null);
        assertNotEquals(0, device, "loopback device");
        context = ALC10.alcCreateContext(device, new int[] {ALC10.ALC_FREQUENCY, RATE,
                SOFTLoopback.ALC_FORMAT_CHANNELS_SOFT, SOFTLoopback.ALC_MONO_SOFT,
                SOFTLoopback.ALC_FORMAT_TYPE_SOFT, SOFTLoopback.ALC_FLOAT_SOFT, 0});
        assertNotEquals(0, context, "loopback context");
        EXTThreadLocalContext.alcSetThreadContext(context);
        AL.setCurrentThread(AL.createCapabilities(ALC.createCapabilities(device)));
    }

    @AfterEach
    void close() {
        AL.setCurrentThread(null);
        EXTThreadLocalContext.alcSetThreadContext(0);
        ALC10.alcDestroyContext(context);
        ALC10.alcCloseDevice(device);
    }

    @Test
    @DisplayName("CLI-08: the point of the pulse is counted back from the end of the clip")
    void offsetInPulse() {
        assertEquals(0, PulseLock.offsetInPulse(0, 400, 100));
        assertEquals(30, PulseLock.offsetInPulse(130, 400, 100));
        assertEquals(80, PulseLock.offsetInPulse(130, 450, 100));
        assertEquals(0, PulseLock.offsetInPulse(450, 450, 100));
    }

    @Test
    @DisplayName("CLI-08: loop to end keeps its level wherever the horn is let go")
    void loopToEnd() {
        assertSteady(siren(4 * 82, 0), true);
    }

    @Test
    @DisplayName("CLI-08: start to loop keeps its level, though the start clip begins anywhere in a pulse")
    void startToLoop() {
        assertSteady(siren(82, 217), false);
    }

    static List<HornDefinition> hornsWithPulse() {
        return HornRegistry.all().stream().filter(def -> def.pulse() > 0).toList();
    }

    @ParameterizedTest
    @MethodSource("hornsWithPulse")
    @DisplayName("CLI-08: shipped clips enter the loop and leave it without a jump, on every note")
    void shippedClips(HornDefinition def) throws IOException {
        short[] start = clip(def, "start");
        short[] loop = clip(def, "loop");
        short[] end = clip(def, "end");
        double beats = loop.length * def.pulse() / CLIP_RATE;
        assertEquals(Math.rint(beats), beats, 0.01, "whole beats in the loop");
        // The game rounds the hand-over to ticks on each note, so the start clip has to run on for a tick or two.
        assertEquals(def.startTicks() + 1.6, start.length * 20.0 / CLIP_RATE, 0.6, "start ticks");
        assertEquals(def.endTicks(), end.length * 20.0 / CLIP_RATE, 0.5, "end ticks");
        Random random = new Random(3);
        for (HornNote note : def.notes()) {
            float pitch = note.pitch();
            int handOff = (Math.round(def.startTicks() / pitch) - FADE_TICKS) * TICK;
            double[] level = crossfade(start, false, loop, true, handOff, pitch, def.pulse());
            assertTrue(level[1] - level[0] < 2.5, def.name() + " start to loop on " + note + ": " + level[0] + " to " + level[1]);
            for (int i = 0; i < 12; i++) {
                level = crossfade(loop, true, end, false, RATE / 4 + random.nextInt(4 * RATE), pitch, def.pulse());
                assertTrue(level[1] < 1.5, def.name() + " swells on release: " + level[1]);
                // the siren holds its level through the fade; the whistles are cut off
                if (def.minSustainTicks() < def.endTicks() / 2) assertTrue(level[0] > -2.5, def.name() + " drops on release: " + level[0]);
            }
        }
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 5, 12, 19, 24})
    @DisplayName("CLI-08: every note of the tunable siren has its own pulse, and stays in step at any air pressure")
    void tunableClips(int note) throws IOException {
        HornDefinition def = HornRegistry.commandOnly().stream().filter(d -> d.base() == HornDefinitions.JERICHO_SIREN).findFirst().orElseThrow();
        String path = "/assets/create_horns_synth/sounds/jericho_siren/" + note + "_";
        // generated, not committed: see tools/audio/synth/README.md
        assumeTrue(HornDefinition.class.getResource(path + "loop.ogg") != null, "clips of the tunable horns were not generated");
        short[] start = clip(path + "start.ogg");
        short[] loop = clip(path + "loop.ogg");
        short[] end = clip(path + "end.ogg");
        double pulse = def.pulse() * HornTuning.pitch(note);
        assertEquals(loop.length * pulse / CLIP_RATE, Math.rint(loop.length * pulse / CLIP_RATE), 0.5);
        Random random = new Random(3);
        for (float bend : new float[] {1, BlastStyle.EXPRESSIVE.bend(0.1f)}) {
            double[] level = crossfade(start, false, loop, true, (int) (Math.ceil((def.startTicks() - FADE_TICKS) / bend) * TICK), bend, pulse);
            assertTrue(level[1] < 2 && level[0] > -2, "start to loop: " + level[0] + " to " + level[1]);
            for (int i = 0; i < 12; i++) {
                level = crossfade(loop, true, end, false, RATE / 4 + random.nextInt(4 * RATE), bend, pulse);
                assertTrue(level[1] < 2 && level[0] > -2.5, "loop to end: " + level[0] + " to " + level[1]);
            }
        }
    }

    @Test
    @DisplayName("CLI-08: the sound engine's play event lines up two real channels of a horn, and leaves other horns alone")
    void playEventReachesTheChannels() throws ReflectiveOperationException {
        for (boolean follows : new boolean[] {true, false}) {
            int playing = source(siren(4 * 82, 0), true, RATE);
            int next = source(siren(82, 0), false, RATE);
            var loop = clip();
            var end = clip();
            if (follows) end.follow(loop, PULSE);
            AL10.alSourcePlay(playing);
            PulseLock.onPlay(new PlaySoundSourceEvent(null, loop, channel(playing)));
            render(20001);
            int offset = AL10.alGetSourcei(playing, AL11.AL_SAMPLE_OFFSET);
            AL10.alSourcePlay(next);
            PulseLock.onPlay(new PlaySoundSourceEvent(null, end, channel(next)));
            int expected = follows ? PulseLock.offsetInPulse(offset, 4 * RATE, PERIOD) : 0;
            assertEquals(expected, AL10.alGetSourcei(next, AL11.AL_SAMPLE_OFFSET), 1);
            assertTrue(!follows || expected > 0);
        }
    }

    private static HornSoundInstance clip() {
        HornSoundInstance.GainSource owner = new HornSoundInstance.GainSource() {
            @Override
            public float gain() {
                return 1;
            }

            @Override
            public Vec3 position() {
                return Vec3.ZERO;
            }
        };
        return new HornSoundInstance(ModSounds.get(HornDefinitions.JERICHO_SIREN, "loop"), SoundSource.BLOCKS, owner, 1, true);
    }

    private static Channel channel(int source) throws ReflectiveOperationException {
        var constructor = Channel.class.getDeclaredConstructor(int.class);
        constructor.setAccessible(true);
        return constructor.newInstance(source);
    }

    /** Lowest and highest level in dB during the crossfade, against the 200 ms before it. */
    private double[] crossfade(short[] first, boolean firstLoops, short[] second, boolean secondLoops, int wait, float pitch, double pulse) {
        int playing = source(first, firstLoops, CLIP_RATE);
        int next = source(second, secondLoops, CLIP_RATE);
        AL10.alSourcef(playing, AL10.AL_PITCH, pitch);
        AL10.alSourcef(next, AL10.AL_PITCH, pitch);
        AL10.alSourcePlay(playing);
        float[] before = render(wait);
        int steady = RATE / 5;
        double reference = level(before, wait - steady, steady);
        float[] fade = fade(playing, next, pulse);
        int window = (int) Math.round(Math.ceil(pulse * 0.02) * RATE / (pulse * pitch)); // whole beats, at least 20 ms
        double low = Double.MAX_VALUE;
        double high = -Double.MAX_VALUE;
        for (int at = 0; at + window <= FADE_TICKS * TICK; at += window / 8) {
            double now = level(fade, at, window) - reference;
            low = Math.min(low, now);
            high = Math.max(high, now);
        }
        return new double[] {low, high};
    }

    private static short[] clip(HornDefinition def, String part) throws IOException {
        return clip("/assets/create_horns/sounds/horns/" + def.name() + "/" + part + ".ogg");
    }

    private static short[] clip(String path) throws IOException {
        try (InputStream in = HornDefinition.class.getResourceAsStream(path); var stream = new JOrbisAudioStream(in)) {
            assertEquals(CLIP_RATE, (int) stream.getFormat().getSampleRate());
            ShortBuffer data = stream.readAll().asShortBuffer();
            short[] clip = new short[data.remaining()];
            data.get(clip);
            return clip;
        }
    }

    private void assertSteady(short[] first, boolean looping) {
        Random random = new Random(7);
        double worstLocked = 0;
        double worstFree = 0;
        for (int i = 0; i < 24; i++) {
            int wait = RATE / 4 + random.nextInt(RATE / 4);
            worstLocked = Math.max(worstLocked, swing(first, looping, wait, true));
            worstFree = Math.max(worstFree, swing(first, looping, wait, false));
        }
        assertTrue(worstLocked < 0.5, "level moved by " + worstLocked + " dB");
        assertTrue(worstFree > 3, "the same crossfade without the lock must fail, but moved by only " + worstFree + " dB");
    }

    /** Largest change of level, in dB, while {@code first} is crossfaded into a steady end clip. */
    private double swing(short[] first, boolean looping, int wait, boolean lock) {
        int playing = source(first, looping, RATE);
        int next = source(siren(82, 0), false, RATE);
        AL10.alSourcePlay(playing);
        float[] before = render(wait);
        float[] fade = fade(playing, next, lock ? PULSE : 0);
        int window = (int) Math.round(2 * PERIOD);
        double steady = level(before, before.length - window, window);
        double worst = 0;
        for (int at = 0; at + window <= fade.length; at += window / 8) {
            worst = Math.max(worst, Math.abs(level(fade, at, window) - steady));
        }
        return worst;
    }

    /** The game's 3-tick crossfade; in step unless {@code pulse} is 0. */
    private float[] fade(int playing, int next, double pulse) {
        AL10.alSourcef(next, AL10.AL_GAIN, 0);
        AL10.alSourcePlay(next);
        assertEquals(pulse > 0, PulseLock.align(playing, next, pulse));
        float[] fade = new float[(FADE_TICKS + 1) * TICK];
        for (int tick = 0; tick <= FADE_TICKS; tick++) {
            AL10.alSourcef(playing, AL10.AL_GAIN, 1 - tick / (float) FADE_TICKS);
            AL10.alSourcef(next, AL10.AL_GAIN, tick / (float) FADE_TICKS);
            System.arraycopy(render(TICK), 0, fade, tick * TICK, TICK);
        }
        assertEquals(AL10.AL_NO_ERROR, AL10.alGetError());
        for (int source : new int[] {playing, next}) {
            int buffer = AL10.alGetSourcei(source, AL10.AL_BUFFER);
            AL10.alDeleteSources(source);
            AL10.alDeleteBuffers(buffer);
        }
        return fade;
    }

    /** Whole pulses with the tone at five times their rate, after {@code lead} samples that belong to a pulse before. */
    private static short[] siren(int pulses, int lead) {
        int length = lead + (int) Math.round(pulses * PERIOD);
        short[] clip = new short[length];
        for (int i = 0; i < length; i++) {
            double turn = 2 * Math.PI * (i - lead) / PERIOD;
            clip[i] = (short) (6000 * (Math.sin(5 * turn) + 0.5 * Math.sin(10 * turn) + 0.3 * Math.sin(3 * turn) + 0.2 * Math.sin(20 * turn)));
        }
        return clip;
    }

    private static int source(short[] clip, boolean looping, int rate) {
        ShortBuffer data = BufferUtils.createShortBuffer(clip.length).put(clip).flip();
        int buffer = AL10.alGenBuffers();
        AL10.alBufferData(buffer, AL10.AL_FORMAT_MONO16, data, rate);
        int source = AL10.alGenSources();
        AL10.alSourcei(source, AL10.AL_BUFFER, buffer);
        AL10.alSourcei(source, AL10.AL_LOOPING, looping ? AL10.AL_TRUE : AL10.AL_FALSE);
        return source;
    }

    private float[] render(int samples) {
        float[] out = new float[samples];
        SOFTLoopback.alcRenderSamplesSOFT(device, out, samples);
        return out;
    }

    private static double level(float[] x, int from, int count) {
        double sum = 0;
        for (int i = from; i < from + count; i++) sum += x[i] * x[i];
        return 10 * Math.log10(sum / count + 1e-12);
    }
}
