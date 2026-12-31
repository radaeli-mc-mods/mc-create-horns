/** What the video tells about 0.3.0, in the words of the changelog but shorter. */
export interface Change {
  /** One or two words. */
  title: string;
  /** Two short lines for the player. */
  lines: [string, string];
  /** Two more lines that take the place of the first ones at a tick of the music. */
  then?: { at: number; lines: [string, string] };
  /** Files in public/icons/, one after the other, or `doppler`, `count`, `glow` or `heart`, which are drawn. */
  icons: string[];
  /** Ticks of the music, from the first note. Each card comes in with a shot of the camera and leaves before the next one. */
  from: number;
  to: number;
}

/** Ticks of the music: three short notes and three long ones, one for each horn. See CountIcon.tsx and HornDisplay.tsx. */
export const NEW_HORNS = { from: 712, to: 892, hops: [736, 739, 742], hits: [745, 757, 769] };

/** Ticks of the music, and where each horn of the row twinkles once it is new: see GlowUp.tsx. */
export const GLOW_UP = {
  from: 903,
  to: 1033,
  horns: [
    { along: 0.16, top: 653 },
    { along: 0.41, top: 588 },
    { along: 0.9, top: 618 },
  ],
};

/**
 * Ticks of the music: the heart fills on two chords and beats on the next ones, `turn` is
 * when the text changes, `concert` is when the strip comes in, and the
 * card leaves at `to`, before the strip does at `end`. See HeartIcon.tsx and ConcertStrip.tsx.
 */
export const THANKS = { from: 1165, half: 1177, full: 1189, beats: [1201, 1213, 1225, 1237, 1249, 1261, 1273, 1285, 1297, 1309], turn: 1225, concert: 1249, to: 1329, end: 1341 };

export const CHANGES: Change[] = [
  {
    // The crescendo after the first theme, with the tuning screen under it: see TuningPanel.tsx
    title: 'PERFECT PITCH',
    lines: ['Tune any horn to 25 notes and 4 chords,', 'then quill it with your redstone signal.'],
    icons: ['wrench'],
    from: 400,
    to: 545,
  },
  {
    // The whole orchestra
    title: 'DOPPLER EFFECT',
    lines: ['Horns rise in pitch as they race toward you', 'and drop as they speed away.'],
    icons: ['doppler'],
    from: 554,
    to: 690,
  },
  {
    // The call of the horns, at 713
    title: 'NEW HORNS',
    lines: ['Two grand steam whistles and the Jericho', 'Siren, which can wail with your airspeed.'],
    icons: ['count'],
    from: NEW_HORNS.from,
    to: NEW_HORNS.to,
  },
  {
    // The gentle theme, with the horns under it: see GlowUp.tsx
    title: 'GLOW UP',
    lines: ['All 12 original horns are back with remade', 'models, textures and moving parts.'],
    icons: ['glow'],
    from: GLOW_UP.from,
    to: GLOW_UP.to,
  },
  {
    // Loud again
    title: 'HELLO, 1.20.1',
    lines: ['Play all 15 horns on Minecraft 1.20.1 too,', 'on both Forge and Fabric.'],
    icons: ['grass_block'],
    from: 1035,
    to: 1160,
  },
  {
    // Not a change: the end of the changelog. The rest of the video is only the concert
    title: 'THANK YOU!',
    lines: ['Thanks so much for playing and for the', 'initial reception.'],
    then: { at: THANKS.turn, lines: ["That's it for the changelog in this video!", 'You can read the full one on the mod pages.'] },
    icons: ['heart'],
    from: THANKS.from,
    to: THANKS.to,
  },
];
