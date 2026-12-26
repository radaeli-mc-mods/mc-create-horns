// node tools/audio/synth/drafts.mjs [horn | horn/variant ...]
// Variants of the horns that have no sound yet, written from the measurements in docs/sintese-novas-horns.md.
// The references are real scenes with crowd, engine and echo, so analyze.mjs would copy those into the horn.
// Writes build/audio-synth/drafts/<horn>-<variant>.json and .wav. Nothing here is a profile of the mod yet.
import path from 'node:path';
import {fileURLToPath} from 'node:url';
import {REFERENCE_NOISE_DB, noiseDb} from './air.mjs';
import {OUT_DIR, SR, fromDb, peak, rms, slice, toDb, writeWav} from './dsp.mjs';
import {derive, loadProfile, saveProfile} from './profile.mjs';
import {render} from './synth.mjs';

export const DRAFT_DIR = path.join(OUT_DIR, 'drafts');
const LOOP_RMS_DB = -15;
const MAX_PEAK_DB = -1;
const SILENT_DB = -120;

/** Air noise from [Hz, dB per third of an octave]. */
const air = (bands, attack, release) => ({seed: 99, bands, attack, release});

/**
 * Air like in steam_chime_whistle, the reference of every steam, air and whistle horn (README, "Full of air"). The
 * bands of the noise only say how it is spread: it is moved to the level that the reference has against its tones.
 */
function fullOfAir(p) {
  const change = REFERENCE_NOISE_DB - noiseDb(derive(p));
  return {...p, noise: {...p.noise, bands: p.noise.bands.map(([hz, db]) => [hz, db + change])}};
}

/** Harmonics shaken by the air: the first by `first`, the others more and more up to `last`. */
const breathing = (count, first, last) => Array.from({length: count}, (_, i) => first + (last - first) * i / (count - 1));

// --- Jericho: one rotor, five pulses per turn. The voice sits on the shaft, so the tone is harmonics 5, 10, 15... ---

const SIREN_TONE = [-3, -3, 0, -1, -6, -8, -10, -10, -12, -15, -17, -18, -18, -19, -21, -22, -24, -26, -28, -30];
// shaft harmonics of the clean recording, as multiples of the tone, against its strongest harmonic
const SHAFT = {.8: -43, 1.2: -49, 1.8: -40, 2.2: -43, 2.4: -42, 2.6: -43, 2.8: -36, 3.4: -40, 3.8: -38, 4.2: -33, 4.4: -44, 4.8: -38,
  5.2: -36, 5.6: -43, 6.2: -39, 6.4: -34, 7.2: -41, 7.4: -43, 8.2: -40, 8.8: -44, 9.2: -44};
// the dive recording: every turn of the shaft is heard, almost without its fundamental
const DIVE = [-10, -6, -4, -1, 0, -3, -3, -5, -4, -5, -7, -7, -11, -11, -15, -16, -18, -19, -21, -23, -26, -26, -28, -29];

const cleanSiren = Array.from({length: 100}, (_, i) => ((i + 1) % 5 ? SHAFT[(i + 1) / 5] ?? (i < 50 ? -50 : SILENT_DB) : SIREN_TONE[(i + 1) / 5 - 1]));
/**
 * Siren at a shaft speed. `growl` raises the measured shaft tones, `dive` is how far below the tone the series of the
 * dive recording sits, and `soften` is the cut in dB per octave above 900 Hz: the recorded siren is shrill up close.
 */
const siren = (shaftHz, growl, dive, soften) => cleanSiren.map((db, i) => {
  const level = (i + 1) % 5 ? Math.max(db + growl, (DIVE[i] ?? SILENT_DB) - dive) : db;
  return level - soften * Math.max(0, Math.log2((i + 1) * shaftHz / 900));
});
/**
 * The recorded siren has most of its energy at 1.4-3.6 kHz and sounds like the vowel "i". This is an open "e": led by
 * its first resonance, with a gap near 1.1 kHz, a weaker second resonance, and little above that.
 * [Hz, dB, width in octaves]
 */
const RESONANCES = [[580, 9, .5], [1150, -6, .3], [1800, 4, .25]];
const openE = (hz) => RESONANCES.reduce((sum, [at, db, width]) => sum + db * Math.exp(-((Math.log2(hz / at) / width) ** 2)), 0)
  - 18 * Math.max(0, Math.log2(hz / 2050));

/**
 * The harmonics line up once per turn, so that the growl beats instead of blurring. The game crossfades 3 ticks of the
 * clips, in step but only as long as both have the same pitch: nothing moves from 1.8 s on, nor in the first 200 ms of
 * the end. The jitter is small for the same reason: it adds up to a drift against the end clip.
 */
function jericho() {
  const cyclesPerLoop = 328; // 82 turns per second: HornDefinitions repeats this number
  const amp = siren(cyclesPerLoop / 4, 17, 6, 3).map((db, i) => db + openE((i + 1) * cyclesPerLoop / 4));
  const attack = [[0, -50], [.1, -30], [.3, -18], [.55, -11], [.9, -6], [1.35, -2], [1.8, 0]];
  const release = [[0, 0], [.2, 0], [.5, -1.5], [1, -6], [1.5, -12], [2, -20], [2.4, -30], [2.7, -46]];
  const bright = (extra) => ({slowDb: .4, attack: attack.map(([t, db]) => [t, db * (1 + extra)]), release: release.map(([t, db]) => [t, db * (1 + extra)])});
  const third = Math.floor(amp.length / 3);
  return {
    samples: Math.round(8.75 * SR), loopStartMs: 2000, loopEndMs: 6000, flutterHz: 8, slowHz: .8,
    voices: [{
      cyclesPerLoop, seed: 11, jitterHz: 3, jitterCents: .2,
      glide: [[0, -1200], [.45, -860], [.9, -510], [1.35, -180], [1.65, -35], [1.8, 0]],
      releaseGlide: [[0, 0], [.2, 0], [.35, -20], [.55, -70], [1.2, -300], [2.2, -720], [2.7, -930]],
      bands: [{k: [1, third], ...bright(0)}, {k: [third + 1, 2 * third], ...bright(.15)}, {k: [2 * third + 1, amp.length], ...bright(.3)}],
      amp, flutter: amp.map(() => .06), phase: amp.map(() => Math.PI / 2),
    }],
    noise: air([[100, -60], [250, -46], [500, -42], [1000, -41], [2000, -43], [4000, -47], [8000, -54], [12000, -62]], attack, release),
  };
}

// --- Ocean liner: two bells measured, a third one is ours ---

const LINER_LOW = [0, -10, -3, -8, -22, -22, -24, -23, -30, -34, -38, -42];
const LINER_HIGH = [1, -9, -4, -9, -17, -9, -24, -25, -31, -31, -33, -38, -42, -46];
const LINER_MID = LINER_LOW.map((db, i) => (db + LINER_HIGH[i]) / 2 - 9);

/**
 * The bells are 14:17:20, within 3 cents of the measured pitches, so that all of them repeat 33 times per loop and the
 * game can line its clips up (HornDefinitions.pulse).
 */
const LINER_BEATS = 33;

/** Steam first, then the low bell, then the other two, with the pitch rising and the upper harmonics last. */
function liner() {
  const rise = [[0, -60], [.045, -38], [.18, -22], [.36, -12], [.54, -6], [.72, -2.5], [.9, 0]];
  const later = [[0, -60], [.11, -40], [.25, -23], [.43, -11], [.61, -4.5], [.77, -1.5], [.9, 0]];
  const release = [[0, 0], [.04, -1], [.1, -5], [.25, -20], [.5, -32], [.9, -44], [1.4, -62]];
  const bell = (ratio, seed, amp, attack, upperRelease, flutter) => ({
    cyclesPerLoop: ratio * LINER_BEATS, seed, jitterHz: 3, jitterCents: .3,
    glide: [[0, -160], [.18, -110], [.4, -45], [.63, -8], [.9, 0]],
    bands: [{k: [1, 1], slowDb: .5, attack, release},
      {k: [2, amp.length], slowDb: .5, attack: attack.map(([t, db]) => [t, db * 1.25]), release: release.map(([t, db]) => [t, db * upperRelease])}],
    amp, flutter,
  });
  return fullOfAir({
    samples: Math.round(6.05 * SR), loopStartMs: 1100, loopEndMs: 4600, flutterHz: 14, slowHz: .8,
    voices: [bell(14, 11, LINER_LOW, rise, 1.2, breathing(12, .1, .6)),
      bell(20, 12, LINER_HIGH, later, 1.2, breathing(14, .1, .6)),
      bell(17, 13, LINER_MID, later, 1.2, breathing(12, .1, .6))],
    // reaches lower than the reference, because these bells do
    noise: air([[100, -44], [160, -36], [250, -30], [400, -26], [630, -23], [1000, -21.5], [1600, -21], [2500, -22.5], [4000, -25],
      [6400, -29], [10000, -34], [12800, -40]],
      [[0, -54], [.045, -31], [.18, -16], [.36, -8], [.54, -4], [.72, -1.5], [.9, 0]], [[0, 0], [.04, -1], [.1, -5], [.25, -19], [.5, -32], [.9, -46], [1.4, -62]]),
  });
}

// --- British: the 909 Hz whistle is measured, the low one is ours ---
// The two are exactly 6:5, so that both repeat 455 times per loop and the game can line its clips up (HornDefinitions.pulse).

const BRITISH = [0, -20, -15, -18, -23, -29, -34, -35];

function british() {
  const release = [[0, 0], [.03, -6], [.08, -22], [.2, -34], [.4, -48], [.6, -62]];
  const whistle = (cyclesPerLoop, seed, late) => {
    const at = (points) => [[0, points[0][1]], ...points.map(([t, v]) => [t + late, v]).filter(([t]) => t > 0)];
    return {
      cyclesPerLoop, seed, jitterHz: 3, jitterCents: .3,
      glide: at([[0, -250], [.1, -185], [.2, -100], [.3, -50], [.4, -17], [.6, 0]]),
      bands: [{k: [1, 1], slowDb: .3, attack: at([[0, -60], [.03, -18], [.06, -4], [.15, -2], [.35, 0]]), release},
        {k: [2, 8], slowDb: .5, attack: at([[0, -65], [.03, -30], [.08, -14], [.2, -8], [.35, -4], [.6, 0]]), release: release.map(([t, db]) => [t, db * 1.2])}],
      amp: BRITISH, flutter: breathing(8, .2, .8),
    };
  };
  return fullOfAir({
    samples: Math.round(4.45 * SR), loopStartMs: 800, loopEndMs: 3800, flutterHz: 25, slowHz: .8,
    voices: [whistle(6 * 455, 11, 0), whistle(5 * 455, 12, .04)],
    // the spread of the reference, a quarter of an octave up like the tones
    noise: air([[240, -41], [480, -29], [750, -26], [1200, -21.5], [1500, -19.5], [2400, -20.5], [3800, -23.5], [6000, -24.5], [7600, -27],
      [9500, -29], [12800, -36]],
      [[0, -34], [.03, -12], [.06, -2], [.1, 1], [.3, 1], [.6, 0]], [[0, 0], [.03, -6], [.08, -20], [.2, -32], [.4, -47], [.6, -62]]),
  });
}

export const DRAFTS = {
  jericho_siren: {
    e_aberto: {name: 'Uivo em "é"', build: jericho}, // chosen
  },
  ocean_liner_whistle: {
    tres_medio: {name: 'Três sinos, início médio', build: liner}, // chosen
  },
  british_whistle: {
    dois: {name: 'Os dois tubos', build: () => british()}, // chosen
  },
};

export const draftPath = (horn, variant) => path.join(DRAFT_DIR, `${horn}-${variant}.json`);

/**
 * How often everything in the sound repeats per loop, for PulseLock. The voices are whole multiples of it, and
 * HornDefinitions.pulse is the same number per second.
 */
export const BEATS = {jericho_siren: 328, ocean_liner_whistle: LINER_BEATS, british_whistle: 455};

/** Builds, levels and saves one variant. Returns the loaded profile and its sound. */
export function draft(horn, variant) {
  const p = {horn: `${horn}-${variant}`, outputGainDb: 0, analysis: {}, limits: {}, ...DRAFTS[horn][variant].build()};
  const file = draftPath(horn, variant);
  saveProfile(p, file); // the file holds rounded numbers, so the sound is made from it
  const {mix} = render(loadProfile(p.horn, file));
  const loop = slice(mix, p.loopStartMs / 1000, p.loopEndMs / 1000);
  p.outputGainDb = Math.min(LOOP_RMS_DB - toDb(rms(loop)), MAX_PEAK_DB - toDb(peak(mix)));
  saveProfile(p, file);
  const sound = mix.map((v) => v * fromDb(p.outputGainDb));
  writeWav(file.replace(/json$/, 'wav'), sound);
  return {p: loadProfile(p.horn, file), mix: sound};
}

if (process.argv[1] === fileURLToPath(import.meta.url)) {
  const args = process.argv.slice(2);
  for (const arg of args.length ? args : Object.keys(DRAFTS)) {
    const [horn, one] = arg.split('/');
    for (const variant of one ? [one] : Object.keys(DRAFTS[horn])) {
      const {p, mix} = draft(horn, variant);
      console.log(`${p.horn}: ${p.voices.map((v) => `${v.f0.toFixed(1)} Hz`).join(', ')}, peak ${toDb(peak(mix)).toFixed(1)} dBFS, loop ${toDb(rms(slice(mix, p.loopStart, p.loopEnd))).toFixed(1)} dBFS`);
    }
  }
}
