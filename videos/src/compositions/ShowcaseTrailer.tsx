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
} from '../components/ClipWhipTransition';
import {
  FoghornIntroTransition,
  REVEAL_START,
} from '../components/FoghornIntroTransition';
import {
  WRENCH_SECTION_DURATION_FRAMES,
  WrenchPitchSection,
} from '../components/WrenchPitchSection';
import { FROG_BLAST, REVEAL_END } from '../data/intro';

export const ACT1_TO_ACT2_OVERLAP = 16;
export const ACT2_START_LOCAL = CONTENT_DURATION_FRAMES - ACT1_TO_ACT2_OVERLAP;
export const ACT2_START_GLOBAL = REVEAL_START + ACT2_START_LOCAL;

export const SHOWCASE_DURATION_FRAMES =
  REVEAL_START + ACT2_START_LOCAL + WRENCH_SECTION_DURATION_FRAMES;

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

// Background music (ElevenLabs take A, extended to 104.1 s by repeating one
// 4-bar phrase so it also covers the 5 s outro). It plays from frame 0, is
// "suppressed" to silence the moment the Frogship's foghorn blasts, and comes
// back with the shockwave reveal (the first transition into the content).
const MUSIC_VOLUME = 0.22;
const MUSIC_FADE_IN = 12;
const MUSIC_DUCK_FRAMES = 10;
const MUSIC_FADE_OUT = 120;

const musicVolume = (f: number) =>
  interpolate(
    f,
    [
      0,
      MUSIC_FADE_IN,
      FROG_BLAST,
      FROG_BLAST + MUSIC_DUCK_FRAMES,
      REVEAL_START,
      REVEAL_END,
      SHOWCASE_DURATION_FRAMES - MUSIC_FADE_OUT,
      SHOWCASE_DURATION_FRAMES,
    ],
    [0, MUSIC_VOLUME, MUSIC_VOLUME, 0, 0, MUSIC_VOLUME, MUSIC_VOLUME, 0],
    { extrapolateLeft: 'clamp', extrapolateRight: 'clamp' },
  );

const BackgroundMusic: React.FC = () => (
  <Audio src={staticFile('music/showcase_bg.mp3')} volume={musicVolume} />
);

export const ShowcaseTrailer: React.FC = () => {
  return (
    <>
      <FoghornIntroTransition>
        <ShowcaseContent />
      </FoghornIntroTransition>
      <BackgroundMusic />
    </>
  );
};
