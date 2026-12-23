// node tools/audio/synth/compare.mjs [horn ...]
// Renders each profile, measures it against the reference recording and fails when a limit in the profile is exceeded.
// Also writes listening files and a side-by-side spectrogram to build/audio-synth/.
import {execFileSync} from 'node:child_process';
import path from 'node:path';
import {fft, load, lufs, OUT_DIR, peak, referencePath, rms, slice, spectrum, SR, toDb, writeWav} from './dsp.mjs';
import {hornsFromArgs, loadProfile} from './profile.mjs';
import {render} from './synth.mjs';

const BANDS = 40;

/** Level in 40 mel bands (up to about 12 kHz) per frame, floored at -70 dB. */
function melFrames(x, FRAME, STEP) {
  const frames = [];
  for (let start = 0; start + FRAME <= x.length; start += STEP) {
    const re = Float64Array.from({length: FRAME}, (_, i) => x[start + i] * (.5 - .5 * Math.cos(2 * Math.PI * i / FRAME)));
    const im = new Float64Array(FRAME);
    fft(re, im);
    const power = new Float64Array(BANDS);
    for (let i = 2; i < FRAME / 2; i++) {
      const band = Math.floor(2595 * Math.log10(1 + i * SR / FRAME / 700) / 3300 * BANDS);
      if (band < BANDS) power[band] += re[i] ** 2 + im[i] ** 2;
    }
    frames.push(Array.from(power, (v) => Math.max(-70, 10 * Math.log10(v / (FRAME * FRAME / 16) + 1e-12))));
  }
  return frames;
}

/** Mean absolute difference in dB between two equally long lists of mel frames. */
function distance(a, b) {
  let sum = 0;
  for (let i = 0; i < a.length; i++) for (let j = 0; j < BANDS; j++) sum += Math.abs(a[i][j] - b[i][j]);
  return sum / a.length / BANDS;
}

const averageFrame = (frames) => [Array.from({length: BANDS}, (_, j) =>
  10 * Math.log10(frames.reduce((a, f) => a + 10 ** (f[j] / 10), 0) / frames.length))];

function centroid(x) {
  const s = spectrum(x);
  let weighted = 0;
  let total = 0;
  s.mag.forEach((v, i) => {
    weighted += v * v * i * s.hz;
    total += v * v;
  });
  return weighted / total;
}

function concat(...parts) {
  const out = new Float32Array(parts.reduce((a, p) => a + p.length, 0));
  let at = 0;
  for (const p of parts) {
    out.set(p, at);
    at += p.length;
  }
  return out;
}

/**
 * Largest drop around the loop end, in dB: how far the synth falls below both sounds it blends there,
 * the recording at that moment and the recording one loop earlier. A listener hears it as a glitch.
 */
function loopEndDrop(x, y, p) {
  const level = (s, t) => toDb(rms(slice(s, t - .02, t + .02)));
  let drop = 0;
  for (let t = p.loopEnd - .15; t <= p.loopEnd + .15; t += .01) {
    drop = Math.max(drop, Math.min(level(x, t), level(x, t - p.period)) - level(y, t));
  }
  return drop;
}

let failed = false;
for (const horn of hornsFromArgs()) {
  const p = loadProfile(horn);
  const file = (suffix) => path.join(OUT_DIR, `${horn}${suffix}`);
  const x = load(referencePath(horn));
  const {mix: y, voices} = render(p);
  writeWav(file('.wav'), y);
  if (voices.length > 1) voices.forEach((v, i) => writeWav(file(`_voice${i + 1}.wav`), v));

  const oneshot = Boolean(p.oneshot);
  const [frameSize, STEP] = oneshot ? [1024, 128] : [2048, 512];
  const a = melFrames(x, frameSize, STEP);
  const b = melFrames(y, frameSize, STEP);
  const frame = (t) => Math.min(a.length, Math.round(t * SR / STEP));
  const [ls, le] = [frame(p.loopStart), frame(p.loopEnd)];
  const part = (from, to) => distance(a.slice(from, to), b.slice(from, to));
  const half = frame((p.loopStart + p.loopEnd) / 2) - ls;
  const steady = (s) => slice(s, p.loopStart + .2, p.loopEnd - .1);
  let seam = 0; // the 40 ms before the loop start must equal the 40 ms before the loop end
  for (let i = p.loopStartSample - 1764; i < p.loopStartSample; i++) seam = Math.max(seam, Math.abs(y[i] - y[i + p.loopSamples]));
  const [cx, cy] = [centroid(steady(x)), centroid(steady(y))];
  const early = frame(p.loopStart + .1);

  const loudness = Math.abs(lufs(referencePath(horn)) - lufs(file('.wav')));
  const results = oneshot ? {
    wholeDb: part(0, a.length),
    averageSpectrumDb: distance(averageFrame(a), averageFrame(b)),
    centroidPercent: Math.abs(centroid(y) / centroid(x) - 1) * 100,
    levelDb: Math.abs(toDb(rms(y) / rms(x))),
  } : {
    sustainDb: part(ls, le),
    attackDb: part(0, ls),
    releaseDb: part(le, a.length),
    averageSpectrumDb: distance(averageFrame(a.slice(early, le)), averageFrame(b.slice(early, le))),
    centroidPercent: Math.abs(cy / cx - 1) * 100,
    loudnessLu: loudness,
    seamDb: toDb(seam / peak(y)),
    loopEndDropDb: loopEndDrop(x, y, p),
  };
  console.log(`\n${horn}`);
  for (const [name, value] of Object.entries(results)) {
    const ok = !(value > (p.limits[name] ?? Infinity));
    failed ||= !ok;
    console.log(`  ${name.padEnd(18)} ${value.toFixed(2).padStart(8)}  limit ${String(p.limits[name]).padStart(5)}  ${ok ? 'ok' : 'FAIL'}`);
  }
  if (!oneshot) console.log(`  reference against itself, sustain halves: ${distance(a.slice(ls, ls + half), a.slice(ls + half, ls + 2 * half)).toFixed(2)} dB`);
  if (!oneshot) console.log(`  steady level ${toDb(rms(steady(x))).toFixed(2)} -> ${toDb(rms(steady(y))).toFixed(2)} dBFS, centroid ${cx.toFixed(0)} -> ${cy.toFixed(0)} Hz, peak ${toDb(peak(x)).toFixed(1)} -> ${toDb(peak(y)).toFixed(1)} dBFS`);

  writeWav(file('_AB.wav'), concat(x, new Float32Array(Math.round(.7 * SR)), y));
  execFileSync('ffmpeg', ['-v', 'error', '-y', '-i', file('_AB.wav'), '-lavfi',
    'showspectrumpic=s=1200x500:legend=0:scale=log:stop=9000:drange=80', file('_AB.png')]);
  if (oneshot) continue;
  const loopEndSample = p.loopStartSample + p.loopSamples;
  const loop = y.subarray(p.loopStartSample, loopEndSample);
  writeWav(file('_loop_x4.wav'), concat(y.subarray(0, p.loopStartSample), loop, loop, loop, loop, y.subarray(loopEndSample)));
}
process.exitCode = failed ? 1 : 0;
