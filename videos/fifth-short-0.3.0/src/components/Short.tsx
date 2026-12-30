import React from 'react';
import { AbsoluteFill, Audio, Easing, Marker, Sequence, interpolate, staticFile, useCurrentFrame } from 'remotion';
import { PARTS, SHORT_FRAMES, at } from '../cut';
import { CHANGES, GLOW_UP } from '../data/changes';
import { useSeekToMarkers } from '../markers';
import { FRAMES_PER_TICK, WIDTH } from '../music';
import { ChangeCard } from './ChangeCard';
import { BLUR, EndTitle } from './EndTitle';
import { Film } from './Film';
import { GlowUp } from './GlowUp';
import { HornDisplay } from './HornDisplay';
import { Loaders } from './Loaders';
import { Title, TitleCues } from './TitleIntro';
import { TUNING, TUNING_AT, TuningPanel } from './TuningPanel';

/** Right after the last chord, which ends on tick 7761 of the music. */
const END_TITLE = at(7771);
const FADE_OUT = 24;

/** From the sticks going up to the end of the second long note. */
const THEME = PARTS[2];
/** Frames of the new shot before the title comes, so that it is not right behind the tuning screen. */
const LATE = 30;
const TITLE: TitleCues = {
  title: { at: LATE, frames: 45 },
  scooter: { at: LATE + 30, frames: 45, plays: LATE + 78 },
  bulb: { at: LATE + 42, frames: 45, plays: LATE + 92 },
  version: { at: LATE + 110, frames: 45 },
  // With the end of the shot
  leave: { at: 258, frames: 27 },
};
const TITLE_FRAMES = (THEME.to - THEME.from) * FRAMES_PER_TICK;

/** For the markers in the timeline of the Studio. They are not in the video. */
const STARTS = [
  { name: 'Tuning screen', from: TUNING_AT },
  { name: 'Title', from: THEME.frame + LATE },
  ...CHANGES.map((change) => ({ name: change.title, from: at(change.from) })),
  { name: 'End', from: END_TITLE },
];

const clamp = { extrapolateLeft: 'clamp', extrapolateRight: 'clamp' } as const;

/** The video of 0.3.0 in less than a minute. The picture and the sound are already cut: see data/cut.json and README.md. */
export const Short: React.FC = () => {
  useSeekToMarkers();
  const frame = useCurrentFrame();
  const blur = interpolate(frame, [END_TITLE + BLUR.at, END_TITLE + BLUR.at + BLUR.frames], [0, 1], { ...clamp, easing: Easing.inOut(Easing.sin) });
  const left = interpolate(frame, [SHORT_FRAMES - FADE_OUT, SHORT_FRAMES - 1], [1, 0], clamp);
  return (
    <>
      <AbsoluteFill style={{ backgroundColor: 'black' }}>
        <AbsoluteFill style={{ opacity: left }}>
          {/* The blur takes in the black around the picture, so it grows a little over the edges */}
          <AbsoluteFill style={blur > 0 ? { filter: `blur(${18 * blur}px) brightness(${1 - 0.42 * blur})`, transform: `scale(${1 + 0.06 * blur})` } : undefined}>
            <Film />
          </AbsoluteFill>
          <Sequence name="Tuning screen" from={TUNING_AT} durationInFrames={TUNING.frames}>
            <TuningPanel {...TUNING} />
          </Sequence>
          <Sequence name="Title" from={THEME.frame} durationInFrames={TITLE_FRAMES}>
            <PlacedTitle />
          </Sequence>
          {CHANGES.map((change) => {
            const frames = (change.to - change.from) * FRAMES_PER_TICK;
            return (
              <Sequence key={change.title} name={change.title} from={at(change.from)} durationInFrames={frames}>
                {change.icons[0] === 'count' && <HornDisplay frames={frames} />}
                {change.from === GLOW_UP.from && <GlowUp frames={frames} />}
                {change.icons[0] === 'grass_block' && <Loaders frames={frames} />}
                <ChangeCard change={change} frames={frames} />
              </Sequence>
            );
          })}
          <Sequence name="End" from={END_TITLE}>
            <EndTitle />
          </Sequence>
        </AbsoluteFill>
        <Audio src={staticFile('footage/cut.wav')} volume={(now) => interpolate(now, [SHORT_FRAMES - FADE_OUT, SHORT_FRAMES - 1], [1, 0], clamp)} />
      </AbsoluteFill>
      {STARTS.map(({ name, from }) => (
        <Marker key={name} from={from} name={name} color="#e79a24">
          {name}
        </Marker>
      ))}
    </>
  );
};

/** Of the box of 1920x1080 that the title has. The horns at its sides reach almost to the edges of the short. */
const TITLE_SCALE = 0.62;
const TITLE_TOP = 95;
const PlacedTitle: React.FC = () => {
  const { title, leave } = TITLE;
  const shade = interpolate(useCurrentFrame(), [title.at, title.at + title.frames, leave.at, leave.at + leave.frames], [0, 1, 1, 0], clamp);
  return (
    <>
      <AbsoluteFill
        style={{ opacity: shade, background: 'radial-gradient(ellipse 95% 32% at 50% 23%, rgba(0, 0, 0, 0.6), rgba(0, 0, 0, 0.35) 55%, transparent)' }}
      />
      <div
        style={{ position: 'absolute', width: 1920, height: 1080, left: (WIDTH - 1920 * TITLE_SCALE) / 2, top: TITLE_TOP, transform: `scale(${TITLE_SCALE})`, transformOrigin: 'top left' }}
      >
        <Title cues={TITLE} />
      </div>
    </>
  );
};
