/** A shot of the camera: the tick of the clip where it starts, and what is in the middle of the short, from its start to its end. */
export interface Shot {
  from: number;
  /** 0 is the left edge of the film and 1 the right one. The short is 0.316 wide. */
  x: [number, number];
}

export const SHOTS: Shot[] = [
  { from: 8, x: [0.505, 0.505] },
  // The horn and the conductor
  { from: 100, x: [0.5, 0.45] },
  { from: 334, x: [0.5, 0.5] },
  { from: 677, x: [0.515, 0.505] },
  // The conductor, with the horns on the right
  { from: 753, x: [0.44, 0.53] },
  { from: 837, x: [0.5, 0.39] },
  { from: 909, x: [0.44, 0.48] },
  // Along the wall of horns
  { from: 1005, x: [0.38, 0.62] },
  { from: 1053, x: [0.5, 0.5] },
  { from: 1137, x: [0.55, 0.54] },
  // Beside the conductor, whose head would be right behind the horns of the glow up
  { from: 1257, x: [0.71, 0.73] },
  // The conductor starts at the very left
  { from: 7981, x: [0.165, 0.345] },
  { from: 8053, x: [0.42, 0.5] },
  // Still on the wall, and then the conductor comes into the middle
  { from: 8113, x: [0.5, 0.5] },
];
