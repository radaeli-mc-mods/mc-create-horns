// The same horn at another note. Unlike changing the playback speed, attack, loop and release keep their length and
// the tone keeps its body: every harmonic gets the loudness the horn has around its new frequency. Low notes get extra
// harmonics to fill the range the horn had, and air noise is lowered wherever the tone no longer covers it.
import {SR, fromDb, rms, toDb} from './dsp.mjs';
import {derive} from './profile.mjs';
import {RECIPES} from './recipes.mjs';
import {partialRatio} from './synth.mjs';

const BODY_OCTAVES = 0.3; // how finely the body is followed; narrower would undo the horn's own weak and strong harmonics
const MAX_CHANGE_DB = 24;
const MAX_HZ = 18000;
const DEEP_HZ = 120; // below this most speakers fade out, so the tone leans on its higher harmonics instead
const COVER_OCTAVES = 0.25; // how far around itself a harmonic hides noise
const MAX_NOISE_CUT_DB = 40;
const LEFTOVER_CUT_DB = 8; // per octave of change, for noise that is mostly what the measured tracks did not catch

/** Average loudness of the horn around a frequency, in dB. */
function bodyCurve(partials) {
  return (hz) => {
    let sum = 0;
    let total = 0;
    const nearest = Math.min(...partials.map((q) => Math.abs(Math.log2(q.hz / hz))));
    for (const q of partials) {
      // relative to the nearest partial, so the curve stays defined outside the range of the horn
      const w = Math.exp(-0.5 * (Math.log2(q.hz / hz) ** 2 - nearest ** 2) / BODY_OCTAVES ** 2);
      sum += w * 10 ** (q.db / 10);
      total += w;
    }
    return 10 * Math.log10(sum / total + 1e-15);
  };
}

/** Multiplies the pitch movement of a track by `ratio`, so a bend of 30 cents is still 30 cents at the new note. */
function scaleTrack({re, im}, ratio, gain) {
  const out = {re: new Float64Array(re.length), im: new Float64Array(re.length)};
  let phase = Math.atan2(im[0], re[0]);
  for (let k = 0; k < re.length; k++) {
    const now = Math.atan2(im[k], re[k]);
    phase += now - phase - 2 * Math.PI * Math.round((now - phase) / (2 * Math.PI));
    const level = gain * Math.hypot(re[k], im[k]);
    out.re[k] = level * Math.cos(phase * ratio);
    out.im[k] = level * Math.sin(phase * ratio);
  }
  return out;
}

/** Averages a track over a Hann window. Harmonics of a low note are closer together, so they may shake less widely. */
function smoothTrack({re, im}, points) {
  const half = Math.floor(points / 2);
  if (half < 1) return {re, im};
  const window = Array.from({length: 2 * half + 1}, (_, i) => .5 - .5 * Math.cos(2 * Math.PI * (i + 1) / (2 * half + 2)));
  const sum = window.reduce((x, y) => x + y, 0);
  const smooth = (a) => a.map((_, k) => window.reduce((t, w, i) => t + w * a[Math.min(a.length - 1, Math.max(0, k + i - half))], 0) / sum);
  return {re: smooth(re), im: smooth(im)};
}

/** Harmonic series, as opposed to a list of loose tones. */
const isSeries = (v, count) => count > 2 && (!v.cycles || [2, 3].every((k) => Math.abs(partialRatio(v, k) / k - 1) < .05));

const sumDb = (values) => 10 * Math.log10(values.reduce((t, v) => t + v, 0) + 1e-15);

/** Loudness of the tone around a frequency, together with the noise that is there anyway. */
const cover = (partials, hz, noiseDb) => sumDb([10 ** (noiseDb / 10),
  ...partials.map((q) => 10 ** (q.db / 10) * Math.exp(-0.5 * (Math.log2(q.hz / hz) / COVER_OCTAVES) ** 2))]);

/** Lowers every noise band by as much cover as the tone lost there. */
function adjustNoise(noise, before, after, extraCut) {
  const cut = (hz, level, bandOctaves) => {
    const around = level + 10 * Math.log10(COVER_OCTAVES * Math.sqrt(2 * Math.PI) / bandOctaves);
    return Math.max(-MAX_NOISE_CUT_DB, Math.min(0, cover(after, hz, around) - cover(before, hz, around))) - extraCut;
  };
  const bands = (list) => list.map(([hz, level]) => [hz, level + cut(hz, level, 1 / (noise.bandsPerOctave ?? 3))]);
  if (noise.parts) return {...noise, parts: noise.parts.map((part) => ({...part, bands: bands(part.bands)}))};
  if (noise.bands) return {...noise, bands: bands(noise.bands)};
  const {hz, db} = noise.grid;
  return {...noise, grid: {...noise.grid, db: db.map((row, b) => {
    const level = sumDb(row.map((v) => 10 ** (v / 10) / row.length));
    const change = cut(Math.sqrt(hz[b] * hz[b + 1]), level, Math.log2(hz[b + 1] / hz[b]));
    return row.map((v) => v + change);
  })}};
}

/** Profile with `beats` whole beats per loop, all of its voices in step with them. The loop changes length to keep the pitch. */
function withBeats(p, beats, ratio) {
  const loopEndMs = p.loopStartMs + (p.loopEndMs - p.loopStartMs) * beats / (p.beats * ratio);
  return {
    loopEndMs, samples: p.samples + Math.round((loopEndMs - p.loopEndMs) * SR / 1000),
    cycles: p.voices.map((v) => v.cyclesPerLoop / p.beats * beats),
  };
}

/**
 * Profile of the horn moved by a number of semitones. Pitches are rounded to whole vibrations per loop, unless the horn
 * has `beats`: whole ones per loop that all of its voices share, and keep sharing at every note.
 */
export function atNote(p, semitones) {
  if (!semitones) return p;
  const ratio = 2 ** (semitones / 12);
  const inStep = p.beats && withBeats(p, Math.round(p.beats * ratio), ratio);
  const steady = (track) => {
    const cut = (a) => (p.oneshot ? a : a.slice(Math.ceil(p.loopStart * SR / p.trackHop), Math.floor(p.loopEnd * SR / p.trackHop)));
    return toDb(Math.hypot(rms(cut(track.re)), rms(cut(track.im))));
  };
  const levels = p.voices.map((v) => (v.tracks ? v.tracks.map(steady) : v.amp));
  const before = p.voices.flatMap((v, i) => levels[i].map((db, k) => ({hz: v.f0 * partialRatio(v, k + 1), db})));
  const curve = bodyCurve(before);
  const deepest = Math.min(DEEP_HZ, ...before.map((q) => q.hz));
  const body = (hz) => curve(hz) - 12 * Math.max(0, Math.log2(deepest / hz));
  const keepsBody = RECIPES[p.horn]?.body !== false;

  // new harmonics: `from` is the old one whose movement is used, `db` the new level
  const plan = p.voices.map((v, i) => {
    const count = levels[i].length;
    const wanted = keepsBody && ratio < 1 && isSeries(v, count) ? Math.floor(count / ratio) : count;
    return Array.from({length: wanted}, (_, n) => {
      const k = n + 1;
      if (k > count) return {from: Math.round(k * ratio) - 1, cycles: v.cyclesPerLoop * k * ratio, multiple: k, hz: v.f0 * k * ratio, db: body(v.f0 * k * ratio)};
      const old = v.f0 * partialRatio(v, k);
      const change = keepsBody ? Math.max(-MAX_CHANGE_DB, Math.min(MAX_CHANGE_DB, body(old * ratio) - body(old))) : 0;
      return {from: n, cycles: v.cycles?.[n] * ratio, multiple: v.cycles?.[n], hz: old * ratio, db: old * ratio > MAX_HZ ? -200 : levels[i][n] + change};
    });
  });
  // the tone as a whole stays as strong as before
  const power = (list) => sumDb(list.map((q) => 10 ** (q.db / 10)));
  const makeUp = power(before) - power(plan.flat());
  for (const q of plan.flat()) q.db += makeUp;

  const window = ratio < 1 && !p.oneshot && p.trackHop ? p.analysis.trackWindow * Math.sqrt(1 / ratio ** 2 - 1) * SR / p.trackHop : 0;
  const voices = p.voices.map((v, i) => {
    const next = {...v};
    if (p.oneshot) {
      next.hz = v.hz * ratio;
      if (v.cycles) next.cycles = plan[i].map((q) => q.multiple);
    } else {
      next.cyclesPerLoop = inStep ? inStep.cycles[i] : Math.max(1, Math.round(v.cyclesPerLoop * ratio));
      if (v.cycles) next.cycles = plan[i].map((q) => Math.max(1, Math.round(q.cycles)));
    }
    if (v.tracks) {
      next.tracks = plan[i].map((q) => smoothTrack(scaleTrack(v.tracks[q.from], ratio, fromDb(q.db - levels[i][q.from])), window));
    } else {
      next.amp = plan[i].map((q) => q.db);
      next.flutter = plan[i].map((q) => v.flutter[q.from]);
      // harmonics that all line up have to do so on low notes too, where there are more of them
      if (v.phase?.every((phase) => phase === v.phase[0])) next.phase = plan[i].map(() => v.phase[0]);
      next.bands = v.bands.map((b, n) => (n === v.bands.length - 1 ? {...b, k: [b.k[0], Math.max(b.k[1], plan[i].length)]} : b));
    }
    return next;
  });
  const leftover = p.mode === 'tracks' && keepsBody ? LEFTOVER_CUT_DB * Math.min(1, Math.abs(semitones) / 12) : 0;
  return derive({
    ...p, voices,
    ...(inStep && {loopEndMs: inStep.loopEndMs, samples: inStep.samples}),
    ...(p.flutterHz && {flutterHz: p.flutterHz * Math.min(1, ratio)}),
    modes: p.modes?.map((m) => ({...m, hz: m.hz * ratio})).filter((m) => m.hz < MAX_HZ),
    noise: keepsBody ? adjustNoise(p.noise, before, plan.flat(), leftover) : p.noise,
  });
}
