import { FRAMES_PER_TICK } from './music';

export interface Segment {
  /** Ticks of the music, from the first note. Negative is before it. */
  from: number;
  to: number;
  picture: 'stage' | 'black';
}

/** What each hit brings in: the first word, the whole title, the horns behind it and the version. */
export type Reveal = 'word' | 'title' | 'horns' | 'version';

export interface Mark {
  at: number;
  reveal: Reveal[];
}

export interface Script {
  id: string;
  segments: Segment[];
  /** Silent black ticks after the last segment. */
  hold: number;
  /** Each group is a logo that builds up mark by mark. It leaves at `until`, or stays to the end. */
  logos: { marks: Mark[]; until?: number }[];
}

const LAST_CHORDS: Mark[] = [
  { at: 7733, reveal: ['word'] },
  { at: 7745, reveal: ['title', 'horns'] },
  { at: 7757, reveal: ['version'] },
];

/** The second "ta-ta-ta-taaa" of the opening. */
const SECOND_MOTIF: Mark[] = [
  { at: 34, reveal: ['word'] },
  { at: 37, reveal: ['title'] },
  { at: 40, reveal: ['horns'] },
];

export const SCRIPTS: Script[] = [
  {
    // The horns play the first four notes and the logo plays the next four
    id: 'FourNotes',
    segments: [
      { from: -40, to: 32, picture: 'stage' },
      { from: 32, to: 77, picture: 'black' },
    ],
    hold: 45,
    logos: [{ marks: [...SECOND_MOTIF, { at: 43, reveal: ['version'] }] }],
  },
  {
    // The opening, joined to the end where the same motif comes back
    id: 'FirstAndLast',
    segments: [
      { from: -40, to: 323, picture: 'stage' },
      { from: 7527, to: 7841, picture: 'stage' },
    ],
    hold: 0,
    logos: [{ marks: LAST_CHORDS }],
  },
  {
    // The whole movement, without a cut
    id: 'FullConcert',
    segments: [{ from: -50, to: 7851, picture: 'stage' }],
    hold: 0,
    logos: [{ marks: LAST_CHORDS }],
  },
];

export const segmentFrames = (segment: Segment) => (segment.to - segment.from) * FRAMES_PER_TICK;

export const scriptFrames = (script: Script) =>
  script.segments.reduce((sum, segment) => sum + segmentFrames(segment), script.hold * FRAMES_PER_TICK);

/** Frame of the clip where a tick of the music plays. */
export const frameOf = (script: Script, tick: number) => {
  let start = 0;
  for (const segment of script.segments) {
    if (tick >= segment.from && tick < segment.to) return start + (tick - segment.from) * FRAMES_PER_TICK;
    start += segmentFrames(segment);
  }
  throw new Error(`${script.id} does not play tick ${tick}`);
};
