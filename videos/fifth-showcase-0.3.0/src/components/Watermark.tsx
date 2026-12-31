import React from 'react';
import { interpolate, useCurrentFrame } from 'remotion';
import { useFonts } from './ChangeCard';

const LINES = ["Beethoven's Symphony No. 5, 1st movement", 'Recorded in-game'];
/** One dot of the text: 4 pixels in 2560x1440. */
const DOT = 3;
const SIZE = 9 * DOT;
const MARGIN = { right: 48, bottom: 40 };
const OPACITY = 0.55;
const FADE = 45;
/** Frames to go before something takes its corner, and to come back. */
const AWAY = 24;

const clamp = { extrapolateLeft: 'clamp', extrapolateRight: 'clamp' } as const;

/** What plays and that it is the game, in the lower right corner of a box of 1920x1080. It is away in `hidden`, from and to a frame. */
export const Watermark: React.FC<{ frames: number; hidden: [number, number][] }> = ({ frames, hidden }) => {
  useFonts();
  const frame = useCurrentFrame();
  const seen = hidden.reduce(
    (least, [from, to]) => Math.min(least, interpolate(frame, [from - AWAY, from, to, to + AWAY], [1, 0, 0, 1], clamp)),
    interpolate(frame, [0, FADE, frames - FADE, frames], [0, 1, 1, 0], clamp),
  );
  return (
    <div
      style={{
        position: 'absolute',
        ...MARGIN,
        font: `${SIZE}px/${12 * DOT}px "Card Text"`,
        // The space of this file has 2.5 dots, and the one of the game 4
        wordSpacing: 1.5 * DOT,
        whiteSpace: 'pre',
        textAlign: 'right',
        color: '#ffffff',
        // Dark enough to read it over the windows
        textShadow: `${DOT}px ${DOT}px 0 #000000`,
        opacity: OPACITY * seen,
      }}
    >
      {LINES.join('\n')}
    </div>
  );
};
