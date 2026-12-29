import React from 'react';
import { Easing, Img, interpolate, staticFile, useCurrentFrame } from 'remotion';

const DOT = 6;
/** Under the card, together as wide as it (see ChangeCard.tsx), and above the head of the conductor. */
const PLACE = { left: 72, top: 306, width: 1098, height: 20 * DOT };
const GAP = 4 * DOT;
const WIDE = (PLACE.width - GAP) / 2;
/** The box of a logo. The one of Fabric has 32 dots, which are 4 pixels each in 2560x1440. */
const LOGO = 96;
const TEXT = 36;

const LOADERS = [
  { name: 'FORGE', logo: 'logos/forge.png', colour: '#dfa86a', pixels: false },
  { name: 'FABRIC', logo: 'logos/fabric.png', colour: '#dbd0b4', pixels: true },
];

/** Frames of the card in which the first one comes, and from one to the other. */
const AT = 40;
const LATE = 10;
const IN = 20;
const OUT = 20;

const clamp = { extrapolateLeft: 'clamp', extrapolateRight: 'clamp' } as const;

/** The two loaders of 1.20.1, with their logos. */
export const Loaders: React.FC<{ frames: number }> = ({ frames }) => {
  const frame = useCurrentFrame();
  return (
    <>
      {LOADERS.map(({ name, logo, colour, pixels }, index) => {
        const at = AT + index * LATE;
        const open = interpolate(frame, [at, at + IN], [0, 1], { ...clamp, easing: Easing.bezier(0.22, 1, 0.36, 1) });
        const gone = interpolate(frame, [frames - OUT, frames - 4], [0, 1], clamp);
        return (
          <div
            key={name}
            style={{
              position: 'absolute',
              left: PLACE.left + index * (WIDE + GAP),
              top: PLACE.top + Math.round((1 - open) * 4) * DOT,
              width: WIDE,
              height: PLACE.height,
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center',
              gap: 5 * DOT,
              background: 'rgba(24, 20, 19, 0.86)',
              opacity: open * (1 - gone),
            }}
          >
            <Img src={staticFile(logo)} style={{ width: LOGO, height: LOGO, objectFit: 'contain', imageRendering: pixels ? 'pixelated' : 'auto' }} />
            <div style={{ font: `${TEXT}px/${TEXT}px "Card Title"`, color: colour, textShadow: `${TEXT / 8}px ${TEXT / 8}px 0 #000000` }}>{name}</div>
          </div>
        );
      })}
    </>
  );
};
