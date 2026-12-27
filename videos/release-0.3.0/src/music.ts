/** The score, the cuts and the marks all count game ticks from the first note: 50 ms, or 3 frames. */
export const FPS = 60;
export const FRAMES_PER_TICK = 3;
export const WIDTH = 1920;
export const HEIGHT = 1080;

export interface Source {
  /** File in public/. */
  file: string;
  /** Second of the file where the first note sounds. */
  firstNote: number;
}

/**
 * The recording of `/showcase play fifth_symphony_movement`, for example
 * `{ file: 'footage/movement.mp4', firstNote: 2.5 }`. While it is null, the animatic stands in for it.
 */
export const RECORDING: Source | null = null;

/** Sound of a silent rehearsal of the movement, captured from the game, only for the animatic. */
export const REHEARSAL: Source = { file: 'animatic/movement.mp3', firstNote: 2.681 };
