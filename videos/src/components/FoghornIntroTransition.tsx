import React from 'react';
import { AbsoluteFill, Easing, interpolate, useCurrentFrame } from 'remotion';
import {
  EXIT_END,
  EXIT_START,
  FROG_BLAST,
  FROG_IMPACT,
  SHAKE_END,
  TITLE_IMPACT,
} from '../data/intro';
import { VIDEO_HEIGHT } from '../data/clips';
import { TitleIntroStage } from './TitleIntroStage';

export { EXIT_START };

const FONT_STACK =
  '"Montserrat", system-ui, -apple-system, BlinkMacSystemFont, "Segoe UI", sans-serif';

const clamp = { extrapolateLeft: 'clamp', extrapolateRight: 'clamp' } as const;

const decay = (frame: number, at: number, length: number, peak: number) =>
  frame < at || frame > at + length
    ? 0
    : interpolate(frame, [at, at + 3, at + length], [peak * 0.6, peak, 0]);

const getShakeAmplitude = (frame: number) => {
  // Title landing thud
  let amplitude = decay(frame, TITLE_IMPACT, 18, 0.5);
  if (frame >= FROG_IMPACT && frame < SHAKE_END) {
    if (frame < FROG_BLAST) {
      // Frogship landing slam spike, settling before the blast
      amplitude = interpolate(frame, [FROG_IMPACT, FROG_IMPACT + 4, FROG_BLAST], [0.55, 0.72, 0]);
    } else if (frame <= EXIT_START) {
      // Escalating blast rumble
      amplitude = interpolate(
        frame,
        [FROG_BLAST, FROG_BLAST + 6, FROG_BLAST + 56, EXIT_START],
        [0, 0.38, 0.75, 1],
      );
    } else {
      // Rumble dies out as the camera starts craning down
      amplitude = interpolate(frame, [EXIT_START, SHAKE_END], [1, 0], clamp);
    }
  }
  return amplitude;
};

const getCameraShake = (frame: number) => {
  const amplitude = getShakeAmplitude(frame);
  if (amplitude <= 0) return { x: 0, y: 0, rotate: 0, scale: 1 };
  const x =
    (Math.sin(frame * 1.95) * 0.65 + Math.cos(frame * 3.25) * 0.35) *
    26 *
    amplitude;
  const y =
    (Math.cos(frame * 2.35) * 0.65 + Math.sin(frame * 3.9) * 0.35) *
    22 *
    amplitude;
  const rotate = Math.sin(frame * 2.75) * 1.6 * amplitude;
  const scale = 1 + 0.07 * Math.min(1, amplitude * 1.25);
  return { x, y, rotate, scale };
};

/**
 * Plays the content (whose first take opens on the in-game sky) from frame 0 and lays the title intro over it.
 * No cut or wipe: when the in-game camera starts craning down (EXIT_START), the whole title group slides down
 * out of frame with it, accelerating, while a pitched-down title whoosh plays.
 */
export const FoghornIntroTransition: React.FC<{
  children: React.ReactNode;
}> = ({ children }) => {
  const frame = useCurrentFrame();

  const shake = getCameraShake(frame);
  const shakeTransform =
    shake.scale === 1
      ? undefined
      : `translate(${shake.x.toFixed(2)}px, ${shake.y.toFixed(2)}px) rotate(${shake.rotate.toFixed(3)}deg) scale(${shake.scale.toFixed(4)})`;

  const exit = Easing.in(Easing.cubic)(
    interpolate(frame, [EXIT_START, EXIT_END], [0, 1], clamp),
  );
  const exitY = exit * (VIDEO_HEIGHT * 1.1);

  return (
    <AbsoluteFill
      style={{
        backgroundColor: '#161412',
        overflow: 'hidden',
        fontFamily: FONT_STACK,
      }}
    >
      <AbsoluteFill style={{ transform: shakeTransform }}>
        {children}
        {/* Stays mounted a bit past the exit (off screen) so the exit whoosh finishes */}
        {frame < EXIT_END + 24 && (
          <AbsoluteFill style={{ transform: `translateY(${exitY.toFixed(2)}px)` }}>
            <TitleIntroStage />
          </AbsoluteFill>
        )}
      </AbsoluteFill>
    </AbsoluteFill>
  );
};
