// Horn synthesis from a profile. Never reads a recording, so the same profile always gives the same samples.
//
// Every random part of the sustain repeats with the loop length T, which is what makes the loop seamless.
import {SR, fft, fromDb} from './dsp.mjs';
import {addPartial, closeTrack} from './tracks.mjs';

const CONTROL_RATE = 1000; // envelopes and slow noise are computed at this rate and interpolated
const NOISE_WRAP = 4410; // samples blended where the noise loop closes
const MAX_PARTIAL_HZ = 16000;

/** Frequency of partial k (1-based) as a multiple of the voice's f0: k, unless the profile lists exact cycles. */
export const partialRatio = (v, k) => (v.cycles ? v.cycles[k - 1] / v.cyclesPerLoop : k);

/** mulberry32: small seeded generator, uniform in [0, 1). */
export function seededRandom(seed) {
  let a = seed >>> 0;
  return () => {
    a = (a + 0x6D2B79F5) | 0;
    let t = Math.imul(a ^ (a >>> 15), 1 | a);
    t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t;
    return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
  };
}

const gaussian = (random) => Math.sqrt(-2 * Math.log(1 - random())) * Math.cos(2 * Math.PI * random());

/**
 * Slow complex noise with period `period`, no constant part and a gaussian spectrum `widthHz` wide.
 * Total power is 1; with `realOnly` the real part alone has variance 1.
 */
function slowNoise(random, period, widthHz, realOnly = false) {
  const n = Math.round(period * CONTROL_RATE);
  const re = new Float64Array(n);
  const im = new Float64Array(n);
  const top = Math.ceil(3 * widthHz * period);
  let power = 0;
  for (let j = -top; j <= top; j++) {
    if (j === 0) continue;
    const g = Math.exp(-0.25 * (j / period / widthHz) ** 2);
    let c = g * gaussian(random);
    let s = g * gaussian(random);
    power += c * c + s * s;
    const cw = Math.cos(2 * Math.PI * j / n);
    const sw = Math.sin(2 * Math.PI * j / n);
    for (let i = 0; i < n; i++) {
      re[i] += c;
      im[i] += s;
      const next = c * cw - s * sw;
      s = c * sw + s * cw;
      c = next;
    }
  }
  const scale = (realOnly ? Math.SQRT2 : 1) / Math.sqrt(power);
  return {re: re.map((v) => v * scale), im: im.map((v) => v * scale)};
}

/** Reads a periodic control-rate table at time t. */
function readPeriodic(table, t, period) {
  const n = table.length;
  const pos = (t % period) * n / period;
  const i = Math.floor(pos);
  const f = pos - i;
  return table[i % n] * (1 - f) + table[(i + 1) % n] * f;
}

/** Linear interpolation in a [[x, y], ...] list, held flat outside it. */
export function breakpoints(points, x) {
  if (x <= points[0][0]) return points[0][1];
  for (let i = 1; i < points.length; i++) {
    if (x <= points[i][0]) {
      const [x0, y0] = points[i - 1];
      const [x1, y1] = points[i];
      return y0 + (x - x0) / (x1 - x0) * (y1 - y0);
    }
  }
  return points[points.length - 1][1];
}

/** attack (dB, from file start) times release (dB, from loop end), with a 20 ms fade at the very end. */
function envelopeTable(shape, p) {
  const n = Math.ceil(p.duration * CONTROL_RATE) + 2;
  return Float64Array.from({length: n}, (_, i) => {
    const t = i / CONTROL_RATE;
    const gain = fromDb(breakpoints(shape.attack, t)) * fromDb(breakpoints(shape.release, t - p.loopEnd));
    return gain * Math.min(1, Math.max(0, (p.duration - t) / 0.02));
  });
}

function readEnvelope(table, t) {
  const pos = t * CONTROL_RATE;
  const i = Math.floor(pos);
  return table[i] * (1 - (pos - i)) + table[i + 1] * (pos - i);
}

/** Phase of the fundamental, corrected so it advances a whole number of turns per loop. */
function voicePhase(p, v, jitter) {
  const phase = new Float64Array(p.samples);
  let acc = 0;
  for (let i = 0; i < p.samples; i++) {
    const t = i / SR;
    phase[i] = acc;
    const bend = v.releaseGlide ? breakpoints(v.releaseGlide, t - p.loopEnd) : 0;
    const cents = breakpoints(v.glide, t) + bend + v.jitterCents * readPeriodic(jitter, t, p.period);
    acc += 2 * Math.PI * v.f0 * 2 ** (cents / 1200) / SR;
  }
  if (p.oneshot) return phase; // nothing to close
  const wanted = 2 * Math.PI * v.cyclesPerLoop;
  const step = (wanted - (phase[p.loopStartSample + p.loopSamples] - phase[p.loopStartSample])) / p.loopSamples;
  return phase.map((v2, i) => v2 + step * (i - p.loopStartSample));
}

/** One note rebuilt from measured tracks. */
function renderTrackedVoice(p, v) {
  const out = new Float64Array(p.samples);
  v.tracks.forEach((track, i) => addPartial(out, v.f0 * partialRatio(v, i + 1),
    p.oneshot ? track : closeTrack(track, p, p.trackHop), p.trackHop));
  return out;
}

/** One note: harmonics with band envelopes, each shaken by its own slow noise. */
export function renderVoice(p, v) {
  if (v.tracks) return renderTrackedVoice(p, v);
  const out = new Float64Array(p.samples);
  const random = seededRandom(v.seed);
  const jitter = slowNoise(random, p.period, v.jitterHz, true).re;
  const breath = slowNoise(random, p.period, p.slowHz, true).re;
  const phase = voicePhase(p, v, jitter);
  const envelopes = v.bands.map((b) => envelopeTable(b, p));
  for (let k = 1; k <= v.amp.length; k++) {
    const ratio = partialRatio(v, k);
    if (v.f0 * ratio > MAX_PARTIAL_HZ) continue;
    const own = seededRandom(v.seed * 1000 + k);
    const flutter = slowNoise(own, p.period, p.flutterHz);
    const start = v.phase?.[k - 1] ?? 2 * Math.PI * own();
    const band = v.bands.findIndex((b) => k >= b.k[0] && k <= b.k[1]);
    const breathDb = v.bands[band].slowDb;
    const level = fromDb(v.amp[k - 1]);
    const depth = v.flutter[k - 1];
    for (let i = 0; i < p.samples; i++) {
      const t = i / SR;
      let gain = readEnvelope(envelopes[band], t) * level;
      if (gain < 1e-7) continue;
      if (breathDb) gain *= fromDb(breathDb * readPeriodic(breath, t, p.period));
      const a = ratio * phase[i] + start;
      out[i] += gain * ((1 + depth * readPeriodic(flutter.re, t, p.period)) * Math.sin(a)
        + depth * readPeriodic(flutter.im, t, p.period) * Math.cos(a));
    }
  }
  return out;
}

const STRIKE_SECONDS = 0.001;

/** One struck mode: a sine that starts at `start`, rises within a millisecond and fades by `decay` nepers per second. */
export function addMode(out, m, scale = 1) {
  const first = Math.max(0, Math.round(m.start * SR));
  const level = scale * fromDb(m.db);
  for (let i = first; i < out.length; i++) {
    const t = (i - first) / SR;
    const gain = level * Math.exp(-m.decay * t);
    if (Math.abs(gain) < 1e-7) break;
    out[i] += gain * Math.min(1, t / STRIKE_SECONDS) * Math.sin(2 * Math.PI * m.hz * t + m.phase);
  }
}

function renderModes(p) {
  const out = new Float64Array(p.samples);
  for (const m of p.modes ?? []) addMode(out, m);
  return out;
}

/**
 * Noise for one-shots: one white noise split into bands, each with its own level over time
 * (grid.db[band][time] in dBFS, bands between consecutive grid.hz edges).
 */
function renderNoiseGrid(p) {
  const {hz, times, db} = p.noise.grid;
  let n = 1;
  while (n < p.samples) n <<= 1;
  const random = seededRandom(p.noise.seed);
  const white = Float64Array.from({length: n}, () => gaussian(random));
  const whiteIm = new Float64Array(n);
  fft(white, whiteIm);
  const out = new Float64Array(p.samples);
  db.forEach((levels, b) => {
    const re = new Float64Array(n);
    const im = new Float64Array(n);
    const from = Math.max(1, Math.ceil(hz[b] * n / SR));
    const to = Math.min(n / 2 - 1, Math.ceil(hz[b + 1] * n / SR) - 1);
    for (let i = from; i <= to; i++) {
      re[i] = white[i];
      im[i] = -whiteIm[i];
      re[n - i] = white[i];
      im[n - i] = whiteIm[i];
    }
    fft(re, im);
    const scale = 1 / Math.sqrt(2 * Math.max(1, to - from + 1) * n); // unit rms in the band
    const points = times.map((t, i) => [t, levels[i]]);
    const table = envelopeTable({attack: points, release: [[0, 0]]}, p);
    for (let i = 0; i < p.samples; i++) out[i] += re[i] * scale * readEnvelope(table, i / SR);
  });
  return out;
}

/** Air noise: white noise shaped to the band levels of the profile (1/3 octave unless bandsPerOctave says otherwise), looped over T. */
export function renderNoise(p) {
  if (p.noise.grid) return renderNoiseGrid(p);
  if (p.noise.parts) {
    const parts = p.noise.parts.map((part, i) => renderNoise({...p, noise: {seed: p.noise.seed + i, bandsPerOctave: p.noise.bandsPerOctave, ...part}}));
    return parts[0].map((_, i) => parts.reduce((sum, part) => sum + part[i], 0));
  }
  const n = 1 << 18;
  const re = new Float64Array(n);
  const im = new Float64Array(n);
  const random = seededRandom(p.noise.seed);
  for (let i = 0; i < n; i++) re[i] = gaussian(random);
  fft(re, im);
  const halfBand = 0.5 / (p.noise.bandsPerOctave ?? 3);
  const bandwidth = 2 ** halfBand - 2 ** -halfBand;
  const density = p.noise.bands.map(([hz, level]) => [Math.log2(hz), level - 10 * Math.log10(hz * bandwidth)]);
  re[0] = im[0] = 0;
  for (let i = 1; i <= n / 2; i++) {
    const hz = i * SR / n;
    const g = hz < 30 ? 0 : fromDb(breakpoints(density, Math.log2(hz))) * Math.sqrt(SR / 2);
    re[i] *= g;
    im[i] *= g;
    if (i < n / 2) {
      re[n - i] = re[i];
      im[n - i] = -im[i];
    }
  }
  for (let i = 0; i < n; i++) im[i] = -im[i]; // conjugate, so a forward FFT acts as the inverse
  fft(re, im);
  const loop = Float64Array.from({length: p.loopSamples}, (_, i) => re[i] / n);
  for (let i = 0; i < NOISE_WRAP; i++) { // equal power: the two sides are unrelated noise
    const u = i / NOISE_WRAP * Math.PI / 2;
    loop[i] = loop[i] * Math.sin(u) + re[p.loopSamples + i] / n * Math.cos(u);
  }
  const envelope = envelopeTable(p.noise, p);
  return Float64Array.from({length: p.samples}, (_, i) => loop[i % p.loopSamples] * readEnvelope(envelope, i / SR));
}

/** Full horn plus each voice alone, all at the profile's output gain. */
export function render(p) {
  const gain = fromDb(p.outputGainDb);
  const voices = p.voices.map((v) => renderVoice(p, v));
  const noise = renderNoise(p);
  if (p.modes) renderModes(p).forEach((v, i) => { noise[i] += v; });
  const mix = Float32Array.from({length: p.samples}, (_, i) => gain * voices.reduce((a, v) => a + v[i], noise[i]));
  return {mix, voices: voices.map((v) => Float32Array.from(v, (s) => gain * s))};
}
