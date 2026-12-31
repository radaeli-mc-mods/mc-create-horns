import React from 'react';
import { Easing, interpolate, useCurrentFrame } from 'remotion';
import { Pixels } from './Pixels';

const DOT = 6;
/** Under the card, and short enough to stay left of the head of the conductor in the last shot. */
const PLACE = { left: 72, top: 300, width: 127 * DOT, height: 16 * DOT };
/** A dot of the letters is 5 pixels in 2560x1440. */
const TEXT = 30;
const IN = 20;
const OUT = 20;
/** Frames of one swing of the note, two chords of the orchestra. */
const SWING = 72;

/** A note of the note block. */
const NOTE = [
  '   ooooo ',
  '   onnnno',
  '   onoono',
  '   ono on',
  '   ono oo',
  ' oonno   ',
  'onnnno   ',
  'onnndo   ',
  ' oooo    ',
];
const COLOURS = { o: '#120c0b', n: '#ffd06a', d: '#e79a24' };

const clamp = { extrapolateLeft: 'clamp', extrapolateRight: 'clamp' } as const;

/** Tells that the changelog is over and the rest is only the music. It stays a little longer than the card. */
export const ConcertStrip: React.FC<{ frames: number }> = ({ frames }) => {
  const frame = useCurrentFrame();
  const open = interpolate(frame, [0, IN], [0, 1], { ...clamp, easing: Easing.bezier(0.22, 1, 0.36, 1) });
  const gone = interpolate(frame, [frames - OUT, frames - 4], [0, 1], clamp);
  return (
    <div
      style={{
        position: 'absolute',
        left: PLACE.left,
        top: PLACE.top + Math.round((1 - open) * 4) * DOT,
        width: PLACE.width,
        height: PLACE.height,
        display: 'flex',
        alignItems: 'center',
        justifyContent: 'center',
        gap: 4 * DOT,
        background: 'rgba(24, 20, 19, 0.86)',
        opacity: open * (1 - gone),
      }}
    >
      <div style={{ transform: `rotate(${8 * Math.sin((2 * Math.PI * frame) / SWING)}deg)` }}>
        <Pixels rows={NOTE} colours={COLOURS} size={6} />
      </div>
      <div style={{ font: `${TEXT}px/${TEXT}px "Card Title"`, color: '#ffd06a', textShadow: `${TEXT / 8}px ${TEXT / 8}px 0 #000000` }}>NOW, JUST THE CONCERT</div>
    </div>
  );
};
