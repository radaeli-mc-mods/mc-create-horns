import React from 'react';
import { useCurrentFrame } from 'remotion';
import { CELLS } from './DopplerIcon';
import { END } from './GlowUp';

/** Frames that a drawing stays. */
const HOLD = 3;
/** Frames from one swell of the glow to the next. */
const SWELL = 84;
const MIDDLE = CELLS / 2;

/** From the middle out, and how much of the size of the star each one takes. */
const SHADES = [
  { colour: '#e79a24', reach: 1 },
  { colour: '#ffd06a', reach: 0.8 },
  { colour: '#fff1d6', reach: 0.58 },
  { colour: '#ffffff', reach: 0.36 },
];
const HALO = [
  { reach: 1, opacity: 0.14 },
  { reach: 0.72, opacity: 0.18 },
  { reach: 0.46, opacity: 0.24 },
];

/** The small ones around it: the middle, the size, and when each one shows in its own time, in frames. */
const SMALL = [
  { x: 6, y: 7, size: 4, every: 66, late: 0 },
  { x: 22, y: 6, size: 3, every: 78, late: 30 },
  { x: 23, y: 21, size: 4, every: 72, late: 52 },
  { x: 6, y: 22, size: 3, every: 60, late: 40 },
];

/** Blocks inside of a shape around a point, as one path. */
const blocks = (inside: (x: number, y: number) => boolean, x: number, y: number) => {
  let path = '';
  for (let row = 0; row < CELLS; row++) {
    for (let column = 0; column < CELLS; column++) {
      if (inside(Math.abs(column + 0.5 - x), Math.abs(row + 0.5 - y))) path += `M${column} ${row}h1v1h-1z`;
    }
  }
  return path;
};

/** A star with four long points. */
const star = (size: number, x: number, y: number) => blocks((dx, dy) => Math.sqrt(dx) + Math.sqrt(dy) <= Math.sqrt(size) + 0.35, x, y);

/** A particle of glow, drawn in blocks: it swells and shrinks, and flares up when the needle gets to the end. See GlowUp.tsx. */
export const GlowIcon: React.FC = () => {
  const frame = Math.floor(useCurrentFrame() / HOLD) * HOLD;
  const swell = 0.5 - 0.5 * Math.cos((2 * Math.PI * frame) / SWELL);
  const flare = frame < END ? 0 : Math.exp(-(frame - END) / 16);
  const size = 7 + 4.5 * swell + 9 * flare;
  const halo = 8 + 3 * swell + 10 * flare;
  return (
    <svg viewBox={`0 0 ${CELLS} ${CELLS}`} width="100%" height="100%" shapeRendering="crispEdges" style={{ display: 'block' }}>
      {HALO.map(({ reach, opacity }) => (
        <path key={reach} d={blocks((dx, dy) => Math.hypot(dx, dy) <= halo * reach, MIDDLE, MIDDLE)} fill="#e79a24" opacity={opacity + 0.25 * flare} />
      ))}
      {SMALL.map(({ x, y, size: full, every, late }) => {
        const grown = full * Math.sin((2 * Math.PI * (frame + late)) / every);
        return grown > 0.6 && <path key={`${x},${y}`} d={star(grown, x, y)} fill={grown > full * 0.7 ? '#fff1d6' : '#ffd06a'} />;
      })}
      {SHADES.map(({ colour, reach }) => (
        <path key={colour} d={star(size * reach, MIDDLE, MIDDLE)} fill={colour} />
      ))}
    </svg>
  );
};
