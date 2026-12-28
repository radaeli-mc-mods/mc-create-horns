import React from 'react';
import { AbsoluteFill, Audio, OffthreadVideo, Sequence, interpolate, staticFile, useCurrentFrame, useVideoConfig } from 'remotion';
import { FPS, HEIGHT, WIDTH } from '../music';
import { Title, TitleCues } from './TitleIntro';

/** The 4K take is shown pixel by pixel. The draft is only to place things. */
export const SIZES = { draft: { width: WIDTH, height: HEIGHT }, '4k': { width: 3840, height: 2160 } };

/** Frame of the first note of the movement, after the prelude: tick 358 of the clip in the game. */
const FIRST_NOTE = 1071;
export const OPENING_FRAMES = FIRST_NOTE + 20 * FPS;
const FADE_OUT = 30;

/** While the conductor walks back and the picture opens. */
export const TITLE_AT = 750;
export const CUES: TitleCues = {
  title: { at: 0, frames: 60 },
  scooter: { at: 46, frames: 50, plays: 96 },
  bulb: { at: 60, frames: 50, plays: 114 },
  version: { at: 170, frames: 60 },
  // Three short notes, and gone when the long one starts
  leave: { at: FIRST_NOTE - TITLE_AT, frames: 27 },
};
/** Over the curtains, with the audience and the conductor free. */
const TITLE_SCALE = 0.54;
const TITLE_TOP = -16;

/** What the full concert opens with, as it would go to YouTube. The takes come from the game: see README.md. */
export const Opening: React.FC<{ take: keyof typeof SIZES }> = ({ take }) => {
  const left = interpolate(useCurrentFrame(), [OPENING_FRAMES - FADE_OUT, OPENING_FRAMES - 1], [1, 0], { extrapolateLeft: 'clamp' });
  return (
    <AbsoluteFill style={{ backgroundColor: 'black' }}>
      <AbsoluteFill style={{ opacity: left }}>
        <OffthreadVideo muted src={staticFile(`footage/opening-${take}.mp4`)} style={{ width: '100%', height: '100%' }} />
      </AbsoluteFill>
      <Sequence name="Title" from={TITLE_AT} durationInFrames={CUES.leave.at + CUES.leave.frames}>
        <PlacedTitle />
      </Sequence>
      <Audio
        src={staticFile('footage/opening.wav')}
        volume={(at) => interpolate(at, [OPENING_FRAMES - FADE_OUT, OPENING_FRAMES - 1], [1, 0], { extrapolateLeft: 'clamp' })}
      />
    </AbsoluteFill>
  );
};

export const PlacedTitle: React.FC = () => {
  const frame = useCurrentFrame();
  const unit = useVideoConfig().width / WIDTH;
  const { title, leave } = CUES;
  const shade = interpolate(frame, [title.at, title.at + title.frames, leave.at, leave.at + leave.frames], [0, 1, 1, 0], {
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
  });
  return (
    <>
      <AbsoluteFill
        style={{ opacity: shade, background: 'radial-gradient(ellipse 48% 42% at 50% 24%, rgba(0, 0, 0, 0.6), rgba(0, 0, 0, 0.35) 55%, transparent)' }}
      />
      <div
        style={{
          position: 'absolute',
          width: WIDTH,
          height: HEIGHT,
          left: (WIDTH * unit * (1 - TITLE_SCALE)) / 2,
          top: TITLE_TOP * unit,
          transform: `scale(${TITLE_SCALE * unit})`,
          transformOrigin: 'top left',
        }}
      >
        <Title cues={CUES} />
      </div>
    </>
  );
};
