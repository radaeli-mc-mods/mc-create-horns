import React from 'react';
import { AbsoluteFill, Audio, Img, OffthreadVideo, Sequence, interpolate, staticFile, useCurrentFrame } from 'remotion';
import score from '../data/score.json';
import { FPS, FRAMES_PER_TICK, REHEARSAL, RECORDING, Source } from '../music';

const EDGE = 3;
/** Pictures of a rehearsal of the short scene, by the tick of the movement they stand in for. */
const PICTURES: [tick: number, name: string][] = [
  [-50, '0216'], [-26, '0228'], [-14, '0240'], [-3, '0252'], [9, '0264'], [13, '0276'], [21, '0288'],
  [31, '0300'], [37, '0312'], [43, '0324'], [53, '0336'], [63, '0348'], [73, '0360'], [85, '0372'], [97, '0384'],
];
/** From here on there are only the lamps. */
const PICTURES_END = 110;
const notes = score.notes as [tick: number, horn: number, ticks: number][];
const kinds = [...new Set(score.horns)];

const sourceFrame = (source: Source, tick: number) => Math.round(source.firstNote * FPS) + tick * FRAMES_PER_TICK;

/** The recording from a tick on, or the animatic while there is none. */
export const Stage: React.FC<{ tick: number }> = ({ tick }) => {
  if (!RECORDING) return <Animatic tick={tick} />;
  return (
    <OffthreadVideo
      muted
      src={staticFile(RECORDING.file)}
      trimBefore={Math.max(0, sourceFrame(RECORDING, tick))}
      style={{ width: '100%', height: '100%', objectFit: 'cover' }}
    />
  );
};

export const MusicSound: React.FC<{ tick: number; length: number; fadeOut: number }> = ({ tick, length, fadeOut }) => {
  const source = RECORDING ?? REHEARSAL;
  const start = sourceFrame(source, tick);
  // The file may start after the clip does
  const wait = Math.max(0, -start);
  return (
    <Sequence from={wait}>
      <Audio
        src={staticFile(source.file)}
        trimBefore={Math.max(0, start)}
        volume={(frame) =>
          interpolate(frame + wait, [0, EDGE, length - fadeOut, length], [0, 1, 1, 0], {
            extrapolateLeft: 'clamp',
            extrapolateRight: 'clamp',
          })
        }
      />
    </Sequence>
  );
};

const Animatic: React.FC<{ tick: number }> = ({ tick }) => {
  const now = tick + useCurrentFrame() / FRAMES_PER_TICK;
  if (now >= PICTURES_END) return <Lamps now={now} />;
  const index = PICTURES.findLastIndex(([start]) => start <= now);
  const [start, name] = PICTURES[Math.max(0, index)];
  return (
    <Img
      src={staticFile(`animatic/stage/${name}.jpg`)}
      style={{ width: '100%', height: '100%', objectFit: 'cover', transform: `scale(${1 + (now - start) * 0.0015})` }}
    />
  );
};

/** One lamp for each horn, a row for each kind, lit while it sounds: what the hall does in the game. */
const Lamps: React.FC<{ now: number }> = ({ now }) => {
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
