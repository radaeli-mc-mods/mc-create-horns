/** What the video tells about 0.3.0, in the words of the changelog but shorter. */
export interface Change {
  /** One or two words. */
  title: string;
  /** Three short lines for the player. */
  lines: [string, string, string];
  /** Files in public/icons/, one after the other, or `doppler`, `count` or `glow`, which are drawn. */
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

export const CHANGES: Change[] = [
  {
    // Before the first note, while the conductor tunes the horn: see TuningPanel.tsx
    title: 'PERFECT PITCH',
    lines: ['Tune any horn to 25 notes and', '4 chords, then quill it with', 'your redstone signal.'],
    icons: ['wrench'],
    from: -256,
    to: -153,
  },
  {
    // The crescendo, which gets nearer as well. The whole orchestra after it has no card
    title: 'DOPPLER EFFECT',
    lines: ['Horns rise in pitch as they', 'race toward you and drop as', 'they speed away.'],
    icons: ['doppler'],
    from: 330,
    to: 478,
  },
  {
    // The call of the horns, at 713
    title: 'NEW HORNS',
    lines: ['Two grand steam whistles and', 'the Jericho Siren, which can', 'wail with your airspeed.'],
    icons: ['count'],
    from: NEW_HORNS.from,
    to: NEW_HORNS.to,
  },
  {
    // The gentle theme, with the horns under it: see GlowUp.tsx
    title: 'GLOW UP',
    lines: ['All 12 original horns are back', 'with remade models, textures', 'and moving parts.'],
    icons: ['glow'],
    from: GLOW_UP.from,
    to: GLOW_UP.to,
  },
  {
    // The last chords of the movement
    title: 'HELLO, 1.20.1',
    lines: ['Play all 15 horns on', 'Minecraft 1.20.1 too, on', 'both Forge and Fabric.'],
    icons: ['grass_block'],
    from: 7625,
    to: 7755,
  },
];
