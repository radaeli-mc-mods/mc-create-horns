import React from 'react';
import { AbsoluteFill, Audio, OffthreadVideo, Sequence, interpolate, staticFile, useCurrentFrame } from 'remotion';
import score from '../data/score.json';
import { FPS, FRAMES_PER_TICK, RECORDING, SIMULATION, Source } from '../music';

const EDGE = 3;
const notes = score.notes as [tick: number, horn: number, ticks: number][];
const kinds = [...new Set(score.horns)];

const sourceFrame = (source: Source, tick: number) => Math.round(source.firstNote * FPS) + tick * FRAMES_PER_TICK;

/** The recording from a tick on, or the lamps of the animatic while there is none. */
export const Stage: React.FC<{ tick: number }> = ({ tick }) => {
  if (!RECORDING) return <Lamps tick={tick} />;
  return (
    <OffthreadVideo
      muted
      src={staticFile(RECORDING.file)}
      trimBefore={Math.max(0, sourceFrame(RECORDING, tick))}
      style={{ width: '100%', height: '100%', objectFit: 'cover' }}
    />
  );
};

export const SegmentSound: React.FC<{ tick: number; length: number }> = ({ tick, length }) => {
  const source = RECORDING ?? SIMULATION;
  const start = sourceFrame(source, tick);
  // The file may start after the segment does
  const wait = Math.max(0, -start);
  return (
    <Sequence from={wait}>
      <Audio
        src={staticFile(source.file)}
        trimBefore={Math.max(0, start)}
        volume={(frame) =>
          interpolate(frame + wait, [0, EDGE, length - EDGE, length], [0, 1, 1, 0], {
            extrapolateLeft: 'clamp',
            extrapolateRight: 'clamp',
          })
        }
      />
    </Sequence>
  );
};

/** One lamp for each horn, a row for each kind, lit while it sounds: what the hall does in the game. */
const Lamps: React.FC<{ tick: number }> = ({ tick }) => {
  const now = tick + useCurrentFrame() / FRAMES_PER_TICK;
  const lit = new Set(notes.filter(([start, , ticks]) => now >= start && now < start + Math.max(ticks, 2)).map(([, horn]) => horn));
  const seconds = Math.max(0, now / 20);
  return (
    <AbsoluteFill style={{ background: '#1c0d0a', alignItems: 'center', justifyContent: 'center', gap: 14 }}>
      {kinds.map((kind) => (
        <div key={kind} style={{ display: 'flex', gap: 14 }}>
          {score.horns.map(
            (horn, index) =>
              horn === kind && (
                <div
                  key={index}
                  style={{
                    width: 52,
                    height: 52,
                    background: lit.has(index) ? '#ffe6a3' : '#5a2516',
                    boxShadow: lit.has(index) ? '0 0 44px #ffb84d' : 'none',
                  }}
                />
              ),
          )}
        </div>
      ))}
      <div style={{ position: 'absolute', left: 40, bottom: 30, color: '#a88', font: '28px monospace' }}>
        ANIMATIC {Math.floor(seconds / 60)}:{(seconds % 60).toFixed(2).padStart(5, '0')}
      </div>
    </AbsoluteFill>
  );
};
