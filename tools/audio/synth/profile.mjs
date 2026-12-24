// Reads, checks and writes horn profiles (profiles/<horn>.json). Field meanings: README.md.
import fs from 'node:fs';
import path from 'node:path';
import {fileURLToPath} from 'node:url';
import {SR} from './dsp.mjs';
import {packTracks, unpackTracks} from './tracks.mjs';

const DIR = path.join(path.dirname(fileURLToPath(import.meta.url)), 'profiles');
const PIPELINE_SEAM = 0.04; // build_sounds.py blends the 40 ms before the loop start, so the attack must be over by then

export const horns = () => fs.readdirSync(DIR).filter((f) => f.endsWith('.json')).map((f) => f.slice(0, -5)).sort();
export const profilePath = (horn) => path.join(DIR, `${horn}.json`);

/** Horn ids from the command line, or every profile and the `others`. */
export function hornsFromArgs(others = []) {
  const known = [...horns(), ...others];
  const args = process.argv.slice(2).filter((a) => !a.startsWith('--'));
  const unknown = args.filter((a) => !known.includes(a));
  if (unknown.length) throw new Error(`no profile for: ${unknown.join(', ')}`);
  return args.length ? args : known;
}

export function validate(p) {
  if (p.mode === 'tracks') return validateTracked(p);
  const check = (ok, message) => {
    if (!ok) throw new Error(`${p.horn}: ${message}`);
  };
  const rising = (points) => points.every((pt, i) => i === 0 || pt[0] > points[i - 1][0]);
  const loopStart = p.loopStartMs / 1000;
  const checkShape = (shape, name) => {
    check(rising(shape.attack) && rising(shape.release), `${name}: times must increase`);
    const [time, level] = shape.attack.at(-1);
    check(level === 0 && time <= loopStart - PIPELINE_SEAM + 1e-9, `${name}: attack must reach 0 dB 40 ms before the loop`);
    check(shape.release[0][0] === 0 && shape.release[0][1] === 0, `${name}: release must start at [0, 0]`);
  };
  check(p.loopStartMs < p.loopEndMs && p.loopEndMs / 1000 * SR < p.samples, 'loop must sit inside the file');
  check(Number.isFinite(p.outputGainDb), 'outputGainDb is missing');
  checkShape(p.noise, 'noise');
  check(rising(p.noise.bands), 'noise bands must increase');
  p.voices.forEach((v, i) => {
    const name = `voice ${i + 1}`;
    check(Number.isInteger(v.cyclesPerLoop), `${name}: cyclesPerLoop must be a whole number`);
    check(v.amp.length === v.flutter.length, `${name}: amp and flutter need the same length`);
    check(!v.cycles || (v.cycles.length === v.amp.length && v.cycles.every(Number.isInteger)), `${name}: cycles needs one whole number per partial`);
    check(!v.phase || v.phase.length === v.amp.length, `${name}: phase needs one value per partial`);
    check(rising(v.glide) && v.glide.at(-1)[1] === 0 && v.glide.at(-1)[0] <= loopStart, `${name}: glide must end at 0 before the loop`);
    check(!v.releaseGlide || (rising(v.releaseGlide) && v.releaseGlide[0][0] === 0 && v.releaseGlide[0][1] === 0), `${name}: releaseGlide must start at [0, 0]`);
    let next = 1;
    for (const b of v.bands) {
      check(b.k[0] === next && b.k[1] >= b.k[0], `${name}: bands must be contiguous from harmonic 1`);
      next = b.k[1] + 1;
      checkShape(b, `${name} band ${b.k.join('-')}`);
    }
    check(next > v.amp.length, `${name}: bands do not cover every harmonic`);
  });
  return p;
}

function validateTracked(p) {
  const check = (ok, message) => {
    if (!ok) throw new Error(`${p.horn}: ${message}`);
  };
  const looped = p.loopStartMs !== undefined;
  check(Number.isFinite(p.outputGainDb), 'outputGainDb is missing');
  check(Number.isInteger(p.trackHop) && p.trackHop > 0, 'trackHop must be a whole number of samples');
  check(!looped || (p.loopStartMs < p.loopEndMs && p.loopEndMs / 1000 * SR < p.samples), 'loop must sit inside the file');
  p.voices.forEach((v, i) => {
    check(v.cycles?.length > 0, `voice ${i + 1}: cycles is missing`);
    check(!looped || (Number.isInteger(v.cyclesPerLoop) && v.cycles.every(Number.isInteger)), `voice ${i + 1}: cycles must be whole numbers`);
  });
  check(!looped || Math.round((p.loopEndMs - p.loopStartMs) * SR / 1000) % p.trackHop === 0, 'trackHop must divide the loop exactly');
  (p.modes ?? []).forEach((m, i) => check(m.hz > 0 && m.decay > 0 && m.start >= 0 && Number.isFinite(m.db + m.phase), `hit ${i + 1} is incomplete`));
  check(p.noise.grid || p.noise.parts?.length, 'noise needs a grid or parts');
  return p;
}

/** Loads a profile and adds the derived timing and pitch values. */
export function loadProfile(horn, file = profilePath(horn)) {
  const p = derive(validate(JSON.parse(fs.readFileSync(file, 'utf8'))));
  if (p.mode === 'tracks') {
    const all = unpackTracks(fs.readFileSync(tracksPath(file)), p.voices.reduce((sum, v) => sum + v.cycles.length, 0));
    for (const v of p.voices) v.tracks = all.splice(0, v.cycles.length);
  }
  return p;
}

const tracksPath = (file) => file.replace(/\.json$/, '.tracks.bin');

export function derive(p) {
  if (p.mode === 'tracks' && p.loopStartMs === undefined) {
    const duration = p.samples / SR;
    return {...p, oneshot: true, duration, period: duration, loopStart: 0, loopEnd: duration, loopSamples: p.samples, loopStartSample: 0,
      voices: p.voices.map((v) => ({...v, f0: v.hz, cyclesPerLoop: 1}))};
  }
  const loopStart = p.loopStartMs / 1000;
  const loopEnd = p.loopEndMs / 1000;
  const loopSamples = Math.round((p.loopEndMs - p.loopStartMs) * SR / 1000);
  const period = loopSamples / SR;
  return {
    ...p,
    loopStart,
    loopEnd,
    period,
    loopSamples,
    loopStartSample: Math.round(loopStart * SR),
    duration: p.samples / SR,
    voices: p.voices.map((v) => ({...v, f0: v.cyclesPerLoop / period})),
  };
}

const FIELDS = ['horn', 'mode', 'samples', 'loopStartMs', 'loopEndMs', 'outputGainDb', 'flutterHz', 'slowHz', 'analysis', 'limits', 'trackHop', 'voices', 'modes', 'noise'];

/** Writes only the stored fields, with number lists on one line. */
export function saveProfile(p, file = profilePath(p.horn)) {
  const stored = Object.fromEntries(FIELDS.map((f) => [f, p[f]]));
  fs.mkdirSync(path.dirname(file), {recursive: true});
  stored.voices = p.voices.map(({f0, cyclesPerLoop, tracks, ...v}) => (p.oneshot ? v : {cyclesPerLoop, ...v}));
  const rounded = (value, digits) => JSON.parse(JSON.stringify(value, (key, v) => (typeof v === 'number' && key !== 'outputGainDb' ? Number(v.toFixed(digits)) : v)));
  const lines = (v, indent) => {
    if (Array.isArray(v) && !v.some((e) => e && typeof e === 'object' && !Array.isArray(e))) return JSON.stringify(v);
    if (!v || typeof v !== 'object') return JSON.stringify(v);
    const inner = `${indent}  `;
    const items = Array.isArray(v) ? v.map((e) => inner + lines(e, inner))
      : Object.entries(v).map(([k, e]) => `${inner}${JSON.stringify(k)}: ${lines(e, inner)}`);
    return `${Array.isArray(v) ? '[' : '{'}\n${items.join(',\n')}\n${indent}${Array.isArray(v) ? ']' : '}'}`;
  };
  if (p.mode === 'tracks') fs.writeFileSync(tracksPath(file), packTracks(p.voices.flatMap((v) => v.tracks)));
  validate(stored);
  const output = rounded(stored, 3);
  if (p.mode === 'tracks' && p.oneshot) {
    // a hit moved by 1 ms, or a tone 1 Hz off, no longer lines up with the rest of the sound
    output.voices = rounded(stored.voices, 6);
    output.modes = rounded(stored.modes, 6);
  }
  fs.writeFileSync(file, `${lines(output, '')}\n`);
}
