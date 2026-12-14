package com.radaeli.create_horns.client.anim;

/**
 * Sum of sines evaluated at continuous time (not stepped per tick), so vibrations above the 20 Hz tick rate
 * stay smooth at any frame rate. Each instance gets a phase offset ({@link #seed}) so neighbouring horns do
 * not vibrate in lockstep.
 */
public final class HarmonicJitter {
    private static final float TAU = (float) (Math.PI * 2);

    private final float[] amplitudes;
    private final float[] frequencies;
    private final float[] phases;
    private float seedPhase;

    /** @param terms triples of {amplitude, frequency Hz, phase rad} */
    public HarmonicJitter(float... terms) {
        if (terms.length % 3 != 0) throw new IllegalArgumentException("terms are (amplitude, hz, phase) triples");
        int n = terms.length / 3;
        amplitudes = new float[n];
        frequencies = new float[n];
        phases = new float[n];
        for (int i = 0; i < n; i++) {
            amplitudes[i] = terms[i * 3];
            frequencies[i] = terms[i * 3 + 1];
            phases[i] = terms[i * 3 + 2];
        }
    }

    /** Desynchronises this instance from others with the same terms. */
    public HarmonicJitter seed(float phase) {
        this.seedPhase = phase;
        return this;
    }

    /** Value at {@code seconds} (unscaled; multiply by an envelope). */
    public float sample(float seconds) {
        float sum = 0;
        for (int i = 0; i < amplitudes.length; i++) {
            sum += amplitudes[i] * (float) Math.sin(TAU * frequencies[i] * seconds + phases[i] + seedPhase * (i + 1));
        }
        return sum;
    }
}
