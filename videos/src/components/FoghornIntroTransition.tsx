import React from 'react';
import {
  AbsoluteFill,
  Easing,
  OffthreadVideo,
  Sequence,
  interpolate,
  staticFile,
  useCurrentFrame,
} from 'remotion';
import { TIER_COLORS } from '../data/clips';
import {
  FROG_BLAST,
  FROG_IMPACT,
  REVEAL_END,
  REVEAL_START,
  SHAKE_END,
  TITLE_IMPACT,
} from '../data/intro';
import { TitleIntroStage } from './TitleIntroStage';

export { REVEAL_START };

const FONT_STACK =
  '"Montserrat", system-ui, -apple-system, BlinkMacSystemFont, "Segoe UI", sans-serif';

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
    } else if (frame <= REVEAL_START + 4) {
      // Escalating blast rumble
      amplitude = interpolate(
        frame,
        [FROG_BLAST, FROG_BLAST + 6, FROG_BLAST + 56, REVEAL_START + 4],
        [0, 0.38, 0.75, 1],
      );
    } else {
      // Decaying tail handed off into Clip 1
      amplitude = interpolate(frame, [REVEAL_START + 4, SHAKE_END], [1, 0], {
        extrapolateLeft: 'clamp',
        extrapolateRight: 'clamp',
      });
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

export const FoghornIntroTransition: React.FC<{
  children: React.ReactNode;
}> = ({ children }) => {
  const frame = useCurrentFrame();

  const shake = getCameraShake(frame);
  const shakeTransform = `translate(${shake.x.toFixed(2)}px, ${shake.y.toFixed(2)}px) rotate(${shake.rotate.toFixed(3)}deg) scale(${shake.scale.toFixed(4)})`;

  // Shockwave reveal mask
  const revealRaw = interpolate(frame, [REVEAL_START, REVEAL_END], [0, 1], {
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
  });
  const revealProgress = Easing.inOut(Easing.cubic)(revealRaw);
  const revealRadius = interpolate(revealProgress, [0, 1], [0, 1280]);

  const showIntroStage = frame <= REVEAL_END;
  const showShockwaveRings = frame >= REVEAL_START && frame <= REVEAL_END + 2;

  return (
    <AbsoluteFill
      style={{
        backgroundColor: '#161412',
        overflow: 'hidden',
        fontFamily: FONT_STACK,
      }}
    >
      {/* INTRO STAGE: empty -> title -> horns -> Frogship blast */}
      {showIntroStage && (
        <AbsoluteFill
          style={{
            transform: shakeTransform,
          }}
        >
          {/* Minecraft sky (prepare-assets crops it to 9:16); slightly oversized so the shake never shows an edge */}
          <OffthreadVideo
            src={staticFile('bg/sky.mp4')}
            muted
            style={{
              position: 'absolute',
              inset: -40,
              width: 'calc(100% + 80px)',
              height: 'calc(100% + 80px)',
              objectFit: 'cover',
            }}
          />
          <TitleIntroStage />
        </AbsoluteFill>
      )}

      {/* CONTENT LAYER (revealed radially by shockwave, inherits shake tail) */}
      <Sequence from={REVEAL_START}>
        <AbsoluteFill
          style={{
            transform: shakeTransform,
            clipPath:
              frame < REVEAL_END
                ? `circle(${revealRadius}px at 50% 50%)`
                : undefined,
          }}
        >
          {children}
        </AbsoluteFill>
      </Sequence>

      {/* SHOCKWAVE WIPE RINGS riding the reveal perimeter */}
      {showShockwaveRings && (
        <AbsoluteFill
          style={{
            pointerEvents: 'none',
            justifyContent: 'center',
            alignItems: 'center',
            transform: shakeTransform,
          }}
        >
          <div
            style={{
              position: 'absolute',
              width: Math.max(0, revealRadius * 2),
              height: Math.max(0, revealRadius * 2),
              borderRadius: '50%',
              border: `20px solid ${TIER_COLORS.colossal.accent}`,
              boxShadow: '0 0 0 6px #161412, inset 0 0 0 6px #161412',
            }}
          />
          <div
            style={{
              position: 'absolute',
              width: Math.max(0, revealRadius * 2 - 48),
              height: Math.max(0, revealRadius * 2 - 48),
              borderRadius: '50%',
              border: '8px solid #F4ECD0',
              opacity: 0.9,
            }}
          />
        </AbsoluteFill>
      )}
    </AbsoluteFill>
  );
};
