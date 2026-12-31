import React from 'react';
import { interpolate, random, useCurrentFrame } from 'remotion';
import { THANKS } from '../data/changes';
import { FRAMES_PER_TICK } from '../music';
import { CELLS } from './DopplerIcon';
import { Pixels } from './Pixels';

/** Frames of the card. */
const inCard = (tick: number) => (tick - THANKS.from) * FRAMES_PER_TICK;
const HALF = inCard(THANKS.half);
const FULL = inCard(THANKS.full);
const BEATS = THANKS.beats.map(inCard);

/** Dots of the card for one pixel of the heart. */
const PIXEL = 3;
const DOT = 6;
/** The heart of the health bar: `o` outline, `w` light, `r` red, `d` dark. */
const FILLED = [
  '  oo oo  ',
  ' orrorro ',
  'orwrrrrro',
  'orrrrrrdo',
  ' orrrrdo ',
  '  orrdo  ',
  '   odo   ',
  '    o    ',
];
/** The first `columns` of the filled heart, and the empty one for the rest. */
const heart = (columns: number) => FILLED.map((row) => [...row].map((pixel, x) => (x < columns || pixel === 'o' || pixel === ' ' ? pixel : 'e')).join(''));
const STAGES = { empty: heart(0), half: heart(5), full: heart(9) };
const COLOURS = { o: '#120c0b', r: '#f0261f', w: '#ffd0c4', d: '#ab1418', e: '#4b3c39', p: '#ff9a94' };

/** The hearts that come out of the full one, lighter than it to stand out. */
const SMALL = [' oo oo ', 'oppoppo', 'opppppo', ' opppo ', '  opo  ', '   o   '];
const SMALL_PIXEL = 4;
const HEARTS = 7;

const clamp = { extrapolateLeft: 'clamp', extrapolateRight: 'clamp' } as const;

/** Grows at once and settles, without going under its size. */
const pulse = (t: number, length: number) => (t < 0 ? 0 : interpolate(t, [0, 3, length], [0, 1, 0], clamp));

/** Fills like the health of a player, half a heart at a time, and then beats with the chords of the orchestra. */
export const HeartIcon: React.FC = () => {
  const frame = useCurrentFrame();
  const stage = frame < HALF ? 'empty' : frame < FULL ? 'half' : 'full';
  const grown = 1 + 0.1 * pulse(frame - HALF, 14) + 0.2 * pulse(frame - FULL, 20) + BEATS.reduce((sum, beat) => sum + 0.08 * pulse(frame - beat, 18), 0);
  const light = 1 + 0.5 * pulse(frame - HALF, 12) + 0.9 * pulse(frame - FULL, 22);
  const size = PIXEL * DOT;
  return (
    <>
      <div
        style={{
          position: 'absolute',
          left: (CELLS * DOT - 9 * size) / 2,
          top: (CELLS * DOT - 8 * size) / 2,
          transform: `scale(${grown})`,
          filter: `brightness(${light})`,
        }}
      >
        <Pixels rows={STAGES[stage]} colours={COLOURS} size={size} />
      </div>
      {Array.from({ length: HEARTS }, (_, index) => {
        const roll = (name: string) => random(`heart ${name}${index}`);
        const t = frame - FULL - Math.floor(roll('late') * 8);
        const life = 40 + 25 * roll('life');
        if (t < 0 || t >= life) return null;
        const side = (index + 0.5) / HEARTS - 0.5;
        const out = 1 - Math.exp(-t / 14);
        return (
          <div
            key={index}
            style={{
              position: 'absolute',
              left: Math.round(CELLS / 2 + side * 54 * out - 2.5) * DOT,
              top: Math.round(CELLS / 2 - (15 + 7 * roll('high')) * out - 0.06 * t) * DOT,
              // Seen only once they are out of the big one
              opacity: interpolate(t, [6, 12, life - 14, life], [0, 1, 1, 0], clamp),
            }}
          >
            <Pixels rows={SMALL} colours={COLOURS} size={SMALL_PIXEL} />
          </div>
        );
      })}
    </>
  );
};
