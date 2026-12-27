import React from 'react';
import { AbsoluteFill, Sequence, interpolate, useCurrentFrame, useVideoConfig } from 'remotion';
import { Script, frameOf, segmentFrames } from '../scripts';
import { Logo } from './Logo';
import { SegmentSound, Stage } from './Stage';

const FADE_IN = 24;
const FADE_OUT = 40;

export const Clip: React.FC<{ script: Script }> = ({ script }) => {
  const frame = useCurrentFrame();
  const { durationInFrames } = useVideoConfig();
  const curtain = interpolate(
    frame,
    [0, FADE_IN, durationInFrames - FADE_OUT, durationInFrames - 1],
    [1, 0, 0, 1],
    { extrapolateLeft: 'clamp', extrapolateRight: 'clamp' },
  );
  let start = 0;
  return (
    <AbsoluteFill style={{ backgroundColor: 'black' }}>
      {script.segments.map((segment) => {
        const from = start;
        const length = segmentFrames(segment);
        start += length;
        return (
          <Sequence key={segment.from} from={from} durationInFrames={length}>
            {segment.picture === 'stage' && <Stage tick={segment.from} />}
            <SegmentSound tick={segment.from} length={length} />
          </Sequence>
        );
      })}
      {script.logos.map(({ marks, until }) => (
        <Logo
          key={marks[0].at}
          hits={marks.flatMap(({ at, reveal }) => reveal.map((part) => ({ part, frame: frameOf(script, at) })))}
          until={until === undefined ? undefined : frameOf(script, until)}
        />
      ))}
      <AbsoluteFill style={{ backgroundColor: 'black', opacity: curtain }} />
    </AbsoluteFill>
  );
};
