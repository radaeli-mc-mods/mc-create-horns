import React from 'react';
import { AbsoluteFill, OffthreadVideo, Sequence, interpolate, staticFile, useCurrentFrame } from 'remotion';
import { clipLength } from '../data/clips';
import { MinecraftToast } from './MinecraftToast';

// ShowcaseClientDirector moves the camera from tick 55 through tick 205.
const MOVE_START = 55 * 3;
export const RANGE_END = MOVE_START + 150 * 3;
const SKY_START = 970;
export const RANGE_DURATION = RANGE_END + clipLength('range_comparison') - SKY_START;
const src = staticFile('clips/shorter/range_comparison.mp4');
const cover: React.CSSProperties = { width: '100%', height: '100%', objectFit: 'cover' };

export const RangeComparison: React.FC = () => {
  const frame = useCurrentFrame();
  const t = interpolate(frame, [MOVE_START, RANGE_END], [0, 1], {
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
  });
  const distance = Math.round(5 + 70 * t * t * (3 - 2 * t));

  return (
    <AbsoluteFill>
      {/* Fade the last four frames to avoid a click at the cut to the silent sky. */}
      <Sequence durationInFrames={RANGE_END}>
        <OffthreadVideo
          src={src}
          style={cover}
          volume={(f) => interpolate(f, [RANGE_END - 4, RANGE_END], [1, 0], {
            extrapolateLeft: 'clamp',
            extrapolateRight: 'clamp',
          })}
        />
      </Sequence>
      <Sequence from={RANGE_END}>
        <OffthreadVideo muted src={src} startFrom={SKY_START} style={cover} />
      </Sequence>
      <MinecraftToast
        iconSrc="icons/klaxon_horn.png"
        rightIconSrc="icons/ship_foghorn.png"
        title="Range Comparison"
        description="Klaxon vs. Foghorn"
        exitAt={RANGE_END}
      >
        <div style={{
          position: 'absolute', top: 260, left: 380, width: 260,
          backgroundColor: '#212121', border: '6px solid #000',
          boxShadow: 'inset 0 0 0 6px #555', color: '#FFFF55',
          textAlign: 'center', fontFamily: '"Minecraft", monospace',
          fontSize: 46, lineHeight: '78px',
        }}>
          {distance} m
        </div>
      </MinecraftToast>
    </AbsoluteFill>
  );
};
