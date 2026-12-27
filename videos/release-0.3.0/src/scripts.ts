import { FRAMES_PER_TICK } from './music';

/** What each hit brings in: the first word, the whole title, the horns behind it and the version. */
export type Reveal = 'word' | 'title' | 'horns' | 'version';

export interface Mark {
  at: number;
  reveal: Reveal[];
}

/** A logo that builds up mark by mark, and leaves at `until` or stays to the end. */
export interface LogoCue {
  marks: Mark[];
  until?: number;
}

/** Black, before the picture opens. Its marks count from its own start. */
export interface Intro {
  ticks: number;
  /** File in public/, made by scripts/make-intro-sounds.py. */
  sound: string;
  logo: LogoCue;
}

export interface Script {
  id: string;
  intro?: Intro;
  /** Ticks of the music, from the first note. Negative is before it. */
  from: number;
  to: number;
  logo?: LogoCue;
}

/** The horns look for the note out of order, go quiet, and one is late. */
const TUNING: Intro = {
  ticks: 100,
  sound: 'sound/tuning.mp3',
  logo: {
    marks: [
      { at: 19, reveal: ['word'] },
      { at: 32, reveal: ['title'] },
      { at: 40, reveal: ['horns'] },
    ],
    until: 96,
  },
};

/** Three taps of the baton, a part of the logo on each. */
const BATON: Intro = {
  ticks: 48,
  sound: 'sound/baton.mp3',
  logo: {
    marks: [
      { at: 14, reveal: ['word'] },
      { at: 23, reveal: ['title'] },
      { at: 32, reveal: ['horns'] },
    ],
    until: 44,
  },
};

const LAST_CHORDS: LogoCue = {
  marks: [
    { at: 7733, reveal: ['word'] },
    { at: 7745, reveal: ['title', 'horns'] },
    { at: 7757, reveal: ['version'] },
  ],
};

/** The conductor raises the sticks in these ticks. */
const LEAD = -50;
const PROTOTYPE = { from: LEAD, to: 110 };

export const SCRIPTS: Script[] = [
  // Prototypes of the intros, up to the first notes
  { id: 'IntroDirect', ...PROTOTYPE },
  { id: 'IntroTuning', intro: TUNING, ...PROTOTYPE },
  { id: 'IntroBaton', intro: BATON, ...PROTOTYPE },
  // The whole movement, without a cut. The intro and the outro are not chosen yet
  { id: 'FullConcert', from: LEAD, to: 7851, logo: LAST_CHORDS },
];

export const introFrames = (script: Script) => (script.intro?.ticks ?? 0) * FRAMES_PER_TICK;

export const musicFrames = (script: Script) => (script.to - script.from) * FRAMES_PER_TICK;
