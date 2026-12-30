import React from 'react';
import { AbsoluteFill, Easing, Img, interpolate, staticFile, useCurrentFrame } from 'remotion';
import SCREEN from '../data/tuning-screen.json';
import { atClip } from '../cut';
import { FRAMES_PER_TICK, HEIGHT, WIDTH } from '../music';

/** Ticks of the clip. The Wrench goes up, as in PreludeScreenClip. It goes down at 189, but the screen stays a bit longer to be read. */
const OPEN = 113;
const DONE = 200;
export const TUNING_AT = atClip(OPEN);
const TUNING_FRAMES = (DONE - OPEN) * FRAMES_PER_TICK;
/** Frames from a click to the horn, which answers from the server. */
const ANSWER = 4;
const IN = 14;
const OUT = 10;

/** Size of the screen in the short when the camera is near, 8 pixels for one of the interface, as in the pictures. */
const DOT = 8;
const SIZE = { width: SCREEN.width * DOT, height: SCREEN.height * DOT };
/** Where the name of the chosen note is, from the left of the screen in pixels of the interface: F4, and F#4 after it. */
const NOTES = [194, 206];
const FOLLOW = 16;
/** Near the first note that changes, and then back until all of the screen is in the short, with a margin at its sides. */
const NEAR = 0.9;
const FAR = (WIDTH - 2 * 36) / SIZE.width;
/** Frames after the click on that note, and the ones that it takes. The next note changes with all of the screen in view. */
const BACK = { after: 5, frames: 28 };
/** The middle of the screen in the short. */
const MIDDLE = { near: 1260, far: 1180 };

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
  cues: SCREEN.pictures.map((picture) => picture.frame + ANSWER - OPEN * FRAMES_PER_TICK),
  shade: 0.4,
};

const clamp = { extrapolateLeft: 'clamp', extrapolateRight: 'clamp' } as const;

/** The advanced tuning screen. The game drew it: ../fifth-showcase-0.3.0/scripts/make-tuning-screen.py. */
export const TuningPanel: React.FC<Showing> = ({ frames, cues, shade }) => {
  const frame = useCurrentFrame();
  const open = interpolate(frame, [0, IN], [0, 1], { ...clamp, easing: Easing.bezier(0.22, 1, 0.36, 1) });
  const gone = interpolate(frame, [frames - OUT, frames - 1], [0, 1], { ...clamp, easing: Easing.bezier(0.6, 0, 0.9, 0.4) });
  const below = Math.round((1 - open + gone) * (HEIGHT - MIDDLE.near + SIZE.height / 2));
  const now = cues.findLastIndex((cue) => cue <= frame);
  // The mouse goes to the next note in the second picture, and clicks on it in the third
  const [, moved, clicked] = cues;
  const note = interpolate(frame, [moved - 4, moved - 4 + FOLLOW], NOTES, { ...clamp, easing: Easing.inOut(Easing.cubic) });
  const back = interpolate(frame, [clicked + BACK.after, clicked + BACK.after + BACK.frames], [0, 1], { ...clamp, easing: Easing.inOut(Easing.cubic) });
  // By the same factor in each frame, so that it looks even
  const zoom = NEAR * (FAR / NEAR) ** back;
  // The middle goes with the zoom, and not with the time, or the screen would swing
  const wide = (1 / zoom - 1 / NEAR) / (1 / FAR - 1 / NEAR);
  const x = note * DOT * (1 - wide) + (SIZE.width / 2) * wide;
  const y = MIDDLE.near + (MIDDLE.far - MIDDLE.near) * back;
  return (
    <>
      <AbsoluteFill style={{ backgroundColor: 'black', opacity: shade * (open - gone) }} />
      <div style={{ position: 'absolute', transformOrigin: '0 0', transform: `translate(${WIDTH / 2 - x * zoom}px, ${y + below - (SIZE.height / 2) * zoom}px) scale(${zoom})` }}>
        {/* All of them, so that none has to load when its time comes */}
        {SCREEN.pictures.map(({ file }, index) => (
          <Img
            key={file}
            src={staticFile(file)}
            style={{ position: 'absolute', ...SIZE, maxWidth: 'none', visibility: index === now ? 'visible' : 'hidden' }}
          />
        ))}
      </div>
    </>
  );
};
