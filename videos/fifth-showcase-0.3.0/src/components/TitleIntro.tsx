import React from 'react';
import { AbsoluteFill, Easing, Img, interpolate, staticFile, useCurrentFrame } from 'remotion';

/** Frames of each entrance. Nothing bounces: everything slows down into its place. */
interface Cue {
  at: number;
  frames: number;
}

export interface TitleCues {
  title: Cue;
  scooter: Cue & { plays: number };
  bulb: Cue & { plays: number };
  version: Cue;
  leave: Cue;
}

const ALONE: TitleCues = {
  title: { at: 20, frames: 70 },
  scooter: { at: 84, frames: 60, plays: 156 },
  bulb: { at: 100, frames: 60, plays: 184 },
  version: { at: 262, frames: 90 },
  leave: { at: 450, frames: 45 },
};
export const TITLE_INTRO_FRAMES = ALONE.leave.at + ALONE.leave.frames + 15;

const TITLE_BOX = { left: 360, top: 186, width: 1200, height: (1200 * 999) / 2048 };
const VERSION_BOX = { left: 693, top: 810, width: 534, height: 190 };
/** How far above its place the version starts, in px. */
const VERSION_RISE = 14;

interface Horn {
  /** Frame sequence in public/anim/. */
  id: string;
  frames: number;
  /** Where the sprite is, in fractions of the title: the places of title_with_horns.png. */
  x: number;
  y: number;
  width: number;
  height: number;
  /** The point fixed to the title, in fractions of the sprite. */
  root: [x: number, y: number];
}

const SCOOTER_HORN: Horn = {
  id: 'scooter_beep_title', frames: 180, x: -0.10288, y: -0.01436, width: 0.21679, height: 0.49764, root: [0.808, 0.788],
};
const BULB_HORN: Horn = {
  id: 'bulb_horn_title', frames: 180, x: 0.83007, y: -0.17066, width: 0.34888, height: 0.78477, root: [0.182, 0.855],
};

const clamp = { extrapolateLeft: 'clamp', extrapolateRight: 'clamp' } as const;
const settle = Easing.bezier(0.22, 1, 0.36, 1);
const soft = Easing.inOut(Easing.sin);

const progress = (frame: number, { at, frames }: { at: number; frames: number }, easing: (t: number) => number) =>
  interpolate(frame, [at, at + frames], [0, 1], { ...clamp, easing });

/** The title, the horns that come out from behind it and play without sound, and then, quietly, the version. */
export const TitleIntro: React.FC = () => (
  <AbsoluteFill style={{ backgroundColor: 'black' }}>
    <Title cues={ALONE} />
  </AbsoluteFill>
);

/** The same over any picture, in a box of 1920x1080. */
export const Title: React.FC<{ cues: TitleCues }> = ({ cues }) => {
  const frame = useCurrentFrame();
  const title = progress(frame, cues.title, settle);
  const version = progress(frame, cues.version, soft);
  return (
    <AbsoluteFill style={{ opacity: 1 - progress(frame, cues.leave, soft) }}>
      <Img
        src={staticFile('brand/version.png')}
        style={{
          position: 'absolute',
          ...VERSION_BOX,
          opacity: version,
          transform: `translateY(${-VERSION_RISE * (1 - progress(frame, cues.version, settle))}px)`,
        }}
      />
      <HornView horn={SCOOTER_HORN} cue={cues.scooter} />
      <HornView horn={BULB_HORN} cue={cues.bulb} />
      <Img
        src={staticFile('brand/title.png')}
        style={{
          position: 'absolute',
          ...TITLE_BOX,
          opacity: progress(frame, cues.title, soft),
          transform: `scale(${0.96 + 0.04 * title})`,
        }}
      />
    </AbsoluteFill>
  );
};

const HornView: React.FC<{ horn: Horn; cue: Cue & { plays: number } }> = ({ horn, cue }) => {
  const frame = useCurrentFrame();
  if (frame < cue.at) return null;
  const out = progress(frame, cue, settle);
  const index = Math.min(horn.frames - 1, Math.max(0, frame - cue.plays));
  const [rootX, rootY] = horn.root;
  // From behind the title, towards its center
  const hideX = (0.5 - horn.x - rootX * horn.width) * TITLE_BOX.width * 0.5;
  const hideY = (0.5 - horn.y - rootY * horn.height) * TITLE_BOX.height * 0.5;
  return (
    <Img
      src={staticFile(`anim/${horn.id}/${String(index).padStart(4, '0')}.png`)}
      style={{
        position: 'absolute',
        left: TITLE_BOX.left + horn.x * TITLE_BOX.width,
        top: TITLE_BOX.top + horn.y * TITLE_BOX.height,
        width: horn.width * TITLE_BOX.width,
        height: horn.height * TITLE_BOX.height,
        transformOrigin: `${rootX * 100}% ${rootY * 100}%`,
        transform: `translate(${(1 - out) * hideX}px, ${(1 - out) * hideY}px) scale(${0.5 + 0.5 * out})`,
        opacity: interpolate(frame - cue.at, [0, 8], [0, 1], clamp),
      }}
    />
  );
};
