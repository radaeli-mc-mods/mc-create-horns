import React from 'react';
import { OffthreadVideo, interpolate, staticFile, useCurrentFrame } from 'remotion';
import { SHORT_FRAMES, atClip } from '../cut';
import { SHOTS } from '../data/framing';
import { HEIGHT, WIDTH } from '../music';

const FILM_WIDTH = 3414;
const STARTS = SHOTS.map(({ from }) => atClip(from));

/** The film in its full height. The short is a window over it that goes along with what matters in each shot. */
export const Film: React.FC = () => {
  const frame = useCurrentFrame();
  const shot = STARTS.findLastIndex((start) => start <= frame);
  const x = interpolate(frame, [STARTS[shot], (STARTS[shot + 1] ?? SHORT_FRAMES) - 1], SHOTS[shot].x);
  const left = Math.min(0, Math.max(WIDTH - FILM_WIDTH, WIDTH / 2 - x * FILM_WIDTH));
  return <OffthreadVideo muted src={staticFile('footage/cut.mp4')} style={{ position: 'absolute', left, top: 0, width: FILM_WIDTH, height: HEIGHT, maxWidth: 'none' }} />;
};
