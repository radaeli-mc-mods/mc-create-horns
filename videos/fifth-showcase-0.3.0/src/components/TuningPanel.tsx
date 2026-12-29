import React from 'react';
import { AbsoluteFill, Easing, Img, interpolate, staticFile, useCurrentFrame, useVideoConfig } from 'remotion';
import SCREEN from '../data/tuning-screen.json';
import { FRAMES_PER_TICK } from '../music';

/** Ticks of the clip, from Prelude and PreludeScreenClip: the Wrench goes up, and the screen closes when it goes down. */
const OPEN = 113;
const DONE = 189;
export const TUNING_AT = OPEN * FRAMES_PER_TICK;
const TUNING_FRAMES = (DONE - OPEN) * FRAMES_PER_TICK;
/** Frames from a click to the horn, which answers from the server. */
const ANSWER = 4;
const IN = 14;
const OUT = 10;

/** The size of the video that the pixels of the interface fit in. */
const FULL = { width: 2560, height: 1440 };
const WIDTH = SCREEN.width * SCREEN.dot;
const HEIGHT = SCREEN.height * SCREEN.dot;
/** Under the horn and the conductor. */
const BOTTOM = 90;

interface Showing {
  frames: number;
  /** When each picture of the screen comes, in frames of the panel: the first note, and for each of the other two the mouse and the click. */
  cues: number[];
  /** How much of the light goes. In the game it is half, but here the rest of the picture has to stay in view. */
  shade: number;
}

/** Over the conductor who tunes the horn, with the same choices on the same ticks as in the concert. */
export const TUNING: Showing = {
  frames: TUNING_FRAMES,
  cues: SCREEN.pictures.map((picture) => picture.frame + ANSWER - TUNING_AT),
  shade: 0.4,
};

/** Frames from the mouse on a note to the click, as in the first one. */
const HOVER = 14;

/** Once more for the card of the changelog, on two of the accents of the crescendo. All in ticks of the music. */
export const TUNING_AGAIN = { from: 418, to: 545 };
const ACCENTS = [481, 505].map((tick) => (tick - TUNING_AGAIN.from) * FRAMES_PER_TICK);
export const TUNED_AGAIN: Showing = {
  frames: (TUNING_AGAIN.to - TUNING_AGAIN.from) * FRAMES_PER_TICK,
  cues: [0, ...ACCENTS.flatMap((click) => [click - HOVER, click])],
  shade: 0.25,
};

const clamp = { extrapolateLeft: 'clamp', extrapolateRight: 'clamp' } as const;

/** The advanced tuning screen, three quarters of the picture wide. The game drew it: see scripts/make-tuning-screen.py. */
export const TuningPanel: React.FC<Showing> = ({ frames, cues, shade }) => {
  const frame = useCurrentFrame();
  const { width } = useVideoConfig();
  const open = interpolate(frame, [0, IN], [0, 1], { ...clamp, easing: Easing.bezier(0.22, 1, 0.36, 1) });
  const gone = interpolate(frame, [frames - OUT, frames - 1], [0, 1], { ...clamp, easing: Easing.bezier(0.6, 0, 0.9, 0.4) });
  const below = Math.round((1 - open + gone) * (HEIGHT + BOTTOM));
  const now = cues.findLastIndex((cue) => cue <= frame);
  return (
    <>
      <AbsoluteFill style={{ backgroundColor: 'black', opacity: shade * (open - gone) }} />
      <div style={{ position: 'absolute', left: 0, top: 0, ...FULL, transform: `scale(${width / FULL.width})`, transformOrigin: 'top left' }}>
        <div style={{ position: 'absolute', left: (FULL.width - WIDTH) / 2, top: FULL.height - BOTTOM - HEIGHT, transform: `translateY(${below}px)` }}>
          {/* All of them, so that none has to load when its time comes */}
          {SCREEN.pictures.map(({ file }, index) => (
            <Img
              key={file}
              src={staticFile(file)}
              style={{ position: 'absolute', width: WIDTH, height: HEIGHT, maxWidth: 'none', imageRendering: 'pixelated', visibility: index === now ? 'visible' : 'hidden' }}
            />
          ))}
        </div>
      </div>
    </>
  );
};
