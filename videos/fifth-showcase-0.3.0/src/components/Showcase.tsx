import React from 'react';
import {
  AbsoluteFill,
  Audio,
  Easing,
  OffthreadVideo,
  Sequence,
  interpolate,
  staticFile,
  useCurrentFrame,
  useVideoConfig,
  Marker,
} from 'remotion';
import { CHANGES, GLOW_UP, NEW_HORNS, THANKS } from '../data/changes';
import { useSeekToMarkers } from '../markers';
import { FPS, FRAMES_PER_TICK, HEIGHT, WIDTH } from '../music';
import { ChangeCard } from './ChangeCard';
import { ConcertStrip } from './ConcertStrip';
import { BLUR, EndTitle } from './EndTitle';
import { GlowUp } from './GlowUp';
import { HornDisplay } from './HornDisplay';
import { Loaders } from './Loaders';
import { CUES, PlacedTitle, TITLE_AT } from './Opening';
import { TUNED_AGAIN, TUNING, TUNING_AGAIN, TUNING_AT, TuningPanel } from './TuningPanel';
import { Watermark } from './Watermark';

/** Ticks of the clip in the game, from MovementClip and Finale: the first note, the end of the last one, and the title. */
const FIRST_NOTE = 358;
const LAST_NOTE = FIRST_NOTE + 7761;
const END_TITLE = (LAST_NOTE + 146) * FRAMES_PER_TICK;
export const SHOWCASE_FRAMES = END_TITLE + 5 * FPS;
const FADE_OUT = 24;

/** Frame of a tick of the music. */
const at = (tick: number) => (FIRST_NOTE + tick) * FRAMES_PER_TICK;

/** Frames from the first note in which the corner of the watermark has the tuning screen, or the new horns and then the old ones. */
const CORNER_TAKEN: [number, number][] = [
  [TUNING_AGAIN.from * FRAMES_PER_TICK, TUNING_AGAIN.to * FRAMES_PER_TICK],
  [NEW_HORNS.from * FRAMES_PER_TICK, GLOW_UP.to * FRAMES_PER_TICK],
];

/** Where each part starts, for the markers in the timeline of the Studio. They are not in the video. */
const STARTS = [
  { name: 'Tuning screen', from: TUNING_AT },
  { name: 'Title', from: TITLE_AT },
  ...CHANGES.map((change) => ({ name: change.title, from: at(change.from) })),
  { name: 'Tuning screen again', from: at(TUNING_AGAIN.from) },
  { name: 'End', from: END_TITLE },
];

const clamp = { extrapolateLeft: 'clamp', extrapolateRight: 'clamp' } as const;

/**
 * The whole video of 0.3.0: the concert as the game played it, the title, the changelog and the end. The picture and the sound
 * are one take in public/footage/, `<take>.mp4` and `<take>.wav`: see README.md.
 */
export const Showcase: React.FC<{ take: string }> = ({ take }) => {
  useSeekToMarkers();
  const frame = useCurrentFrame();
  const unit = useVideoConfig().width / WIDTH;
  const blur = interpolate(frame, [END_TITLE + BLUR.at, END_TITLE + BLUR.at + BLUR.frames], [0, 1], { ...clamp, easing: Easing.inOut(Easing.sin) });
  const left = interpolate(frame, [SHOWCASE_FRAMES - FADE_OUT, SHOWCASE_FRAMES - 1], [1, 0], clamp);
  return (
    <>
      <AbsoluteFill style={{ backgroundColor: 'black' }}>
        <AbsoluteFill style={{ opacity: left }}>
          <OffthreadVideo
            muted
            src={staticFile(`footage/${take}.mp4`)}
            // The blur takes in the black around the picture, so it grows a little over the edges
            style={{ width: '100%', height: '100%', ...(blur > 0 && { filter: `blur(${18 * unit * blur}px) brightness(${1 - 0.42 * blur})`, transform: `scale(${1 + 0.045 * blur})` }) }}
          />
          {/* From the first note to the end title, except where its corner is taken */}
          <Sequence name="Watermark" from={at(0)} durationInFrames={END_TITLE - at(0)}>
            <Box>
              <Watermark frames={END_TITLE - at(0)} hidden={CORNER_TAKEN} />
            </Box>
          </Sequence>
          <Sequence name="Tuning screen" from={TUNING_AT} durationInFrames={TUNING.frames}>
            <TuningPanel {...TUNING} />
          </Sequence>
          <Sequence name="Tuning screen again" from={at(TUNING_AGAIN.from)} durationInFrames={TUNED_AGAIN.frames}>
            <TuningPanel {...TUNED_AGAIN} />
          </Sequence>
          <Sequence name="Title" from={TITLE_AT} durationInFrames={CUES.leave.at + CUES.leave.frames}>
            <PlacedTitle />
          </Sequence>
          {CHANGES.map((change) => {
            const frames = (change.to - change.from) * FRAMES_PER_TICK;
            return (
              <Sequence key={change.title} name={change.title} from={at(change.from)} durationInFrames={frames}>
                <Box>
                  {change.icons[0] === 'count' && <HornDisplay frames={frames} />}
                  {change.from === GLOW_UP.from && <GlowUp frames={frames} />}
                  {change.icons[0] === 'grass_block' && <Loaders frames={frames} />}
                  <ChangeCard change={change} frames={frames} />
                </Box>
              </Sequence>
            );
          })}
          <Sequence name="Just the concert" from={at(THANKS.concert)} durationInFrames={(THANKS.end - THANKS.concert) * FRAMES_PER_TICK}>
            <Box>
              <ConcertStrip frames={(THANKS.end - THANKS.concert) * FRAMES_PER_TICK} />
            </Box>
          </Sequence>
          <Sequence name="End" from={END_TITLE}>
            <Box>
              <EndTitle />
            </Box>
          </Sequence>
        </AbsoluteFill>
        <Audio src={staticFile(`footage/${take}.wav`)} />
      </AbsoluteFill>
      {STARTS.map(({ name, from }) => (
        <Marker key={name} from={from} name={name} color="#e79a24">
          {name}
        </Marker>
      ))}
      <Marker from={2717}>Dopppler</Marker>
    </>
  );
};

/** Lays out in 1920x1080 and fills any size. */
const Box: React.FC<{ children: React.ReactNode }> = ({ children }) => (
  <div style={{ position: 'absolute', width: WIDTH, height: HEIGHT, transform: `scale(${useVideoConfig().width / WIDTH})`, transformOrigin: 'top left' }}>{children}</div>
);
