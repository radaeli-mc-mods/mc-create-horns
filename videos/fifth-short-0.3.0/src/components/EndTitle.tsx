import React from 'react';
import { AbsoluteFill, Easing, Img, interpolate, staticFile, useCurrentFrame } from 'remotion';
import { WIDTH } from '../music';

const clamp = { extrapolateLeft: 'clamp', extrapolateRight: 'clamp' } as const;
const soft = Easing.inOut(Easing.sin);

const TITLE = { width: 960, ratio: 999 / 2048, top: 470 };
const VERSION = { width: 460, ratio: 1520 / 4272, top: 980 };
const STORES = { width: 960, ratio: 1511 / 8192, top: 1230 };
/** The picture is soft before the title is there, and the stores come last. */
export const BLUR = { at: 0, frames: 45 };
const TITLE_IN = { at: 12, frames: 45 };
const STORES_IN = { at: 48, frames: 45 };

/** The title without its horns, the version, and where to get the mod. */
export const EndTitle: React.FC = () => (
  <AbsoluteFill>
    <Part src="brand/title.png" {...TITLE} {...TITLE_IN} />
    <Part src="brand/version.png" {...VERSION} {...TITLE_IN} />
    <Part src="brand/available_now.png" {...STORES} {...STORES_IN} />
  </AbsoluteFill>
);

const Part: React.FC<{ src: string; width: number; ratio: number; top: number; at: number; frames: number }> = ({ src, width, ratio, top, at, frames }) => (
  <Img
    src={staticFile(src)}
    style={{
      position: 'absolute',
      left: (WIDTH - width) / 2,
      top,
      width,
      height: width * ratio,
      opacity: interpolate(useCurrentFrame(), [at, at + frames], [0, 1], { ...clamp, easing: soft }),
    }}
  />
);
