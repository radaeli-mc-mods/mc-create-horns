/** What the video tells about 0.3.0, in the words of the changelog but shorter. */
export interface Change {
  /** One or two words. */
  title: string;
  /** Two short lines for the player. */
  lines: [string, string];
  /** Files in public/icons/, one after the other. */
  icons: string[];
  /** Ticks of the music, from the first note. Each card comes in with a shot of the camera and leaves before the next one. */
  from: number;
  to: number;
}

export const CHANGES: Change[] = [
  {
    // The crescendo after the first theme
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
    icons: ['diesel_train_horn'],
    from: 554,
    to: 690,
  },
  {
    // The call of the horns, at 713
    title: 'NEW HORNS',
    lines: ['Two grand steam whistles and the Jericho', 'Siren, which can wail with your airspeed.'],
    icons: ['ocean_liner_whistle', 'british_whistle', 'jericho_siren'],
    from: 712,
    to: 892,
  },
  {
    // The gentle theme
    title: 'GLOW UP',
    lines: ['All 12 original horns are back with remade', 'models, textures and moving parts.'],
    icons: ['truck_airhorn_old', 'truck_airhorn'],
    from: 903,
    to: 1026,
  },
  {
    // Loud again
    title: 'HELLO, 1.20.1',
    lines: ['Play all 15 horns on Minecraft 1.20.1 too,', 'on both Forge and Fabric.'],
    icons: ['grass_block'],
    from: 1035,
    to: 1160,
  },
];
