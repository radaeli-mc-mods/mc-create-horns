// Makes a deep horn sound loud on ears and small speakers without changing its character. The middle range is made out
// of the horn's own low tones (soft clipping, as in an overdriven speaker), so it swells and shakes along with them.
// Raising the harmonics of the profile instead sounds shrill and robotic.
import {SR, fft, fromDb, peak, rms, toDb} from './dsp.mjs';

const LOW_HZ = 400; // tones below this feed the new middle range
const MIDS_HZ = 260; // the new range starts here
const RUMBLE_HZ = 70; // below this only headphones play anything, and it eats the room the mids need
const LEAN = 0.25; // off-centre clipping, for even harmonics as well as odd ones
const CEILING = 0.85;
const LIMITER = Math.floor(0.005 * SR); // samples

const highPass = (hz, order) => (f) => 1 / Math.sqrt(1 + (hz / Math.max(f, .1)) ** (2 * order));
const lowPass = (hz, order) => (f) => 1 / Math.sqrt(1 + (f / hz) ** (2 * order));

/** Filter without delay. */
function filter(x, response) {
  let n = 1;
  while (n < x.length + 8192) n <<= 1;
  const re = new Float64Array(n);
  const im = new Float64Array(n);
  re.set(x);
  fft(re, im);
  for (let i = 0; i < n; i++) {
    const g = response(Math.min(i, n - i) * SR / n);
    re[i] *= g;
    im[i] *= -g; // conjugate: the forward transform then runs backwards
  }
  fft(re, im);
  return Float64Array.from({length: x.length}, (_, i) => re[i] / n);
}

/** Loudest sample within LIMITER samples of each one. */
function loudestAround(x) {
  const out = new Float64Array(x.length);
  const queue = new Int32Array(x.length); // positions of falling levels, loudest first
  let first = 0;
  let last = 0;
  for (let i = 0, next = 0; i < x.length; i++) {
    for (; next < x.length && next <= i + LIMITER; next++) {
      while (last > first && Math.abs(x[queue[last - 1]]) <= Math.abs(x[next])) last--;
      queue[last++] = next;
    }
    while (queue[first] < i - LIMITER) first++;
    out[i] = Math.abs(x[queue[first]]);
  }
  return out;
}

/** Turns peaks down smoothly instead of cutting them off. */
function limit(x) {
  const wanted = loudestAround(x).map((top) => Math.min(1, CEILING / Math.max(top, 1e-9)));
  const window = Float64Array.from({length: LIMITER}, (_, k) => .5 - .5 * Math.cos(2 * Math.PI * k / (LIMITER - 1)));
  const sum = window.reduce((a, b) => a + b, 0);
  const half = LIMITER >> 1;
  let lastCut = -Infinity; // last sample seen that has to be turned down
  let ahead = 0;
  return Float64Array.from(x, (v, i) => {
    for (; ahead < x.length && ahead <= i + half; ahead++) if (wanted[ahead] < 1) lastCut = ahead;
    if (lastCut < i - half) return v; // nothing to turn down around here
    let g = 0;
    for (let k = 0; k < LIMITER; k++) g += window[k] * wanted[Math.min(x.length - 1, Math.max(0, i + k - half))];
    return Math.max(-CEILING, Math.min(CEILING, v * g / sum));
  });
}

function join(...parts) {
  const out = new Float64Array(parts.reduce((n, p) => n + p.length, 0));
  let at = 0;
  for (const p of parts) {
    out.set(p, at);
    at += p.length;
  }
  return out;
}

/** Runs `fn` over every clip next to the ones it is heard with, so the clips still join and the loop still repeats. */
function withNeighbours({start, loop, end}, overlap, fn) {
  const n = loop.length;
  return {
    start: fn(join(start, loop.subarray(overlap % n), loop)).slice(0, start.length),
    loop: fn(join(loop, loop, loop)).slice(n, 2 * n),
    end: fn(join(loop, end)).slice(n),
  };
}

/**
 * @param clips  start, loop and end of a held horn
 * @param mix    strength of the new range next to the horn itself
 * @param drive  how hard the low tones are clipped
 * @param top    where the new range fades out, in Hz
 * @param level  loudness of the loop before limiting, in dBFS RMS
 * @param overlap samples of the loop at the end of the start clip
 */
export function addMids(clips, {mix, drive, top, level}, overlap = 0) {
  const mids = (f) => highPass(MIDS_HZ, 3)(f) * lowPass(top, 2)(f);
  const lows = (x) => filter(x, lowPass(LOW_HZ, 2));
  const loops = lows(join(clips.loop, clips.loop, clips.loop));
  const loudest = peak(loops);
  const clip = (x) => filter(x.map((v) => Math.tanh(drive * (v / loudest + LEAN))), mids);
  const amount = mix * rms(clips.loop) / rms(clip(loops));
  const mixed = withNeighbours(clips, overlap, (x) => {
    const added = clip(lows(x));
    return filter(x, highPass(RUMBLE_HZ, 2)).map((v, i) => v + amount * added[i]);
  });
  const gain = fromDb(level) / rms(mixed.loop);
  const cutDb = Math.max(0, toDb(peak(mixed.loop) * gain / CEILING));
  return {clips: withNeighbours(mixed, overlap, (x) => limit(x.map((v) => v * gain))), cutDb};
}
