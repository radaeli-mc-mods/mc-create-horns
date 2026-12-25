// One press of a horn, put together the way HornVoice does it in the game: start -> loop -> end as separate clips,
// 3 ticks of equal-power crossfade between them, and notes made by changing the playback speed.
import fs from 'node:fs';
import path from 'node:path';
import {ROOT, SR, load, lufs, writeWav} from './dsp.mjs';
import {render} from './synth.mjs';

const TICK = 0.05;
const CROSSFADE_TICKS = 3;
/** Written by build_sounds.py. The mod no longer ships these: they say how loud each horn should be. */
const SOUNDS = path.join(ROOT, 'targets/1.21.1/neoforge/src/showcase/resources/assets/create_horns_showcase/sounds/recorded');

/** startTicks from HornDefinitions, so the hand-over happens at the same moment as in the game. */
function startTicks(horn) {
  const java = fs.readFileSync(path.join(ROOT, 'shared/src/main/java/com/radaeli/create_horns/registry/HornDefinitions.java'), 'utf8');
  const own = java.slice(java.indexOf(`id("${horn}")`));
  return Number(own.match(/\.timing\((\d+),/)[1]);
}

/** Clips cut from the recordings. */
export function recordedClips(horn) {
  const clip = (part) => load(path.join(SOUNDS, horn, `${part}.ogg`));
  return fs.existsSync(path.join(SOUNDS, horn, 'oneshot.ogg')) ? {oneshot: clip('oneshot')}
    : {start: clip('start'), loop: clip('loop'), end: clip('end')};
}

/** Where the start clip of a synthesized horn ends, in samples past the start of its loop. */
export const startOverlap = (p, overlap = 0) => Math.max(0, Math.round(startTicks(p.horn) * TICK * SR) - p.loopStartSample, Math.round(overlap * SR));

/**
 * The same clips cut from a synthesized horn. Its loop needs no blending: it already repeats exactly.
 * The start runs on into the loop when the game still needs it for the crossfade, or by `overlap` seconds.
 */
export function synthClips(p, overlap = 0) {
  const {mix} = render(p);
  if (p.oneshot) return {oneshot: mix};
  const loopEnd = p.loopStartSample + p.loopSamples;
  const loop = mix.slice(p.loopStartSample, loopEnd);
  const start = new Float32Array(p.loopStartSample + startOverlap(p, overlap));
  start.set(mix.subarray(0, p.loopStartSample));
  for (let i = p.loopStartSample; i < start.length; i++) start[i] = loop[(i - p.loopStartSample) % loop.length];
  return {start, loop, end: mix.slice(loopEnd)};
}

/** Adds a clip at a playback speed. `gain` maps seconds since the clip began to a level; null ends the clip. */
function play(out, clip, {at, speed, looping, gain}) {
  const first = Math.round(at * SR);
  const read = (i) => (looping ? clip[((i % clip.length) + clip.length) % clip.length] : clip[i] ?? 0);
  for (let i = 0; first + i < out.length; i++) {
    const pos = i * speed;
    if (!looping && pos >= clip.length) return;
    const level = gain(i / SR);
    if (level === null) return;
    const k = Math.floor(pos);
    const f = pos - k;
    const [a, b, c, d] = [read(k - 1), read(k), read(k + 1), read(k + 2)];
    // Catmull-Rom, exact at speed 1
    out[first + i] += level * (b + f / 2 * (c - a + f * (2 * a - 5 * b + 4 * c - d + f * (3 * (b - c) + d - a))));
  }
}

/** `seconds` = how long the button is held. */
export function press(horn, clips, seconds, speed = 1) {
  if (clips.oneshot) {
    const out = new Float32Array(Math.ceil(clips.oneshot.length / speed));
    play(out, clips.oneshot, {at: 0, speed, gain: () => 1});
    return out;
  }
  const fade = CROSSFADE_TICKS * TICK;
  const fadeIn = (t) => (t >= fade ? 1 : Math.sin(Math.PI / 2 * t / fade));
  const fadeOut = (t) => (t >= fade ? null : Math.cos(Math.PI / 2 * t / fade));
  const handOver = Math.max(1, Math.round(startTicks(horn) / Math.max(.5, speed)) - CROSSFADE_TICKS) * TICK;
  const release = Math.max(seconds, handOver + 2 * fade);
  const out = new Float32Array(Math.ceil((release + clips.end.length / speed / SR) * SR));
  play(out, clips.start, {at: 0, speed, gain: (t) => (t < handOver ? 1 : fadeOut(t - handOver))});
  play(out, clips.loop, {at: handOver, speed, looping: true, gain: (t) => (t < release - handOver ? fadeIn(t) : fadeOut(t - release + handOver))});
  play(out, clips.end, {at: release, speed, gain: fadeIn});
  return out;
}

/** Loudness of a clip with silence around it, so that very short sounds can be measured too. */
export function loudness(x, file) {
  const padded = new Float32Array(x.length + SR);
  padded.set(x, SR / 2);
  writeWav(file, padded);
  return lufs(file);
}
