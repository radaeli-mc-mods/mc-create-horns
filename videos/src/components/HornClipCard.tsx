import React from 'react';
import { AbsoluteFill, OffthreadVideo, interpolate } from 'remotion';
import { MinecraftToast } from './MinecraftToast';

export interface HornClipCardProps {
  src: string;
  startFrom: number;
  durationInFrames: number;
  fadeOutFrames?: number;
  iconSrc: string;
  title: string;
  description: string;
  toastEnterAt?: number;
}

export const HornClipCard: React.FC<HornClipCardProps> = ({
  src,
  startFrom,
  durationInFrames,
  fadeOutFrames = 14,
  iconSrc,
  title,
  description,
  toastEnterAt,
}) => {
  const safeFade = Math.min(Math.max(0, fadeOutFrames), durationInFrames - 1);

  return (
    <AbsoluteFill style={{ backgroundColor: '#161412' }}>
      <OffthreadVideo
        src={src}
        startFrom={startFrom}
        volume={
          safeFade > 0
            ? (f) =>
                interpolate(
                  f,
                  [durationInFrames - safeFade, durationInFrames],
                  [1, 0],
                  {
                    extrapolateLeft: 'clamp',
                    extrapolateRight: 'clamp',
                  },
                )
            : 1
        }
        style={{
          width: '100%',
          height: '100%',
          objectFit: 'cover',
          objectPosition: '50% 50%',
        }}
      />

      <MinecraftToast
        iconSrc={iconSrc}
        title={title}
        description={description}
        enterAt={toastEnterAt}
      />
    </AbsoluteFill>
  );
};
