import React from 'react';
import { AbsoluteFill, Audio, Sequence, interpolate, staticFile, useCurrentFrame } from 'remotion';
import { FRAMES_PER_TICK } from '../music';
import { LogoCue, Script, introFrames, musicFrames } from '../scripts';
import { Logo } from './Logo';
import { MusicSound, Stage } from './Stage';

const FADE_IN = 24;
export const FADE_OUT = 40;

export const Clip: React.FC<{ script: Script }> = ({ script }) => {
  const { intro, logo, from } = script;
  const length = musicFrames(script);
  return (
    <AbsoluteFill style={{ backgroundColor: 'black' }}>
      {intro && (
        <Sequence durationInFrames={introFrames(script)}>
          <Audio src={staticFile(intro.sound)} />
          <CuedLogo cue={intro.logo} from={0} />
        </Sequence>
      )}
      <Sequence from={introFrames(script)} durationInFrames={length}>
        <Stage tick={from} />
        <MusicSound tick={from} length={length} fadeOut={FADE_OUT} />
        {logo && <CuedLogo cue={logo} from={from} />}
        <Curtain length={length} />
      </Sequence>
    </AbsoluteFill>
  );
};

const CuedLogo: React.FC<{ cue: LogoCue; from: number }> = ({ cue: { marks, until }, from }) => {
  const frameOf = (tick: number) => (tick - from) * FRAMES_PER_TICK;
  return (
    <Logo
      hits={marks.flatMap(({ at, reveal }) => reveal.map((part) => ({ part, frame: frameOf(at) })))}
      until={until === undefined ? undefined : frameOf(until)}
    />
  );
};

/** Opens from black and closes to it. */
const Curtain: React.FC<{ length: number }> = ({ length }) => {
  const opacity = interpolate(useCurrentFrame(), [0, FADE_IN, length - FADE_OUT, length - 1], [1, 0, 0, 1], {
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
  });
  return <AbsoluteFill style={{ backgroundColor: 'black', opacity }} />;
};
