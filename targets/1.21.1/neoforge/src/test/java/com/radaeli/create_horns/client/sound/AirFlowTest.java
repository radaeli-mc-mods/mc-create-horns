package com.radaeli.create_horns.client.sound;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ShortBuffer;
import java.util.Arrays;
import java.util.stream.IntStream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import net.minecraft.client.sounds.JOrbisAudioStream;

import com.radaeli.create_horns.api.HornDefinition;
import com.radaeli.create_horns.tuning.HornTuning;

import static org.junit.jupiter.api.Assertions.*;

/** Matrix ID SOM-08: the shipped clips of the blown horns are full of air (tools/audio/synth/README.md, "Full of air"). */
class AirFlowTest {
    private static final int SIZE = 1 << 16;
    private static final double RATE = 44100;
    private static final double HISS_HZ = 1400;
    /** The Multi-Tone Steam Whistle, which is the reference, has at least -11.2 dB of air and -14.9 dB of hiss. */
    private static final double LEAST_AIR_DB = -13;
    private static final double LEAST_HISS_DB = -16;

    @ParameterizedTest
    @ValueSource(strings = {"steam_chime_whistle", "ocean_liner_whistle", "british_whistle", "truck_airhorn", "diesel_train_horn"})
    @DisplayName("SOM-08: steam, compressed air and whistle horns have air between their tones, on every note")
    void blownHornsAreFullOfAir(String horn) throws IOException {
        for (int note = 0; note <= HornTuning.MAX_NOTE; note++) {
            double[] air = airDb(loop(horn, note));
            assertTrue(air[0] > LEAST_AIR_DB, horn + " note " + note + ": air at " + air[0] + " dB against the tones");
            assertTrue(air[1] > LEAST_HISS_DB, horn + " note " + note + ": hiss at " + air[1] + " dB against the tones");
        }
    }

    /** What lies between the tones, against the tones, as loud as each frequency is heard: all of it, and above HISS_HZ. */
    private static double[] airDb(short[] clip) {
        assertTrue(clip.length >= SIZE, "loop too short to measure");
        double[] re = new double[SIZE];
        double[] im = new double[SIZE];
        for (int i = 0; i < SIZE; i++) re[i] = clip[i] * (0.5 - 0.5 * Math.cos(2 * Math.PI * i / SIZE));
        fft(re, im);
        double[] power = IntStream.range(0, SIZE / 2)
                .mapToDouble(i -> (re[i] * re[i] + im[i] * im[i]) * audible(i * RATE / SIZE)).toArray();
        double all = 0;
        double air = 0;
        double hiss = 0;
        for (double hz = 60; hz < 16000; hz *= Math.pow(2, 1 / 12.0)) {
            double[] band = Arrays.copyOfRange(power, bin(hz), bin(hz * Math.pow(2, 1 / 12.0)));
            if (band.length == 0) continue;
            all += Arrays.stream(band).sum();
            Arrays.sort(band); // a tone fills few of the bins, so the middle one is air; noise has a mean of median / ln 2
            double between = band[band.length / 2] / Math.log(2) * band.length;
            air += between;
            if (hz >= HISS_HZ) hiss += between;
        }
        return new double[] {10 * Math.log10(air / (all - air)), 10 * Math.log10(hiss / (all - air))};
    }

    private static int bin(double hz) {
        return (int) Math.ceil(hz * SIZE / RATE);
    }

    /** Power of the A weighting. */
    private static double audible(double hz) {
        double f = hz * hz;
        double gain = 12194.0 * 12194 * f * f
                / ((f + 20.6 * 20.6) * Math.sqrt((f + 107.7 * 107.7) * (f + 737.9 * 737.9)) * (f + 12194.0 * 12194));
        return gain * gain;
    }

    private static void fft(double[] re, double[] im) {
        int n = re.length;
        for (int i = 0; i < n; i++) {
            int j = Integer.reverse(i) >>> (Integer.numberOfLeadingZeros(n) + 1);
            if (i < j) {
                double swap = re[i];
                re[i] = re[j];
                re[j] = swap;
            }
        }
        for (int half = 1; half < n; half *= 2) {
            for (int k = 0; k < half; k++) {
                double cos = Math.cos(-Math.PI * k / half);
                double sin = Math.sin(-Math.PI * k / half);
                for (int a = k; a < n; a += 2 * half) {
                    int b = a + half;
                    double r = re[b] * cos - im[b] * sin;
                    double q = re[b] * sin + im[b] * cos;
                    re[b] = re[a] - r;
                    im[b] = im[a] - q;
                    re[a] += r;
                    im[a] += q;
                }
            }
        }
    }

    private static short[] loop(String horn, int note) throws IOException {
        String path = "/assets/create_horns/sounds/horns/" + horn + "/" + note + "_loop.ogg";
        try (InputStream in = HornDefinition.class.getResourceAsStream(path); var stream = new JOrbisAudioStream(in)) {
            ShortBuffer data = stream.readAll().asShortBuffer();
            short[] clip = new short[data.remaining()];
            data.get(clip);
            return clip;
        }
    }
}
