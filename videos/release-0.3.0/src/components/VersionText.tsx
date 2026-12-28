import React, { useEffect, useState } from 'react';
import { cancelRender, continueRender, delayRender, staticFile } from 'remotion';

/** Press Start 2P. The file is not in Git: see README.md. */
const FONT = 'fonts/press-start-2p.ttf';
const FAMILY = 'Press Start 2P Version';
/** Digits are 7 font pixels tall, 18 px each, so every edge stays on a whole pixel. */
const HEIGHT = 7 * 18;
const SPACING = 9;

const OUTLINE = 11;
const RIM = 4;
const DEPTH = 26;
const BEVEL = 4;
const PAD = OUTLINE + RIM + 4;

interface Layout {
  size: number;
  baseline: number;
  letters: { letter: string; x: number; center: number }[];
  width: number;
}

/** Places the letters by their drawn edges. */
const measure = async (text: string): Promise<Layout> => {
  const face = await new FontFace(FAMILY, `url(${staticFile(FONT)})`).load();
  document.fonts.add(face);
  const context = document.createElement('canvas').getContext('2d')!;
  const use = (size: number) => (context.font = `${size}px "${FAMILY}"`);
  use(1000);
  const digit = context.measureText('0');
  const size = (1000 * HEIGHT) / (digit.actualBoundingBoxAscent + digit.actualBoundingBoxDescent);
  use(size);
  const baseline = context.measureText('0').actualBoundingBoxAscent;
  let x = 0;
  const letters = [...text].map((letter, index) => {
    const box = context.measureText(letter);
    const left = x + box.actualBoundingBoxLeft;
    x += box.actualBoundingBoxLeft + box.actualBoundingBoxRight;
    const center = (left - box.actualBoundingBoxLeft + x) / 2;
    if (index < text.length - 1) x += SPACING;
    return { letter, x: left, center };
  });
  return { size, baseline, letters, width: x };
};

/** The size of the picture, before the scale it is rendered at. */
export const versionSize = async (text: string) => ({
  width: Math.ceil((await measure(text)).width) + 2 * PAD,
  height: HEIGHT + DEPTH + 2 * PAD,
});

/**
 * The version drawn like the word HORNS of the title: a copper face with a lit edge, sides, a dark outline and a white rim.
 * The clip does not use it: it uses brand/version.png, which is rendered from it.
 */
export const VersionText: React.FC<{ text: string }> = ({ text }) => {
  const [handle] = useState(() => delayRender('Loading the font of the version'));
  const [layout, setLayout] = useState<Layout | null>(null);

  useEffect(() => {
    measure(text)
      .then((measured) => {
        setLayout(measured);
        continueRender(handle);
      })
      .catch(cancelRender);
  }, [handle, text]);

  if (!layout) return null;
  const word = (y: number, fill: string, stroke = 0) => (
    <g key={`${fill}${stroke}${y}`} fill={fill} stroke={fill} strokeWidth={2 * stroke} strokeLinejoin="miter" strokeMiterlimit={3}>
      {layout.letters.map(({ letter, x }, index) => (
        <text key={index} x={x} y={layout.baseline + y}>{letter}</text>
      ))}
    </g>
  );
  const deep = (fill: string, stroke: number) => Array.from({ length: DEPTH / 2 + 1 }, (_, i) => word(2 * i, fill, stroke));
  return (
    <svg
      width={layout.width + 2 * PAD}
      height={HEIGHT + DEPTH + 2 * PAD}
      viewBox={`${-PAD} ${-PAD} ${layout.width + 2 * PAD} ${HEIGHT + DEPTH + 2 * PAD}`}
      style={{ fontFamily: `"${FAMILY}"`, fontSize: layout.size }}
    >
      <defs>
        <linearGradient id="copper" gradientUnits="userSpaceOnUse" x1="0" x2="0" y1="0" y2={HEIGHT}>
          <stop offset="0" stopColor="#dd7c68" />
          <stop offset="1" stopColor="#c26b4c" />
        </linearGradient>
      </defs>
      {deep('#ffffff', OUTLINE + RIM)}
      {deep('#321a14', OUTLINE)}
      {/* The rim only goes around the outside, as in the title */}
      {layout.letters.map(
        ({ letter, center }, index) =>
          letter === '0' && (
            <rect key={index} x={center - HEIGHT * 0.16} y={HEIGHT * 0.2} width={HEIGHT * 0.32} height={HEIGHT * 0.6 + DEPTH} fill="#321a14" />
          ),
      )}
      {deep('#6b3529', 0)}
      {word(0, '#f0b295')}
      {word(BEVEL, 'url(#copper)')}
    </svg>
  );
};
