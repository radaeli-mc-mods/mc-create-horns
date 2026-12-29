import React, { useLayoutEffect, useRef } from 'react';
import { interpolate, random } from 'remotion';
import { NEW_HORNS } from '../data/changes';
import { FRAMES_PER_TICK } from '../music';

const inCard = (tick: number) => (tick - NEW_HORNS.from) * FRAMES_PER_TICK;
/** Frames of the card: the 0 jumps on the short notes, and a number lands on each of the long ones. */
const HOPS = NEW_HORNS.hops.map(inCard);
export const HITS = NEW_HORNS.hits.map(inCard);

/** Dots of the plate, of its frame, and of one square of a number. */
const PLATE = 34;
const EDGE = 3;
const SQUARE = 3;

const DIGITS = [
  ['  ###  ', ' #  ## ', '##   ##', '##   ##', '##   ##', ' ##  # ', '  ###  '],
  ['  ##  ', ' ###  ', '  ##  ', '  ##  ', '  ##  ', '  ##  ', '######'],
  [' ##### ', '##   ##', '    ###', '  #### ', ' ####  ', '###    ', '#######'],
  [' ######', '    ## ', '   ##  ', '  #### ', '     ##', '##   ##', ' ##### '],
];

const clamp = { extrapolateLeft: 'clamp', extrapolateRight: 'clamp' } as const;

/** What is left of a blow, `t` frames after it: goes past the middle and comes back, less each time, and then rests exactly there. */
export const ring = (t: number, fade: number, speed: number) => {
  const end = 4 * fade;
  return t < 0 || t >= end ? 0 : Math.exp(-t / fade) * Math.cos(t * speed) * (1 - t / end);
};

/** The last of `times` that has come, and the frames since then. */
const since = (frame: number, times: number[]) => {
  const index = times.findLastIndex((time) => time <= frame);
  return { index, t: index < 0 ? Infinity : frame - times[index] };
};

/** What the numbers do to the plate they fall on. */
export const kick = (frame: number): React.CSSProperties => {
  const { index, t } = since(frame, HITS);
  if (index < 0) return {};
  const last = index === HITS.length - 1;
  const down = (last ? 0 : 16) * ring(t, 5, 0.55);
  const grown = 1 + (last ? 0.24 : 0.08) * ring(t, last ? 8 : 5, 0.45);
  const tilt = (last ? 7 : index === 0 ? -3 : 3) * ring(t, 7, 0) * Math.sin(t * 0.8);
  return { transform: `translateY(${down}px) rotate(${tilt}deg) scale(${grown})` };
};

/** Pixels of the drawing for one dot: two for each one of 2560x1440. */
const FINE = 16;
/** Dots around a number for its outline. */
const AROUND = 2;

/** One picture for the whole number. As shapes, each square would round its edges by itself when the number changes size. */
const Digit: React.FC<{ value: number; dot: number }> = ({ value, dot }) => {
  const canvas = useRef<HTMLCanvasElement>(null);
  const rows = DIGITS[value];
  const width = rows[0].length * SQUARE + 2 * AROUND;
  const height = rows.length * SQUARE + 2 * AROUND;
  useLayoutEffect(() => {
    const context = canvas.current?.getContext('2d');
    if (!context) return;
    context.setTransform(FINE, 0, 0, FINE, AROUND * FINE, AROUND * FINE);
    const on = (x: number, y: number) => rows[y]?.[x] === '#';
    const squares = rows.flatMap((row, y) => [...row].flatMap((cell, x) => (cell === '#' ? [{ x, y }] : [])));
    const fill = (colour: string, x: number, y: number, w: number, h: number) => {
      context.fillStyle = colour;
      context.fillRect(x, y, w, h);
    };
    squares.forEach(({ x, y }) => fill('#4a2208', x * SQUARE - 1, y * SQUARE - 1, SQUARE + 2, SQUARE + 3));
    squares.forEach(({ x, y }) => {
      fill('#e79a24', x * SQUARE, y * SQUARE, SQUARE, SQUARE);
      if (!on(x, y - 1)) fill('#ffd06a', x * SQUARE, y * SQUARE, SQUARE, 1);
      if (!on(x, y + 1)) fill('#a85f12', x * SQUARE, (y + 1) * SQUARE - 1, SQUARE, 1);
    });
  }, [rows]);
  return (
    <canvas ref={canvas} width={width * FINE} height={height * FINE} style={{ display: 'block', margin: -AROUND * dot, width: width * dot, height: height * dot }} />
  );
};

interface Pose {
  /** In dots. */
  y: number;
  wide: number;
  high: number;
  turn?: number;
  opacity?: number;
}

const FALL = 7;
const PUSH = 6;

/** The 0 jumps higher each time, 1 and 2 fall and push out the one before, and the 3 comes from in front of the picture. */
const pose = (value: number, frame: number): Pose | null => {
  const arrives = value === 0 ? -Infinity : HITS[value - 1];
  const leaves = HITS[value] ?? Infinity;
  if (frame >= leaves) {
    const t = frame - leaves;
    // The 3 breaks the 2: only its pieces are left
    if (value === 2 || t >= PUSH) return null;
    return { y: (PLATE * (t + 1)) / PUSH, wide: 0.9, high: 1.15 };
  }
  if (value === 0) {
    const { index, t } = since(frame, HOPS);
    if (index < 0) return { y: 0, wide: 1, high: 1 };
    const length = 3 * FRAMES_PER_TICK;
    const up = Math.sin((Math.PI * Math.min(t, length)) / length);
    const squash = 0.22 * Math.exp(-t / 2);
    return { y: -(2 + 2 * index) * up, wide: 1 - 0.1 * up + squash, high: 1 + 0.14 * up - squash };
  }
  const t = frame - arrives;
  if (value === 3) {
    const before = 12;
    if (t < -before) return null;
    if (t < 0) {
      const near = (-t / before) ** 0.7;
      return { y: -10 * near, wide: 1 + 4 * near, high: 1 + 4 * near, turn: -28 * near, opacity: interpolate(t, [-before, -before + 5], [0, 1], clamp) };
    }
    const blow = 0.3 * ring(t, 9, 0.4);
    return { y: 0, wide: 1 + blow, high: 1 - blow * 0.7 };
  }
  if (t < -FALL) return null;
  if (t < 0) return { y: -PLATE * (1 - ((t + FALL) / FALL) ** 2), wide: 0.8, high: 1.35 };
  const blow = 0.45 * ring(t, 6, 0.5);
  return { y: 0, wide: 1 + blow * 0.7, high: 1 - blow };
};

const SPARKS = [14, 18, 46];
const COLOURS = ['#ffd06a', '#e79a24', '#fff1d6', '#a85f12', '#ffffff'];

/** Pieces that a number throws when it lands. */
const Sparks: React.FC<{ frame: number; dot: number }> = ({ frame, dot }) => (
  <>
    {HITS.flatMap((hit, index) =>
      Array.from({ length: SPARKS[index] }, (_, spark) => {
        const t = frame - hit;
        const roll = (name: string) => random(`${name}${index}.${spark}`);
        const life = 22 + 26 * roll('life');
        if (t < 0 || t >= life) return null;
        const angle = 2 * Math.PI * ((spark + roll('angle')) / SPARKS[index]);
        const speed = (index === 2 ? 1.5 : 0.95) * (0.6 + roll('speed'));
        // Fast at first, as through thick air, and then down
        const far = 17 + speed * 12 * (1 - Math.exp(-t / 12));
        const size = (roll('size') < 0.35 ? 2 : 1) * (t > life * 0.7 ? 0.5 : 1) * dot * 1.2;
        return (
          <div
            key={`${index}.${spark}`}
            style={{
              position: 'absolute',
              left: Math.round((PLATE / 2 + Math.cos(angle) * far) * 2) * (dot / 2) - size / 2,
              top: Math.round((PLATE / 2 + Math.sin(angle) * far - speed * 0.3 * t + 0.022 * t * t) * 2) * (dot / 2) - size / 2,
              width: size,
              height: size,
              background: COLOURS[Math.floor(roll('colour') * COLOURS.length)],
            }}
          />
        );
      }),
    )}
  </>
);

/** Counts the new horns, 0 to 3, inside the plate of the card and out of it. */
export const CountIcon: React.FC<{ frame: number; dot: number }> = ({ frame, dot }) => {
  const { index, t } = since(frame, HITS);
  const flash = index < 0 ? 0 : interpolate(t, [0, index === 2 ? 14 : 8], [index === 2 ? 1 : 0.7, 0], clamp);
  const wave = index < 0 ? 1 : interpolate(t, [0, index === 2 ? 24 : 14], [0, 1], clamp);
  const digits = DIGITS.map((_, value) => {
    const at = pose(value, frame);
    if (!at) return null;
    const width = DIGITS[value][0].length * SQUARE;
    const height = 7 * SQUARE;
    return (
      <div
        key={value}
        style={{
          position: 'absolute',
          left: ((PLATE - width) / 2) * dot,
          top: ((PLATE - height) / 2) * dot,
          transformOrigin: value === 3 ? '50% 50%' : '50% 100%',
          transform: `translateY(${at.y * dot}px) rotate(${at.turn ?? 0}deg) scale(${at.wide}, ${at.high})`,
          opacity: at.opacity,
        }}
      >
        <Digit value={value} dot={dot} />
      </div>
    );
  });
  const inside: React.CSSProperties = { position: 'absolute', inset: EDGE * dot, overflow: 'hidden' };
  return (
    <div style={{ position: 'absolute', width: PLATE * dot, height: PLATE * dot }}>
      {wave < 1 && (
        <div
          style={{ position: 'absolute', inset: 0, boxSizing: 'border-box', border: `${(1 - wave) * 3 * dot}px solid #ffd06a`, transform: `scale(${1 + (index === 2 ? 1 : 0.45) * (1 - (1 - wave) ** 3)})`, opacity: 1 - wave }}
        />
      )}
      <div style={inside}>
        <div style={{ position: 'absolute', inset: -EDGE * dot }}>{digits.slice(index < 0 ? 1 : 0, 3)}</div>
        <div style={{ position: 'absolute', inset: 0, background: '#fff6df', opacity: flash }} />
      </div>
      <Sparks frame={frame} dot={dot} />
      {/* The 0 jumps over the frame, until the 1 pushes it out through the bottom */}
      {index < 0 && digits[0]}
      {digits[3]}
    </div>
  );
};
