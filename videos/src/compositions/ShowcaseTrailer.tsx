import React from 'react';
import {
  AbsoluteFill,
  Audio,
  Easing,
  Sequence,
  interpolate,
  staticFile,
  useCurrentFrame,
} from 'remotion';
import {
  CONTENT_DURATION_FRAMES,
  ClipWhipTransition,
  SCHEDULED_CLIPS,
} from '../components/ClipWhipTransition';
import { FoghornIntroTransition } from '../components/FoghornIntroTransition';
import {
  WRENCH_SECTION_DURATION_FRAMES,
  WRENCH_SKY_OUTRO_FROM,
  WrenchPitchSection,
} from '../components/WrenchPitchSection';
import { OutroStage } from '../components/OutroStage';
import { HORN_ACTIVITY } from '../data/hornActivity';
import { EXIT_START, FROG_BLAST } from '../data/intro';

export const ACT1_TO_ACT2_OVERLAP = 16;
export const ACT2_START_LOCAL = CONTENT_DURATION_FRAMES - ACT1_TO_ACT2_OVERLAP;
// The content starts at frame 0 (the intro is laid over the Bike Bell take's sky shot).
export const ACT2_START_GLOBAL = ACT2_START_LOCAL;

export const SHOWCASE_DURATION_FRAMES =
  ACT2_START_LOCAL + WRENCH_SECTION_DURATION_FRAMES;

// The outro starts as the camera cranes up from the Ship Foghorn into the closing sky shot.
export const OUTRO_START_GLOBAL = ACT2_START_GLOBAL + WRENCH_SKY_OUTRO_FROM;

const ShowcaseContent: React.FC = () => {
  const frame = useCurrentFrame();

  const act1ExitRaw = interpolate(
    frame,
    [ACT2_START_LOCAL, CONTENT_DURATION_FRAMES],
    [0, 1],
    {
      extrapolateLeft: 'clamp',
      extrapolateRight: 'clamp',
    },
  );
  const act1Exit = Easing.inOut(Easing.cubic)(act1ExitRaw);
  const act1Scale = interpolate(act1Exit, [0, 1], [1, 0.9]);
  const act1Opacity = interpolate(act1Exit, [0, 1], [1, 0]);

  const act2EnterOpacity = interpolate(
    frame,
    [ACT2_START_LOCAL, ACT2_START_LOCAL + 10],
    [0, 1],
    {
      extrapolateLeft: 'clamp',
      extrapolateRight: 'clamp',
    },
  );

  return (
    <AbsoluteFill style={{ backgroundColor: '#161412' }}>
      {/* Act 1: 12 Individual Horns */}
      <Sequence from={0} durationInFrames={CONTENT_DURATION_FRAMES}>
        <AbsoluteFill
          style={{
            transform: act1Exit > 0 ? `scale(${act1Scale})` : undefined,
            opacity: act1Opacity,
          }}
        >
          <ClipWhipTransition />
        </AbsoluteFill>
      </Sequence>

      {/* Act 2: Wrench Pitch Tuning (Fullscreen takes) */}
      <Sequence
        from={ACT2_START_LOCAL}
        durationInFrames={WRENCH_SECTION_DURATION_FRAMES}
      >
        <AbsoluteFill style={{ opacity: act2EnterOpacity }}>
          <WrenchPitchSection />
        </AbsoluteFill>
      </Sequence>
    </AbsoluteFill>
  );
};

// Background music: ElevenLabs take A, extended to 128.6 s by repeating
// phrases at 29.5 s (4 bars), 53.9 s (4 bars) and 62.3 s (8 bars). It starts
// 10.6 s in, skipping most of the ticking intro, so the full band comes in
// (track 15.735 s, a downbeat) exactly at EXIT_START, as the camera starts
// craning down onto the Bike Bell. The leftover ticks play under the title
// drop, are "suppressed" to silence by the Frogship's foghorn blast, and the
// band comes back on that downbeat.
const MUSIC_VOLUME = 0.198; // 0.22 lowered by 10%
const MUSIC_BAND_IN_SEC = 15.735;
const MUSIC_START_FROM = Math.round(MUSIC_BAND_IN_SEC * 60) - EXIT_START;
const MUSIC_FADE_IN = 12;
const MUSIC_DUCK_FRAMES = 10;
const MUSIC_RETURN_FRAMES = 4; // snaps back just before the downbeat
const MUSIC_FADE_OUT = 120;

// While the horns are being presented (Act 1), the music sits 50% lower: one continuous duck from the first
// Bike Bell ring to the end of the last presentation horn (per-horn ducking pumped on the short transitions).
const HORN_DUCK = 0.5;
const HORN_DUCK_ATTACK = 12;
const HORN_DUCK_RELEASE = 30;
const HORN_WINDOWS: [number, number][] = SCHEDULED_CLIPS.flatMap((clip) =>
  (HORN_ACTIVITY[clip.id] ?? []).map(([s, e]): [number, number] => [
    clip.from + Math.max(0, s - clip.startFrom),
    clip.from + Math.min(clip.duration, e - clip.startFrom),
  ]),
).filter(([s, e]) => e > s);
const HORN_DUCK_START = Math.min(...HORN_WINDOWS.map(([s]) => s));
const HORN_DUCK_END = Math.max(...HORN_WINDOWS.map(([, e]) => e));

const hornDuck = (f: number) =>
  1 -
  HORN_DUCK *
    interpolate(
      f,
      [
        HORN_DUCK_START - HORN_DUCK_ATTACK,
        HORN_DUCK_START,
        HORN_DUCK_END,
        HORN_DUCK_END + HORN_DUCK_RELEASE,
      ],
      [0, 1, 1, 0],
      { extrapolateLeft: 'clamp', extrapolateRight: 'clamp' },
    );

const musicVolume = (f: number) =>
  interpolate(
    f,
    [
      0,
      MUSIC_FADE_IN,
      FROG_BLAST,
      FROG_BLAST + MUSIC_DUCK_FRAMES,
      EXIT_START - MUSIC_RETURN_FRAMES,
      EXIT_START,
      SHOWCASE_DURATION_FRAMES - MUSIC_FADE_OUT,
      SHOWCASE_DURATION_FRAMES,
    ],
    [0, MUSIC_VOLUME, MUSIC_VOLUME, 0, 0, MUSIC_VOLUME, MUSIC_VOLUME, 0],
    { extrapolateLeft: 'clamp', extrapolateRight: 'clamp' },
  ) * hornDuck(f);

const BackgroundMusic: React.FC = () => (
  <Audio
    src={staticFile('music/showcase_bg.mp3')}
    startFrom={MUSIC_START_FROM}
    volume={musicVolume}
  />
);

export const ShowcaseTrailer: React.FC = () => {
  return (
    <>
      <FoghornIntroTransition>
        <ShowcaseContent />
      </FoghornIntroTransition>
      <Sequence from={OUTRO_START_GLOBAL}>
        <OutroStage />
      </Sequence>
      <BackgroundMusic />
    </>
  );
};
