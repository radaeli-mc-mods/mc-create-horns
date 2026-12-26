// node tools/audio/synth/air.mjs [horn ...]
// How much flowing air is in the clips that the mod ships, at every note. Steam, compressed air and whistle horns have
// to sound full of air like steam_chime_whistle: exits with an error when one of them, or a named horn, does not.
// AirFlowTest measures the same in the test suite. How to get there: README.md, "Full of air".
import fs from 'node:fs';
import path from 'node:path';
import {fileURLToPath} from 'node:url';
import {ROOT, SR, fft, load} from './dsp.mjs';
import {partialRatio} from './synth.mjs';

/** The horns that sound by blowing steam or compressed air. New ones go here and in AirFlowTest. */
const BLOWN = ['steam_chime_whistle', 'ocean_liner_whistle', 'british_whistle', 'truck_airhorn', 'diesel_train_horn', 'airship_tyfon', 'ship_foghorn'];

/** The noise in the profile of steam_chime_whistle against its tones, in dB as heard. */
export const REFERENCE_NOISE_DB = -11.5;

/** Least level against the tones, in dB. The clips of the reference have -11.2 to -7.6 of air and -14.9 to -10.7 of hiss. */
const LEAST = {
  air: -13, // everything between the tones
  hiss: -16, // the part of it above HISS_HZ
};
const HISS_HZ = 1400;
const NOTES = 25;
const BANDS_PER_OCTAVE = 12;

const CLIPS = path.join(ROOT, 'shared/src/main/resources/assets/create_horns/sounds/horns');

/** Power of the A weighting: close to how loud a frequency is heard. */
function audible(hz) {
  const f = hz * hz;
  const gain = 12194 ** 2 * f * f / ((f + 20.6 ** 2) * Math.sqrt((f + 107.7 ** 2) * (f + 737.9 ** 2)) * (f + 12194 ** 2));
  return (gain * 1.2589) ** 2;
}

const powerDb = (power) => 10 * Math.log10(power + 1e-15);
const total = (list) => list.reduce((sum, v) => sum + v, 0);

/** The noise of a statistical profile against its tones in the loop, in dB as heard. */
export function noiseDb(p) {
  const tones = p.voices.flatMap((v) => v.amp.map((db, i) => audible(v.f0 * partialRatio(v, i + 1)) * 10 ** (db / 10) / 2 * (1 + v.flutter[i] ** 2)));
  return powerDb(total(p.noise.bands.map(([hz, db]) => audible(hz) * 10 ** (db / 10))) / total(tones));
}

/** What lies between the tones of a loop clip, against the tones, in dB as heard. */
function measure(clip) {
  const n = 1 << 16;
  if (clip.length < n) throw new Error('loop too short to measure');
  const re = Float64Array.from({length: n}, (_, i) => clip[i] * (.5 - .5 * Math.cos(2 * Math.PI * i / n)));
  const im = new Float64Array(n);
  fft(re, im);
  const power = Float64Array.from({length: n / 2}, (_, i) => (re[i] ** 2 + im[i] ** 2) * audible(i * SR / n));
  const bin = (hz) => Math.ceil(hz * n / SR);
  let all = 0;
  let air = 0;
  let hiss = 0;
  for (let hz = 60; hz < 16000; hz *= 2 ** (1 / BANDS_PER_OCTAVE)) {
    const band = power.slice(bin(hz), bin(hz * 2 ** (1 / BANDS_PER_OCTAVE))).sort();
    if (!band.length) continue;
    // a tone fills few of the bins, so the middle one is air; the mean of noise is its median / ln 2
    const between = band[band.length >> 1] / Math.LN2 * band.length;
    all += total(band);
    air += between;
    if (hz >= HISS_HZ) hiss += between;
  }
  return {air: powerDb(air / (all - air)), hiss: powerDb(hiss / (all - air))};
}

if (process.argv[1] === fileURLToPath(import.meta.url)) {
  const args = process.argv.slice(2);
  for (const horn of args.length ? args : BLOWN) {
    const clip = (note) => path.join(CLIPS, horn, `${note}_loop.ogg`);
    if (!fs.existsSync(clip(0))) throw new Error(`${horn}: no horn with a loop has this name`);
    const notes = Array.from({length: NOTES}, (_, note) => measure(load(clip(note))));
    const range = (key) => [Math.min(...notes.map((q) => q[key])), Math.max(...notes.map((q) => q[key]))];
    const dry = Object.keys(LEAST).filter((key) => range(key)[0] < LEAST[key]);
    console.log(`${dry.length ? 'DRY' : 'ok '} ${horn}: ${Object.keys(LEAST).map((key) => `${key} ${range(key).map((v) => v.toFixed(1)).join(' to ')} dB`).join(', ')}`);
    if (dry.length) process.exitCode = 1;
  }
}
