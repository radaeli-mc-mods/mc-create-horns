import CUT from './data/cut.json';
import { FRAMES_PER_TICK } from './music';

/** Tick of the clip in the game with the first note of the movement. */
export const FIRST_NOTE = 358;

let start = 0;
/** The parts of the recording that the short keeps, in ticks of the clip, and the frame of the short where each one starts. */
export const PARTS = CUT.parts.map((part) => {
  const placed = { ...part, frame: start * FRAMES_PER_TICK };
  start += part.to - part.from;
  return placed;
});
export const SHORT_FRAMES = start * FRAMES_PER_TICK;

/** Frame of the short that shows a tick of the clip. What was cut out has none. */
export const atClip = (tick: number) => {
  const part = PARTS.find(({ from, to }) => tick >= from && tick < to);
  if (!part) throw new Error(`Tick ${tick} of the clip is not in the short: see data/cut.json`);
  return part.frame + (tick - part.from) * FRAMES_PER_TICK;
};

/** Frame of the short that shows a tick of the music. */
export const at = (tick: number) => atClip(FIRST_NOTE + tick);
