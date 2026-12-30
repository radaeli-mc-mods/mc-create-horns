import React, { useEffect } from 'react';
import { Easing, Img, interpolate, staticFile, useCurrentFrame } from 'remotion';
import TURNS from '../data/horn-turns.json';
import { HITS, ring } from './CountIcon';

const DOT = 6;
const EDGE = 3 * DOT;
const NAME = 12 * DOT;
/** One dot of the text. */
const TEXT_DOT = 5;
interface Showing {
  horn: keyof typeof TURNS.horns;
  name: string;
  /** The box, in dots, and its upper left corner in the picture. */
  width: number;
  height: number;
  left: number;
  top: number;
  /** Pixels of the picture in one of the short. */
  density: number;
  /** Where in the turn it starts, in frames. */
  turned: number;
}

const HORNS: Showing[] = [
  { horn: 'ocean_liner_whistle', name: 'Ocean Liner', width: 60, height: 72, left: 156, top: 632, density: 1.2, turned: 25 },
  { horn: 'british_whistle', name: 'British Twin', width: 60, height: 72, left: 564, top: 632, density: 1.2, turned: 145 },
  { horn: 'jericho_siren', name: 'Jericho Siren', width: 78, height: 88, left: 306, top: 1088, density: 1.15, turned: 20 },
];

/** Frames before its number lands, so that it is there with the note. */
const EARLY = 5;
/** The one on the right leaves first, out of the way of the other. */
const OUT = 20;

const clamp = { extrapolateLeft: 'clamp', extrapolateRight: 'clamp' } as const;
const leave = Easing.bezier(0.6, 0, 0.9, 0.4);
/** From 0 past 1 and back to it. */
const pop = (t: number, fade: number, speed: number) => (t <= 0 ? 0 : 1 - ring(t, fade, speed));

const picture = (horn: string, index: number) => staticFile(`turns/${horn}/${String(index).padStart(3, '0')}.png`);

/** The three new horns, each turning in a display. One comes with each number of the count: see CountIcon.tsx. */
export const HornDisplay: React.FC<{ frames: number }> = ({ frames }) => {
  useEffect(() => {
    // So that the player has them when they turn
    HORNS.forEach(({ horn }) => Array.from({ length: TURNS.frames }, (_, index) => (new Image().src = picture(horn, index))));
  }, []);
  return (
    <>
      {HORNS.map((showing, index) => (
        <Stand key={showing.horn} showing={showing} at={HITS[index] - EARLY} end={frames - (index === 1 ? 6 : 1)} />
      ))}
    </>
  );
};

const Stand: React.FC<{ showing: Showing; at: number; end: number }> = ({ showing, at, end }) => {
  const t = useCurrentFrame() - at;
  if (t <= 0) return null;
  const { horn, name, left, top, density } = showing;
  const width = showing.width * DOT;
  const height = showing.height * DOT;
  const card = pop(t, 7, 0.32);
  const model = pop(t - 5, 9, 0.28);
  // One more turn at the start, that slows down into the steady one
  const spin = interpolate(t, [0, 60], [-TURNS.frames, 0], { ...clamp, easing: Easing.out(Easing.cubic) });
  const index = (((Math.round(showing.turned + t + spin) % TURNS.frames) + TURNS.frames) % TURNS.frames);
  const flash = interpolate(t, [EARLY - 2, EARLY + 14], [0.85, 0], clamp);
  const gone = interpolate(t + at, [end - OUT, end], [0, 1], { ...clamp, easing: leave });
  const size = TURNS.horns[horn];
  return (
    <div
      style={{
        position: 'absolute',
        left,
        top,
        width,
        height,
        boxSizing: 'border-box',
        transform: `translateX(${Math.round((gone * 1080) / DOT) * DOT}px) rotate(${(1 - card) * 9}deg) scale(${card})`,
        filter: 'drop-shadow(0 10px 18px rgba(0, 0, 0, 0.45))',
      }}
    >
      <div style={{ position: 'absolute', inset: 0, background: '#000000' }} />
      <div style={{ position: 'absolute', inset: DOT, background: '#c98a2b', borderTop: `${DOT}px solid #ffd06a`, boxSizing: 'border-box' }} />
      <div style={{ position: 'absolute', inset: 2 * DOT, background: '#000000' }} />
      <div style={{ position: 'absolute', inset: EDGE, overflow: 'hidden', background: 'radial-gradient(circle at 50% 42%, #75553a 0%, #493629 42%, #2a2422 78%)' }}>
        <Img
          src={picture(horn, index)}
          style={{
            position: 'absolute',
            maxWidth: 'none',
            width: size.width / density,
            height: size.height / density,
            left: (width - 2 * EDGE - size.width / density) / 2,
            // In the middle of what the name leaves
            top: (height - 2 * EDGE - NAME - size.height / density) / 2,
            transform: `scale(${model})`,
          }}
        />
        <div style={{ position: 'absolute', left: 0, right: 0, bottom: 0, height: NAME, boxSizing: 'border-box', background: '#e79a24', borderTop: `${DOT}px solid #ffd06a`, borderBottom: `${DOT}px solid #a85f12` }}>
          <div
            style={{
              font: `${9 * TEXT_DOT}px/${NAME - 2 * DOT}px "Card Text"`,
              wordSpacing: 1.5 * TEXT_DOT,
              whiteSpace: 'pre',
              textAlign: 'center',
              color: '#fffdf2',
              textShadow: `${TEXT_DOT}px ${TEXT_DOT}px 0 #4a2208`,
            }}
          >
            {name}
          </div>
        </div>
        <div style={{ position: 'absolute', inset: 0, background: '#fff6df', opacity: flash }} />
      </div>
    </div>
  );
};
