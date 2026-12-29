import React from 'react';
import { useCurrentFrame } from 'remotion';

/** Cells across: the inside of the plate, and each one a dot of the card. */
export const CELLS = 28;
const SOURCE = { x: 18, y: 14 };
/** Speed of the source against that of the sound. */
const SPEED = 0.5;
/** Enough for the last one to leave the picture on all sides. */
const RINGS = 5;
/** Cells from one ring to the next, without the movement. */
const SPACING = 5;
/** Frames from one ring to the next, and how long a drawing stays. */
const EVERY = 40;
const HOLD = 4;

/**
 * The Doppler effect from above, drawn in blocks: a source that moves to the right, and the rings of its sound, close together
 * ahead of it and far apart behind it. The picture goes along with the source.
 */
export const DopplerIcon: React.FC = () => {
  const frame = useCurrentFrame();
  const time = (Math.floor(frame / HOLD) * HOLD) / EVERY;
  const rings = Array.from({ length: RINGS }, (_, index) => {
    const age = index + (time % 1);
    // In whole cells, and a bit more so that no ring has a single block at its ends
    const radius = Math.round(age * SPACING) + 0.2;
    const x = Math.round(SOURCE.x - age * SPACING * SPEED);
    const inside = (column: number, row: number) => Math.hypot(column + 0.5 - x, row + 0.5 - SOURCE.y) < radius;
    let path = '';
    for (let row = 0; row < CELLS; row++) {
      for (let column = 0; column < CELLS; column++) {
        const edge = !inside(column - 1, row) || !inside(column + 1, row) || !inside(column, row - 1) || !inside(column, row + 1);
        if (inside(column, row) && edge) path += `M${column} ${row}h1v1h-1z`;
      }
    }
    return path;
  });
  return (
    <svg viewBox={`0 0 ${CELLS} ${CELLS}`} width="100%" height="100%" shapeRendering="crispEdges" style={{ display: 'block' }}>
      {rings.map((path, index) => (
        <path key={index} d={path} fill="#fff1d6" />
      ))}
      <path d="M16 12h4v4h-4z" fill="#e79a24" />
      <path d="M16 12h4v1h-4z" fill="#ffd06a" />
      <path d="M16 15h4v1h-4z" fill="#a85f12" />
    </svg>
  );
};
