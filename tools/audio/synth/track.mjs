// Follows single partials through a recording.
import {SR, toDb, spectrum, slice} from './dsp.mjs';
import {partialRatio} from './synth.mjs';

export const HOP = 0.01;

/** Amplitude of x around `freq` every 10 ms: shift the partial to 0 Hz, then average with a Hann window. */
export function partialAmplitude(x, freq, windowSeconds) {
  const len = Math.round(windowSeconds * SR);
  const hop = Math.round(HOP * SR);
  const cos = new Float64Array(x.length);
  const sin = new Float64Array(x.length);
  for (let i = 0; i < x.length; i++) {
    const p = 2 * Math.PI * freq * i / SR;
    cos[i] = x[i] * Math.cos(p);
    sin[i] = -x[i] * Math.sin(p);
  }
  const win = Float64Array.from({length: len}, (_, i) => 0.5 - 0.5 * Math.cos(2 * Math.PI * (i + 0.5) / len));
  const windowSum = win.reduce((a, v) => a + v, 0);
  const out = [];
  for (let k = 0; k * hop < x.length; k++) {
    const first = k * hop - (len >> 1);
    let a = 0;
    let b = 0;
    for (let j = Math.max(0, -first); j < len && first + j < x.length; j++) {
      a += cos[first + j] * win[j];
      b += sin[first + j] * win[j];
    }
    out.push(2 * Math.hypot(a, b) / windowSum);
  }
  return out;
}

export function meanAndDeviation(values) {
  const mean = values.reduce((a, v) => a + v, 0) / values.length;
  return [mean, Math.sqrt(values.reduce((a, v) => a + (v - mean) ** 2, 0) / values.length)];
}

/** Per voice, per harmonic: [mean level in dBFS, amplitude deviation / mean] over the steady part. */
export function harmonicStats(x, p) {
  const from = Math.round((p.loopStart + 0.15) / HOP);
  const to = Math.round((p.loopEnd - 0.1) / HOP);
  return p.voices.map((v) => v.amp.map((_, i) => {
    const [mean, dev] = meanAndDeviation(
      partialAmplitude(x, v.f0 * partialRatio(v, i + 1), p.analysis.partialWindow).slice(from, to));
    return [toDb(mean), dev / mean];
  }));
}

/** Noise between the partials in dBFS per noise band, skipping guardHz around every partial. null = no free bins. */
export function noiseFloor(x, p) {
  const s = spectrum(slice(x, p.loopStart + 0.2, p.loopEnd - 0.2));
  const partials = p.voices.flatMap((v) => v.amp.map((_, i) => v.f0 * partialRatio(v, i + 1)));
  const isFree = (f) => partials.every((q) => Math.abs(f - q) > p.analysis.guardHz);
  return p.noise.bands.map(([center]) => {
    const halfBand = 0.5 / (p.noise.bandsPerOctave ?? 3);
    const lo = center * 2 ** -halfBand;
    const hi = center * 2 ** halfBand;
    let power = 0;
    let bins = 0;
    for (let i = Math.ceil(lo / s.hz); i * s.hz < hi; i++) {
      if (isFree(i * s.hz)) {
        power += s.mag[i] ** 2;
        bins++;
      }
    }
    return bins ? 10 * Math.log10(power / bins * ((hi - lo) / s.hz) / 2 / s.enbw) : null;
  });
}
