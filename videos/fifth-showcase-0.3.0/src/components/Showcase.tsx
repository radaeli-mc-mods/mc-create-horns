import React from 'react';
import { AbsoluteFill, Audio, Easing, OffthreadVideo, Sequence, interpolate, staticFile, useCurrentFrame, useVideoConfig } from 'remotion';
import { CHANGES } from '../data/changes';
import { FPS, FRAMES_PER_TICK, HEIGHT, WIDTH } from '../music';
import { ChangeCard } from './ChangeCard';
import { BLUR, EndTitle } from './EndTitle';
import { CUES, PlacedTitle, TITLE_AT } from './Opening';

/** Ticks of the clip in the game, from MovementClip and Finale: the first note, the end of the last one, and the title. */
const FIRST_NOTE = 358;
const LAST_NOTE = FIRST_NOTE + 7761;
const END_TITLE = (LAST_NOTE + 146) * FRAMES_PER_TICK;
export const SHOWCASE_FRAMES = END_TITLE + 5 * FPS;
const FADE_OUT = 24;

const clamp = { extrapolateLeft: 'clamp', extrapolateRight: 'clamp' } as const;

/**
 * The whole video of 0.3.0: the concert as the game played it, the title, the changelog and the end. The picture and the sound
 * are one take in public/footage/, `<take>.mp4` and `<take>.wav`: see README.md.
 */
export const Showcase: React.FC<{ take: string }> = ({ take }) => {
  const frame = useCurrentFrame();
  const unit = useVideoConfig().width / WIDTH;
  const blur = interpolate(frame, [END_TITLE + BLUR.at, END_TITLE + BLUR.at + BLUR.frames], [0, 1], { ...clamp, easing: Easing.inOut(Easing.sin) });
  const left = interpolate(frame, [SHOWCASE_FRAMES - FADE_OUT, SHOWCASE_FRAMES - 1], [1, 0], clamp);
  return (
    <AbsoluteFill style={{ backgroundColor: 'black' }}>
      <AbsoluteFill style={{ opacity: left }}>
        <OffthreadVideo
          muted
          src={staticFile(`footage/${take}.mp4`)}
          // The blur takes in the black around the picture, so it grows a little over the edges
          style={{ width: '100%', height: '100%', ...(blur > 0 && { filter: `blur(${18 * unit * blur}px) brightness(${1 - 0.42 * blur})`, transform: `scale(${1 + 0.045 * blur})` }) }}
        />
        <Sequence name="Title" from={TITLE_AT} durationInFrames={CUES.leave.at + CUES.leave.frames}>
          <PlacedTitle />
        </Sequence>
        {CHANGES.map((change) => {
          const frames = (change.to - change.from) * FRAMES_PER_TICK;
          return (
            <Sequence key={change.title} name={change.title} from={(FIRST_NOTE + change.from) * FRAMES_PER_TICK} durationInFrames={frames}>
              <Box>
                <ChangeCard change={change} frames={frames} />
              </Box>
            </Sequence>
          );
        })}
        <Sequence name="End" from={END_TITLE}>
          <Box>
            <EndTitle />
          </Box>
        </Sequence>
      </AbsoluteFill>
      <Audio src={staticFile(`footage/${take}.wav`)} />
    </AbsoluteFill>
  );
};

/** Lays out in 1920x1080 and fills any size. */
const Box: React.FC<{ children: React.ReactNode }> = ({ children }) => (
  <div style={{ position: 'absolute', width: WIDTH, height: HEIGHT, transform: `scale(${useVideoConfig().width / WIDTH})`, transformOrigin: 'top left' }}>{children}</div>
);
