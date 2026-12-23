// Partial tracks: how the level and phase of every partial really move, measured from a recording.
// A partial is rebuilt as carrier(hz) x track(t), so partials keep moving together the way they do in the recording.
import {SR} from './dsp.mjs';

/** Catmull-Rom weights for the four points around a position between points 1 and 2. */
function weights(f) {
  const f2 = f * f;
  const f3 = f2 * f;
  return [(-f3 + 2 * f2 - f) / 2, (3 * f3 - 5 * f2 + 2) / 2, (-3 * f3 + 4 * f2 + f) / 2, (f3 - f2) / 2];
}

/** Adds scale x track x carrier to `out`. Track points are `hop` samples apart. */
export function addPartial(out, hz, track, hop, scale = 1) {
  const {re, im} = track;
  const table = Array.from({length: hop}, (_, i) => weights(i / hop));
  const step = 2 * Math.PI * hz / SR;
  const at = (a, i) => a[Math.min(a.length - 1, Math.max(0, i))];
  for (let k = 0; k * hop < out.length; k++) {
    const r = [at(re, k - 1), at(re, k), at(re, k + 1), at(re, k + 2)];
    const q = [at(im, k - 1), at(im, k), at(im, k + 1), at(im, k + 2)];
    if (!r[0] && !r[1] && !r[2] && !r[3] && !q[1] && !q[2]) continue;
    for (let i = 0; i < hop && k * hop + i < out.length; i++) {
      const w = table[i];
      const a = w[0] * r[0] + w[1] * r[1] + w[2] * r[2] + w[3] * r[3];
      const b = w[0] * q[0] + w[1] * q[1] + w[2] * q[2] + w[3] * q[3];
      const p = step * (k * hop + i);
      out[k * hop + i] += scale * (a * Math.cos(p) - b * Math.sin(p));
    }
  }
}

/** Complex level of x at `hz` every `hop` samples, averaged with a Hann window. */
function demodulate(x, hz, hop, window) {
  const n = Math.ceil(x.length / hop) + 1;
  const re = new Float64Array(n);
  const im = new Float64Array(n);
  const step = 2 * Math.PI * hz / SR;
  const c = new Float64Array(x.length);
  const s = new Float64Array(x.length);
  for (let i = 0; i < x.length; i++) {
    c[i] = x[i] * Math.cos(step * i);
    s[i] = -x[i] * Math.sin(step * i);
  }
  const half = window.length >> 1;
  for (let k = 0; k < n; k++) {
    const first = k * hop - half;
    let a = 0;
    let b = 0;
    for (let j = Math.max(0, -first); j < window.length && first + j < x.length; j++) {
      a += c[first + j] * window[j];
      b += s[first + j] * window[j];
    }
    re[k] = a;
    im[k] = b;
  }
  return {re, im};
}

/**
 * Splits a recording into partials at the given frequencies plus a rest. Each pass measures what is still left at
 * every frequency and moves it from the rest to that partial, so close partials are not counted twice.
 * `gates` optionally limits a partial to [from, to] seconds.
 */
export function measureTracks(x, freqs, {hop, windowSeconds, passes = 4, gates}) {
  const length = Math.round(windowSeconds * SR) | 1;
  const window = Float64Array.from({length}, (_, i) => (.5 - .5 * Math.cos(2 * Math.PI * (i + .5) / length)) * 4 / length);
  const rest = Float64Array.from(x);
  const tracks = freqs.map(() => null);
  for (let pass = 0; pass < passes; pass++) {
    freqs.forEach((hz, j) => {
      const delta = demodulate(rest, hz, hop, window);
      const gate = gates?.[j];
      if (gate) {
        for (let k = 0; k < delta.re.length; k++) {
          if (k * hop < gate[0] * SR || k * hop > gate[1] * SR) delta.re[k] = delta.im[k] = 0;
        }
      }
      addPartial(rest, hz, delta, hop, -1);
      if (!tracks[j]) tracks[j] = delta;
      else for (let k = 0; k < delta.re.length; k++) {
        tracks[j].re[k] += delta.re[k];
        tracks[j].im[k] += delta.im[k];
      }
    });
  }
  return {tracks, rest};
}

const LOOP_BLEND = 0.15; // seconds before the loop end in which a track moves onto its own start

/**
 * Makes a track repeat over the loop: its phase is turned gradually so the loop end lines up with the loop start,
 * then the last 150 ms blend into what came before the loop start. After the loop end it blends back to the recording.
 */
export function closeTrack({re, im}, {loopStartSample, loopSamples}, hop) {
  const seconds = hop / SR;
  const read = (a, k) => {
    const i = Math.floor(k);
    const w = weights(k - i);
    return [-1, 0, 1, 2].reduce((sum, d, n) => sum + w[n] * a[Math.min(a.length - 1, Math.max(0, i + d))], 0);
  };
  const start = loopStartSample / hop;
  const length = loopSamples / hop;
  let a = 0;
  let b = 0;
  for (let d = -10; d <= 10; d++) {
    const [r0, i0] = [read(re, start + d), read(im, start + d)];
    const [r1, i1] = [read(re, start + length + d), read(im, start + length + d)];
    a += r1 * r0 + i1 * i0;
    b += i1 * r0 - r1 * i0;
  }
  const turn = -Math.atan2(b, a);
  const turned = {re: new Float64Array(re.length), im: new Float64Array(re.length)};
  re.forEach((_, k) => {
    const p = turn * Math.min(1, Math.max(0, (k - start) / length));
    turned.re[k] = re[k] * Math.cos(p) - im[k] * Math.sin(p);
    turned.im[k] = re[k] * Math.sin(p) + im[k] * Math.cos(p);
  });
  const blend = LOOP_BLEND / seconds;
  const end = start + length;
  const out = {re: turned.re.slice(), im: turned.im.slice()};
  // Blend level and phase separately. Adding the two tracks would cancel them wherever they drift out of step,
  // which is heard as a short drop. The phase difference is followed outwards from the loop end, where it is smallest.
  const blendFrom = (first, step) => {
    let before = 0;
    for (let k = first; Math.abs(k - end) < blend && k < re.length; k += step) {
      const distance = (k - end) / blend;
      // fully on the loop's own start from 50 ms before the end (the pipeline blends 40 ms) until the end itself
      // and three points further, because the interpolation of the last samples reads them
      const own = distance <= 0 ? Math.min(1, (1 + distance) * 1.5) : Math.min(1, 1 - distance + 3 / blend);
      const mix = own * own * (3 - 2 * own);
      const [r0, i0] = [turned.re[k], turned.im[k]];
      const [r1, i1] = [read(turned.re, k - length), read(turned.im, k - length)];
      let apart = Math.atan2(i1 * r0 - r1 * i0, r1 * r0 + i1 * i0);
      apart += 2 * Math.PI * Math.round((before - apart) / (2 * Math.PI));
      before = apart;
      const level = Math.sqrt((r0 * r0 + i0 * i0) * (1 - mix) + (r1 * r1 + i1 * i1) * mix);
      const phase = Math.atan2(i0, r0) + apart * mix;
      out.re[k] = level * Math.cos(phase);
      out.im[k] = level * Math.sin(phase);
    }
  };
  blendFrom(Math.floor(end), -1);
  blendFrom(Math.floor(end) + 1, 1);
  return out;
}

/** Tracks as 16-bit pairs, each scaled to its own peak: [float32 peak, re, im, re, im, ...] per partial. */
export function packTracks(tracks) {
  const n = tracks[0].re.length;
  const buffer = Buffer.alloc(tracks.length * (4 + n * 4));
  tracks.forEach(({re, im}, j) => {
    const at = j * (4 + n * 4);
    let top = 1e-9;
    for (let k = 0; k < n; k++) top = Math.max(top, Math.abs(re[k]), Math.abs(im[k]));
    buffer.writeFloatLE(top, at);
    const scale = 32767 / buffer.readFloatLE(at) * .9999;
    for (let k = 0; k < n; k++) {
      buffer.writeInt16LE(Math.round(re[k] * scale), at + 4 + k * 4);
      buffer.writeInt16LE(Math.round(im[k] * scale), at + 6 + k * 4);
    }
  });
  return buffer;
}

export function unpackTracks(buffer, count) {
  const n = (buffer.length / count - 4) / 4;
  if (!Number.isInteger(n)) throw new Error('track file does not match the number of partials');
  return Array.from({length: count}, (_, j) => {
    const at = j * (4 + n * 4);
    const scale = buffer.readFloatLE(at) / 32767 / .9999;
    return {
      re: Float64Array.from({length: n}, (_v, k) => buffer.readInt16LE(at + 4 + k * 4) * scale),
      im: Float64Array.from({length: n}, (_v, k) => buffer.readInt16LE(at + 6 + k * 4) * scale),
    };
  });
}
