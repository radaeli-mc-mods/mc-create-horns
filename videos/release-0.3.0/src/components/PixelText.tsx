import React from 'react';

/** Only what the version needs, drawn like the "&" of the title: cream blocks with a dark outline. */
const GLYPHS: Record<string, string[]> = {
  '0': ['#####', '##.##', '##.##', '##.##', '##.##', '##.##', '#####'],
  '3': ['#####', '...##', '...##', '.####', '...##', '...##', '#####'],
  '.': ['..', '..', '..', '..', '..', '##', '##'],
};
const ROWS = 7;

export const PixelText: React.FC<{ text: string; pixel: number }> = ({ text, pixel }) => {
  const blocks: [x: number, y: number][] = [];
  let width = 0;
  for (const letter of text) {
    const glyph = GLYPHS[letter];
    if (!glyph) throw new Error(`No glyph for "${letter}"`);
    glyph.forEach((row, y) => [...row].forEach((cell, x) => cell === '#' && blocks.push([width + x, y])));
    width += glyph[0].length + 2;
  }
  width -= 2;
  const layer = (grow: number, down: number, fill: string) =>
    blocks.map(([x, y]) => (
      <rect key={`${fill}${x},${y}`} x={x - grow} y={y - grow} width={1 + 2 * grow} height={1 + 2 * grow + down} fill={fill} />
    ));
  return (
    <svg
      width={(width + 2) * pixel}
      height={(ROWS + 3) * pixel}
      viewBox={`-1 -1 ${width + 2} ${ROWS + 3}`}
      shapeRendering="crispEdges"
    >
      {layer(0.7, 0.8, '#2b2a24')}
      {layer(0, 0, '#ffe9c9')}
    </svg>
  );
};
