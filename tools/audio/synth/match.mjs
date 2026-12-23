// Analysis by synthesis: render a profile, measure it like the recording, correct the difference, repeat.
import {SR, fft, rms, slice, toDb} from './dsp.mjs';
import {partialRatio, render} from './synth.mjs';
import {HOP, harmonicStats, noiseFloor, partialAmplitude} from './track.mjs';

const clamp = (v, lo, hi) => Math.min(hi, Math.max(lo, v));
const quiet = () => {};

/** Level-per-10-ms track -> attack and release levels relative to its steady part, at the times already in `shape`. */
export function envelopeShape(levels, shape, p) {
  const steady = rms(levels.slice(Math.round((p.loopStart + 0.15) / HOP), Math.round((p.loopEnd - 0.1) / HOP)));
  const around = (t, half) => {
    const part = levels.slice(Math.max(0, Math.round((t - half) / HOP)), Math.round((t + half) / HOP) + 1);
    return Math.max(-90, toDb(rms(part) / steady));
  };
  return {
    attack: shape.attack.map(([t], i) => [t, i === shape.attack.length - 1 ? 0 : Math.min(3, around(t, t > .12 ? .02 : 0))]),
    release: shape.release.map(([t], i) => [t, i === 0 ? 0 : Math.min(0, around(p.loopEnd + t, t > .3 ? .03 : .01))]),
  };
}

/** Level above 5 kHz (or the given corner) every 10 ms, where air noise is easiest to see. */
function airLevels(x, corner) {
  const y = new Float32Array(x);
  const a = Math.exp(-2 * Math.PI * corner / SR);
  for (let pass = 0; pass < 3; pass++) {
    let low = 0;
    for (let i = 0; i < y.length; i++) {
      low = a * low + (1 - a) * y[i];
      y[i] -= low;
    }
  }
  return Array.from({length: Math.floor(x.length / SR / HOP)}, (_, i) => rms(slice(y, Math.max(0, i * HOP - .005), i * HOP + .005)));
}

/** Fits a horn with a loop: envelopes once, then harmonic levels, flutter and noise in rounds. */
export function match(p, x, rounds, log = quiet) {
  for (const v of p.voices) {
    const tracks = v.amp.map((_, i) => partialAmplitude(x, v.f0 * partialRatio(v, i + 1), p.analysis.envelopeWindow));
    for (const b of v.bands) {
      const group = tracks.slice(b.k[0] - 1, b.k[1]);
      Object.assign(b, envelopeShape(tracks[0].map((_, t) => Math.hypot(...group.map((g) => g[t]))), b, p));
    }
  }
  Object.assign(p.noise, envelopeShape(airLevels(x, p.analysis.airHz ?? 5000), p.noise, p));
  const wanted = harmonicStats(x, p);
  const wantedFloor = noiseFloor(x, p);
  p.voices.forEach((v, i) => {
    v.amp = wanted[i].map((s) => s[0]);
    v.flutter = wanted[i].map((s) => Math.min(1, s[1]));
  });
  p.noise.bands.forEach((b, i) => { b[1] = wantedFloor[i] ?? -60; });
  p.outputGainDb = 0;
  for (let round = 1; round <= rounds; round++) {
    const y = render(p).mix;
    const got = harmonicStats(y, p);
    const gotFloor = noiseFloor(y, p);
    let error = 0;
    let count = 0;
    p.voices.forEach((v, i) => v.amp.forEach((_, k) => {
      const delta = wanted[i][k][0] - got[i][k][0];
      error += Math.abs(delta);
      count++;
      v.amp[k] = Math.max(-150, v.amp[k] + 0.8 * delta);
      v.flutter[k] = clamp(v.flutter[k] * (wanted[i][k][1] / got[i][k][1]) ** 0.7, 0.02, 1.5);
    }));
    p.noise.bands.forEach((b, i) => {
      if (wantedFloor[i] !== null && gotFloor[i] !== null) b[1] = Math.max(-100, b[1] + clamp(0.8 * (wantedFloor[i] - gotFloor[i]), -6, 6));
    });
    log(`round ${round}: mean harmonic error ${(error / count).toFixed(2)} dB`);
  }
  const steady = (s) => rms(slice(s, p.loopStart + .2, p.loopEnd - .1));
  p.outputGainDb = toDb(steady(x) / steady(render(p).mix));
  return p;
}

const GRID_FRAME = 512;

/** Power per noise-grid band around each grid time, from short Hann frames. */
export function gridPower(x, {hz, times}) {
  return times.map((t) => {
    const first = Math.round(t * SR) - GRID_FRAME / 2;
    const re = Float64Array.from({length: GRID_FRAME}, (_, i) =>
      (x[first + i] ?? 0) * (.5 - .5 * Math.cos(2 * Math.PI * (i + .5) / GRID_FRAME)));
    const im = new Float64Array(GRID_FRAME);
    fft(re, im);
    const power = new Float64Array(hz.length - 1);
    for (let i = 1; i < GRID_FRAME / 2; i++) {
      const lo = (i - .5) * SR / GRID_FRAME;
      const hi = (i + .5) * SR / GRID_FRAME;
      const own = 2 * (re[i] ** 2 + im[i] ** 2) / (GRID_FRAME ** 2 * .375);
      for (let b = 0; b < power.length; b++) {
        const overlap = Math.min(hi, hz[b + 1]) - Math.max(lo, hz[b]);
        if (overlap > 0) power[b] += own * overlap / (hi - lo);
      }
    }
    return power;
  });
}

export function bandLevel(x, from, to) {
  let n = 1;
  while (n < x.length) n <<= 1;
  const re = new Float64Array(n);
  const im = new Float64Array(n);
  x.forEach((v, i) => { re[i] = v; });
  fft(re, im);
  let power = 1e-12;
  for (let i = Math.ceil(from * n / SR); i < to * n / SR; i++) power += re[i] ** 2 + im[i] ** 2;
  return Math.sqrt(power);
}
