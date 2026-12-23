// Shared signal helpers for the horn synthesizer. Node 22+, no npm packages; decoding needs ffmpeg on PATH.
import {execFileSync, spawnSync} from 'node:child_process';
import fs from 'node:fs';
import path from 'node:path';
import {fileURLToPath} from 'node:url';

export const SR = 44100;
export const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../../..');
export const OUT_DIR = path.join(ROOT, 'build/audio-synth');

export const toDb = (a) => 20 * Math.log10(Math.max(a, 1e-9));
export const fromDb = (d) => 10 ** (d / 20);

/** The recording a horn is matched against. reference.wav wins once master.wav has been replaced by a synth render. */
export function referencePath(horn) {
  const dir = path.join(ROOT, 'audio-src', horn);
  const reference = path.join(dir, 'reference.wav');
  return fs.existsSync(reference) ? reference : path.join(dir, 'master.wav');
}

/** Decodes any audio file to mono 44.1 kHz floats. */
export function load(file) {
  const raw = execFileSync('ffmpeg', ['-v', 'error', '-i', file, '-ac', '1', '-ar', String(SR), '-f', 'f32le', '-'],
    {maxBuffer: 1e8});
  return new Float32Array(raw.buffer.slice(raw.byteOffset, raw.byteOffset + raw.length));
}

/** Writes mono 44.1 kHz 24-bit PCM. Throws instead of clipping. */
export function writeWav(file, x) {
  const size = x.length * 3;
  const b = Buffer.alloc(44 + size);
  b.write('RIFF', 0);
  b.writeUInt32LE(36 + size, 4);
  b.write('WAVEfmt ', 8);
  b.writeUInt32LE(16, 16);
  b.writeUInt16LE(1, 20); // PCM
  b.writeUInt16LE(1, 22); // mono
  b.writeUInt32LE(SR, 24);
  b.writeUInt32LE(SR * 3, 28);
  b.writeUInt16LE(3, 32);
  b.writeUInt16LE(24, 34);
  b.write('data', 36);
  b.writeUInt32LE(size, 40);
  for (let i = 0; i < x.length; i++) {
    if (!(Math.abs(x[i]) < 1)) throw new Error(`${path.basename(file)}: sample ${i} reaches full scale (${x[i]})`);
    b.writeIntLE(Math.round(x[i] * 8388607), 44 + i * 3, 3);
  }
  fs.mkdirSync(path.dirname(file), {recursive: true});
  fs.writeFileSync(file, b);
}

export function rms(x) {
  let sum = 0;
  for (const v of x) sum += v * v;
  return Math.sqrt(sum / x.length);
}

export const peak = (x) => x.reduce((m, v) => Math.max(m, Math.abs(v)), 0);

/** View of x between two times in seconds. */
export const slice = (x, from, to) => x.subarray(Math.round(from * SR), Math.round(to * SR));

/** In-place radix-2 FFT; the length must be a power of two. */
export function fft(re, im) {
  const n = re.length;
  for (let i = 1, j = 0; i < n; i++) {
    let bit = n >> 1;
    for (; j & bit; bit >>= 1) j ^= bit;
    j ^= bit;
    if (i < j) {
      [re[i], re[j]] = [re[j], re[i]];
      [im[i], im[j]] = [im[j], im[i]];
    }
  }
  for (let len = 2; len <= n; len <<= 1) {
    const half = len / 2;
    const cos = new Float64Array(half);
    const sin = new Float64Array(half);
    for (let k = 0; k < half; k++) {
      cos[k] = Math.cos(-2 * Math.PI * k / len);
      sin[k] = Math.sin(-2 * Math.PI * k / len);
    }
    for (let i = 0; i < n; i += len) {
      for (let k = 0; k < half; k++) {
        const a = i + k;
        const b = a + half;
        const r = re[b] * cos[k] - im[b] * sin[k];
        const q = re[b] * sin[k] + im[b] * cos[k];
        re[b] = re[a] - r;
        im[b] = im[a] - q;
        re[a] += r;
        im[a] += q;
      }
    }
  }
}

/** Blackman-Harris amplitude spectrum, scaled so a steady sine reads as its peak amplitude. */
export function spectrum(x) {
  let n = 1;
  while (n < x.length * 2) n <<= 1;
  const re = new Float64Array(n);
  const im = new Float64Array(n);
  let windowSum = 0;
  for (let i = 0; i < x.length; i++) {
    const t = 2 * Math.PI * i / x.length;
    const w = 0.35875 - 0.48829 * Math.cos(t) + 0.14128 * Math.cos(2 * t) - 0.01168 * Math.cos(3 * t);
    re[i] = x[i] * w;
    windowSum += w;
  }
  fft(re, im);
  // enbw: noise bandwidth of the window in bins, needed to turn summed bins into power
  const mag = Float64Array.from({length: n / 2}, (_, i) => 2 * Math.hypot(re[i], im[i]) / windowSum);
  return {hz: SR / n, mag, enbw: 2.004 * n / x.length};
}

/** Integrated loudness of a file. */
export function lufs(file) {
  const log = spawnSync('ffmpeg', ['-nostats', '-i', file, '-af', 'ebur128', '-f', 'null', '-'], {encoding: 'utf8'}).stderr;
  return Number(log.match(/I:\s+(-?[\d.]+) LUFS/g).at(-1).match(/-?[\d.]+/)[0]);
}
