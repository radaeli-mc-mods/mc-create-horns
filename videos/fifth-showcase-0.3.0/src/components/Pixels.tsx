import React, { useLayoutEffect, useRef } from 'react';

/** Pixels of the canvas for one of the drawing, so that it stays sharp in 2560x1440 and larger. */
const FINE = 24;

/** A small drawing, one letter for each pixel. It is one picture, so that nothing opens between the pixels when it changes size. */
export const Pixels: React.FC<{ rows: string[]; colours: Record<string, string>; size: number }> = ({ rows, colours, size }) => {
  const canvas = useRef<HTMLCanvasElement>(null);
  const width = rows[0].length;
  useLayoutEffect(() => {
    const context = canvas.current?.getContext('2d');
    if (!context) return;
    context.clearRect(0, 0, width * FINE, rows.length * FINE);
    rows.forEach((row, y) =>
      [...row].forEach((pixel, x) => {
        if (!colours[pixel]) return;
        context.fillStyle = colours[pixel];
        context.fillRect(x * FINE, y * FINE, FINE, FINE);
      }),
    );
  }, [rows, colours, width]);
  return <canvas ref={canvas} width={width * FINE} height={rows.length * FINE} style={{ display: 'block', width: width * size, height: rows.length * size }} />;
};
