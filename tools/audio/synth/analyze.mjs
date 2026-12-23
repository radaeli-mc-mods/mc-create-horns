// node tools/audio/synth/analyze.mjs <horn ...>
// Builds a first profile from recipes.mjs and the reference recording, fits it and writes profiles/<horn>.json.
// Overwrites the profile, including any change made by ear.
import fs from 'node:fs';
import {SR, fft, load, referencePath, rms, slice, spectrum, toDb} from './dsp.mjs';
import {bandLevel, gridPower, match} from './match.mjs';
import {measureTracks} from './tracks.mjs';
import {derive, profilePath, saveProfile} from './profile.mjs';
import {RECIPES} from './recipes.mjs';
import {addMode, partialRatio, render} from './synth.mjs';
import {HOP, meanAndDeviation, partialAmplitude} from './track.mjs';

const clamp = (v, lo, hi) => Math.min(hi, Math.max(lo, v));
const median = (values) => [...values].sort((a, b) => a - b)[values.length >> 1];
const BANDS = [[1, 1], [2, 2], [3, 3], [4, 5], [6, 9], [10, 16], [17, 32], [33, 200]];
const FLUTTER_SPEEDS = [5, 9, 15, 25];

/** Strongest spectrum peak within `width` of `hz`: [frequency, level in dBFS]. */
function nearestPeak(s, hz, width) {
  let best = Math.round(hz / s.hz);
  for (let i = Math.ceil((hz - width) / s.hz); i * s.hz <= hz + width; i++) if (s.mag[i] > s.mag[best]) best = i;
  return [best * s.hz, toDb(s.mag[best])];
}

/** Local maxima that stand above everything within `apart` Hz, strongest first. */
function peaks(s, from, to, apart) {
  const found = [];
  const w = Math.max(2, Math.round(apart / s.hz));
  for (let i = Math.max(w, Math.round(from / s.hz)); i * s.hz < to; i++) {
    let top = true;
    for (let j = i - w; j <= i + w && top; j++) top = s.mag[j] <= s.mag[i];
    if (top) found.push([i * s.hz, toDb(s.mag[i])]);
  }
  return found.sort((a, b) => b[1] - a[1]);
}

/** Complex level of a tone in one Hann window centred at t. */
function phasor(x, hz, t, seconds) {
  const n = Math.round(seconds * SR);
  const first = Math.round(t * SR) - (n >> 1);
  let re = 0;
  let im = 0;
  for (let j = 0; j < n; j++) {
    const i = first + j;
    if (i < 0 || i >= x.length) continue;
    const w = (.5 - .5 * Math.cos(2 * Math.PI * (j + .5) / n)) * x[i] * 4 / n;
    const a = 2 * Math.PI * hz * i / SR;
    re += w * Math.cos(a);
    im -= w * Math.sin(a);
  }
  return [re, im];
}

/** Pitch offset in cents around time t, averaged over the partials by power. */
function centsAt(x, tones, t, seconds) {
  let sum = 0;
  let power = 0;
  for (const hz of tones) {
    for (const d of [-.01, 0, .01]) {
      const [a, b] = phasor(x, hz, t + d - .003, seconds);
      const [c, e] = phasor(x, hz, t + d + .003, seconds);
      const weight = Math.hypot(a, b) * Math.hypot(c, e);
      const offset = Math.atan2(e * a - c * b, c * a + e * b) / (2 * Math.PI * .006);
      sum += weight * 1200 * Math.log2(Math.max(.5, 1 + offset / hz));
      power += weight;
    }
  }
  return {cents: sum / (power + 1e-12), level: Math.sqrt(power / 3)};
}

function glide(x, tones, until, seconds) {
  const steady = centsAt(x, tones, until + .15, seconds).level;
  const points = [];
  for (let t = .02; t < Math.min(until, .5); t += .03) {
    const {cents, level} = centsAt(x, tones, t, seconds);
    if (level > steady * .05) points.push([t, clamp(cents, -250, 250)]);
  }
  const last = points.length ? points.at(-1)[0] : 0;
  return [...points, [Math.max(last + .03, Math.min(until, last + .06)), 0]].map(([t, c]) => [Math.min(t, until), c])
    .filter(([t], i, all) => i === 0 || t > all[i - 1][0]);
}

/** Relative phase of each partial against the first one, or null when it wanders. */
function phases(x, hz, count, from, to, seconds) {
  const sums = Array.from({length: count}, () => [0, 0]);
  let n = 0;
  for (let t = from; t < to; t += .04, n++) {
    const [a, b] = phasor(x, hz, t, seconds);
    const base = Math.atan2(b, a);
    sums.forEach((s, k) => {
      const [c, d] = phasor(x, hz * (k + 1), t, seconds);
      const p = Math.atan2(d, c) - (k + 1) * base;
      s[0] += Math.cos(p);
      s[1] += Math.sin(p);
    });
  }
  // measured as cosines, synthesized as sines: each step up the series shifts the start by a quarter turn
  return sums.map(([a, b], k) => (Math.hypot(a, b) / n > .3 ? Math.atan2(b, a) - k * Math.PI / 2 : null));
}

const LONG_ATTACK = [.02, .03, .04, .06, .08, .1, .13, .16, .2, .25, .3, .35, .4, .5, .6, .7, .8, .9, 1];

/** Breakpoint times that follow the recording: dense where the horn starts to fall. */
function envelopeTimes(x, loopStart, loopEnd) {
  const steady = rms(slice(x, loopStart, loopEnd));
  let fall = loopEnd;
  while (fall + .03 < x.length / SR && rms(slice(x, fall, fall + .03)) > steady * .8) fall += .01;
  const offset = fall - loopEnd;
  const release = [0, ...[-.08, -.04, -.02, 0, .02, .04, .06, .08, .1, .13, .16, .2, .25, .3, .4, .5, .65, .8, 1, 1.2, 1.5, 1.8, 2.2]
    .map((t) => offset + t).filter((t) => t > .015 && loopEnd + t < x.length / SR - .01)];
  const end = loopStart - .04;
  const attack = [0, .01, ...LONG_ATTACK.filter((t) => t < end - .005), end];
  const zero = (times) => times.map((t) => [t, 0]);
  return {attack: zero(attack), release: zero(release)};
}

/** Average spectrum with about 5 Hz detail, in dB: shows how wide each tone is. */
function lineShape(x, p) {
  const seconds = .35;
  let sum;
  for (let t = p.loopStart + .1; t + seconds < p.loopEnd; t += .15) {
    const s = spectrum(slice(x, t, t + seconds));
    sum ??= new Float64Array(s.mag.length);
    s.mag.forEach((v, i) => { sum[i] += v * v; });
  }
  return sum.map((v) => 10 * Math.log10(v + 1e-14));
}

function shapeDistance(a, b) {
  const floor = Math.max(...a) - 45;
  let sum = 0;
  let n = 0;
  a.forEach((v, i) => {
    if (v > floor) {
      sum += Math.abs(v - b[i]);
      n++;
    }
  });
  return sum / n;
}

function noiseCenters(bandsPerOctave) {
  const centers = [];
  for (let hz = 50; hz < 16000; hz *= 2 ** (1 / bandsPerOctave)) centers.push(hz);
  return centers;
}

function sustainedProfile(horn, recipe, x) {
  const [loopStartMs, loopEndMs] = recipe.loop;
  const [from, to] = [loopStartMs / 1000, loopEndMs / 1000];
  const period = to - from;
  const s = spectrum(slice(x, from + .05, to - .05));
  const lowest = Math.min(...recipe.pitches);
  const window = clamp(3.2 / lowest, .02, .045);
  const times = envelopeTimes(x, from, to);
  const loudest = peaks(s, 50, 12000, 10)[0][1];
  const tones = [];
  const voices = recipe.pitches.map((rough, vi) => {
    const strongest = [1, 2, 3, 4].map((k) => [k, ...nearestPeak(s, rough * k, Math.min(6, rough * k * .008))]).sort((a, b) => b[2] - a[2])[0];
    const cyclesPerLoop = Math.round(strongest[1] / strongest[0] * period);
    const f0 = cyclesPerLoop / period;
    const cycles = [];
    for (let k = 1; k <= 70 && f0 * k < 13000; k++) {
      const [hz, level] = nearestPeak(s, f0 * k, Math.min(f0 / 4, Math.max(4, f0 * k * .004)));
      const off = Math.abs(hz - f0 * k);
      cycles.push(off > 1.5 && level > loudest - 40 ? Math.round(hz * period) : cyclesPerLoop * k);
    }
    while (cycles.length > 8 && nearestPeak(s, f0 * cycles.length, 5)[1] < loudest - 65) cycles.pop();
    const own = cycles.map((c) => c / period);
    tones.push(...own);
    const strong = own.map((hz) => [hz, nearestPeak(s, hz, 3)[1]]).sort((a, b) => b[1] - a[1]).slice(0, 3).map((t) => t[0]);
    const slow = (k) => {
      const levels = partialAmplitude(x, own[k - 1], .05).slice(Math.round((from + .1) / HOP), Math.round((to - .1) / HOP));
      const blocks = [];
      for (let i = 0; i + 40 <= levels.length; i += 20) blocks.push(toDb(rms(levels.slice(i, i + 40))));
      const deviation = meanAndDeviation(blocks)[1] * .7;
      return deviation < .3 ? 0 : Math.min(3, deviation);
    };
    const voice = {
      cyclesPerLoop, seed: 11 + vi, jitterHz: 3, jitterCents: 2,
      glide: glide(x, strong, from - .04, window),
      bands: BANDS.filter((b) => b[0] <= own.length).map((k) => ({k, slowDb: slow(k[0]), ...structuredClone(times)})),
      amp: own.map(() => 0), flutter: own.map(() => 0),
    };
    if (cycles.some((c, i) => c !== cyclesPerLoop * (i + 1))) voice.cycles = cycles;
    if (recipe.pitches.length === 1) {
      const found = phases(x, f0, Math.min(own.length, 12), from + .1, to - .1, Math.max(.04, window));
      if (found.slice(1).some((v) => v !== null)) voice.phase = own.map((_, k) => found[k] ?? (k * 2.399963) % (2 * Math.PI));
    }
    return voice;
  });
  const extra = [];
  for (const [hz, level] of peaks(s, 60, 9000, 8)) {
    if (extra.length >= recipe.lines || level < loudest - 30) break;
    if ([...tones, ...extra].every((t) => Math.abs(t - hz) > Math.max(5, hz * .003))) extra.push(hz);
  }
  if (extra.length) {
    extra.sort((a, b) => a - b);
    const cycles = extra.map((hz) => Math.round(hz * period));
    voices.push({cyclesPerLoop: cycles[0], cycles, seed: 41, jitterHz: 3, jitterCents: 2, glide: [[0, 0]],
      bands: cycles.map((_, i) => ({k: [i + 1, i + 1], slowDb: 0, ...structuredClone(times)})),
      amp: cycles.map(() => 0), flutter: cycles.map(() => 0)});
  }
  const bandsPerOctave = recipe.bandsPerOctave ?? 6;
  const guardHz = clamp(lowest / 10, 10, 40);
  const all = [...tones, ...extra];
  const halfBand = .5 / bandsPerOctave;
  const measurable = noiseCenters(bandsPerOctave).filter((hz) => {
    for (let f = hz * 2 ** -halfBand; f < hz * 2 ** halfBand; f += 1) if (all.every((t) => Math.abs(t - f) > guardHz + 1)) return true;
    return false;
  });
  return {
    horn, samples: x.length, loopStartMs, loopEndMs, outputGainDb: 0, flutterHz: 9, slowHz: .8,
    analysis: {partialWindow: clamp(4 / lowest, .04, .06), envelopeWindow: window, guardHz},
    limits: {}, voices,
    noise: {seed: 99, bandsPerOctave, bands: measurable.map((hz) => [hz, -60]), ...structuredClone(times)},
  };
}

/** Moments where the level jumps: hammer hits, reed starts, clicks. */
function hits(x) {
  const step = .002;
  const levels = [];
  for (let t = 0; t + step < x.length / SR; t += step) levels.push(toDb(rms(slice(x, t, t + step))));
  const jumps = levels.map((v, i) => [i * step, v - (i ? Math.max(...levels.slice(Math.max(0, i - 4), i)) : -60), v]);
  return jumps.filter(([, jump, level]) => jump > 3 && level > -45).sort((p, q) => q[2] - p[2]).slice(0, 14).map((h) => h[0]);
}

/**
 * Matching pursuit for clicks: find the short fading sines that explain most of what is left, take them out, repeat.
 * One FFT per hit time and decay tests every frequency at once. Removes them from `rest`.
 */
function shortHits(rest, count) {
  const n = 8192;
  const starts = hits(rest);
  const modes = [];
  while (modes.length < count) {
    let best = {gain: 0};
    for (const start of starts) {
      const first = Math.round(start * SR);
      for (const decay of [60, 120, 240, 480, 900]) {
        const re = new Float64Array(n);
        const im = new Float64Array(n);
        let energy = 0;
        for (let i = 0; i < n && first + i < rest.length; i++) {
          const w = Math.exp(-decay * i / SR);
          re[i] = rest[first + i] * w;
          energy += w * w;
        }
        fft(re, im);
        for (let i = Math.round(150 * n / SR); i < 15000 * n / SR; i++) {
          const gain = (re[i] ** 2 + im[i] ** 2) / energy;
          if (gain > best.gain) best = {gain, hz: i * SR / n, start, decay, db: toDb(2 * Math.hypot(re[i], im[i]) / energy), phase: Math.atan2(im[i], re[i]) + Math.PI / 2};
        }
      }
    }
    if (!best.gain || best.db < -60) break;
    const {gain, ...mode} = best;
    addMode(rest, mode, -1);
    modes.push(mode);
  }
  return modes.sort((p, q) => p.start - q.start || p.hz - q.hz);
}

/** One-shots: tones follow the recording, clicks become short hits, and only what is left becomes noise. */
function oneshotProfile(horn, recipe, x) {
  const hop = 110;
  const freqs = recipe.events.flatMap((e) => e.tones ?? Array.from({length: e.partials}, (_, k) => e.hz * (k + 1)));
  const gates = recipe.events.flatMap((e) => (e.tones ?? Array(e.partials).fill(0)).map(() => e.active));
  const {tracks, rest} = measureTracks(x, freqs, {hop, windowSeconds: recipe.tracks, gates});
  const afterTones = toDb(rms(rest) / rms(x));
  const modes = shortHits(rest, recipe.hits);
  console.log(`${horn}: ${freqs.length} tones leave ${afterTones.toFixed(1)} dB, ${modes.length} hits leave ${toDb(rms(rest) / rms(x)).toFixed(1)} dB`);
  const hz = [120, 240, 400];
  while (hz.at(-1) < 16000) hz.push(hz.at(-1) * 2 ** (1 / 3));
  const times = [];
  for (let t = 0; t < x.length / SR; t += .005) times.push(t);
  const power = gridPower(rest, {hz, times});
  const p = derive({
    horn, mode: 'tracks', samples: x.length, outputGainDb: 0, analysis: {trackWindow: recipe.tracks}, limits: {}, trackHop: hop,
    voices: recipe.events.map((e) => ({hz: e.hz, cycles: e.tones ? e.tones.map((t) => t / e.hz) : Array.from({length: e.partials}, (_, k) => k + 1)})),
    modes, noise: {seed: 99, grid: {hz, times, db: hz.slice(1).map((_, b) => power.map((row) => clamp(10 * Math.log10(row[b] + 1e-12), -120, 0)))}},
  });
  for (const v of p.voices) v.tracks = tracks.splice(0, v.cycles.length);
  p.outputGainDb = toDb(rms(x) / rms(render(p).mix));
  return p;
}

/** Track spacing close to 5 ms that divides the loop exactly, so a looped track lands on its own points. */
function trackHop(loopSamples) {
  const fits = [];
  for (let hop = 180; hop <= 230; hop++) if (loopSamples % hop === 0) fits.push(hop);
  if (!fits.length) throw new Error(`no track spacing divides a loop of ${loopSamples} samples; change its length by 10 ms`);
  return fits.sort((a, b) => Math.abs(a - 220) - Math.abs(b - 220))[0];
}

const NOISE_SPLITS = [0, 700, 2500, 6000, 20000];

/** Replaces the statistical voices of a profile by measured tracks, and its noise by what the tracks leave over. */
function trackedProfile(start, x, windowSeconds) {
  const freqs = start.voices.flatMap((v) => v.amp.map((_, i) => v.f0 * partialRatio(v, i + 1)));
  const hop = trackHop(start.loopSamples);
  const {tracks, rest} = measureTracks(x, freqs, {hop, windowSeconds});
  const [from, to] = [start.loopStart, start.loopEnd];
  const seconds = (to - from) * SR;
  const bands = noiseCenters(6).map((hz) => {
    // energy of the band in the steady part, as rms
    const level = bandLevel(slice(rest, from, to), hz * 2 ** (-1 / 12), hz * 2 ** (1 / 12));
    let n = 1;
    while (n < seconds) n <<= 1;
    return [hz, toDb(level * Math.SQRT2 / Math.sqrt(n * seconds))];
  });
  const parts = NOISE_SPLITS.slice(1).map((top, i) => {
    const bottom = NOISE_SPLITS[i];
    const grid = {hz: [Math.max(40, bottom), top], times: []};
    for (let t = 0; t < x.length / SR; t += .01) grid.times.push(t);
    const levels = gridPower(rest, grid).map((v) => Math.sqrt(v[0]));
    const mean = rms(levels.slice(Math.round((from + .1) / .01), Math.round((to - .1) / .01)));
    const shape = (points, offset) => points.map(([t], k) => {
      const at = Math.round((offset + t) / .01);
      return [t, k === 0 && offset ? 0 : Math.min(6, Math.max(-90, toDb(rms(levels.slice(Math.max(0, at - 1), at + 2)) / mean)))];
    });
    const attack = shape(start.noise.attack, 0);
    attack[attack.length - 1][1] = 0;
    return {
      bands: bands.map(([hz, level]) => [hz, hz >= bottom && hz < top ? level : -140]),
      attack, release: shape(start.noise.release, to).map(([t, v]) => [t, Math.min(0, v)]),
    };
  });
  const p = {...start, mode: 'tracks', trackHop: hop, analysis: {trackWindow: windowSeconds}, noise: {seed: 99, bandsPerOctave: 6, parts}, outputGainDb: 0};
  delete p.flutterHz;
  delete p.slowHz;
  p.voices = start.voices.map((v) => ({
    cyclesPerLoop: v.cyclesPerLoop, f0: v.f0, cycles: v.cycles ?? v.amp.map((_, i) => v.cyclesPerLoop * (i + 1)), tracks: tracks.splice(0, v.amp.length),
  }));
  const steady = (s) => rms(slice(s, from + .2, to - .1));
  console.log(`${start.horn}: ${freqs.length} partials, rest ${toDb(steady(rest) / steady(x)).toFixed(1)} dB`);
  p.outputGainDb = toDb(steady(x) / steady(render(p).mix));
  return p;
}

const storedLimits = (horn) => (fs.existsSync(profilePath(horn)) ? JSON.parse(fs.readFileSync(profilePath(horn), 'utf8')).limits : {});

const args = process.argv.slice(2);
if (!args.length) throw new Error(`name at least one of: ${Object.keys(RECIPES).join(', ')}`);
for (const horn of args) {
  const recipe = RECIPES[horn];
  if (!recipe) throw new Error(`no recipe for ${horn}`);
  const x = load(referencePath(horn));
  let best;
  if (recipe.events) {
    best = oneshotProfile(horn, recipe, x);
  } else {
    const start = derive(sustainedProfile(horn, recipe, x));
    if (recipe.tracks) {
      saveProfile({...trackedProfile(start, x, recipe.tracks), limits: storedLimits(horn)});
      continue;
    }
    const wanted = lineShape(x, start);
    let bestDistance = Infinity;
    for (const flutterHz of FLUTTER_SPEEDS) {
      const p = match({...structuredClone(start), flutterHz}, x, 3);
      const d = shapeDistance(wanted, lineShape(render(p).mix, p));
      console.log(`${horn} flutter ${flutterHz} Hz: spectrum distance ${d.toFixed(2)} dB`);
      if (d < bestDistance) [best, bestDistance] = [p, d];
    }
    best = match(best, x, 6);
    console.log(`${horn} ${best.voices.map((v) => `${v.f0.toFixed(1)} Hz x${v.amp.length}`).join(', ')}, glide from ${best.voices[0].glide[0][1].toFixed(0)} cents`);
  }
  best.limits = storedLimits(horn);
  saveProfile(best);
}
