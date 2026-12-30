import React from 'react';
import { AbsoluteFill, Img, staticFile } from 'remotion';
import { HEIGHT, WIDTH } from '../music';

/** The horns reach further out on the right, so the middle of the words is not the one of the picture. */
const TITLE = { width: 980, ratio: 1166 / 2626, middle: 1235 / 2626 };
const VERSION = { width: 470, ratio: 1520 / 4272 };
/** Between the title and the version. */
const GAP = 34;

/** The title and the version in the middle of the empty hall. The game drew the hall: see README.md. */
export const Thumbnail: React.FC = () => {
  const title = TITLE.width * TITLE.ratio, version = VERSION.width * VERSION.ratio;
  const top = (HEIGHT - title - GAP - version) / 2;
  return (
    <AbsoluteFill style={{ backgroundColor: 'black' }}>
      <Img src={staticFile('thumbnail/hall.png')} style={{ width: WIDTH, height: HEIGHT, filter: 'brightness(1.4) contrast(1.06) saturate(1.1)' }} />
      <AbsoluteFill style={{ background: 'radial-gradient(ellipse 85% 36% at 50% 50%, rgba(0, 0, 0, 0.55), rgba(0, 0, 0, 0.3) 55%, transparent)' }} />
      <Img src={staticFile('brand/title_with_horns.png')} style={{ position: 'absolute', left: WIDTH / 2 - TITLE.middle * TITLE.width, top, width: TITLE.width }} />
      <Img src={staticFile('brand/version.png')} style={{ position: 'absolute', left: (WIDTH - VERSION.width) / 2, top: top + title + GAP, width: VERSION.width }} />
    </AbsoluteFill>
  );
};
