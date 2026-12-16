import { VIDEO_HEIGHT } from './clips';

// Intro timeline (frames at 60 fps): empty -> title drops -> horns emerge from behind it (silent; only the bulb
// squeezes) -> Frogship (placeholder) drops onto the title and blasts -> shockwave reveal into the content.

export const TITLE_DROP_START = 24;
export const TITLE_IMPACT = 44;

export const SCOOTER_EMERGE = 60;
export const BULB_EMERGE = 72;

// Whooshes (public/sfx, picked in sfx-src/elevenlabs/sources.json). `lead` = frames from the start of the file to
// the point that lands on `at`: the sound onset for the horns, the loudness peak for the title (it swells as the
// title, eased-in and off screen for the first half of its fall, rushes in, peaking just before it lands).
export const SFX = {
  title: { src: 'sfx/title_woosh.mp3', at: TITLE_IMPACT - 2, lead: 8, volume: 0.85 },
  scooter: { src: 'sfx/horn_woosh_a.mp3', at: SCOOTER_EMERGE, lead: 5, volume: 0.9 },
  bulb: { src: 'sfx/horn_woosh_b.mp3', at: BULB_EMERGE, lead: 8, volume: 0.9 },
} as const;

// Frame 0 of the bulb's sprite sequence (it squeezes at meta.triggerFrames[0], ~30 frames later).
// The scooter stays on its rest frame.
export const BULB_PLAY = 104;

export const FROG_DROP_START = 158;
export const FROG_IMPACT = 178;
// The landing settles for 0.2 s before the blast (sound, sprite animation and rumble) starts.
export const FROG_BLAST = FROG_IMPACT + 12;
// The Frogship's weight shoves the title (and everything on it) down for good on impact.
export const FROG_PUSH_PX = 70;
// Frogship (ship_foghorn side view) width, as a fraction of the title width: HORNS spans ~0.75.
export const FROG_WIDTH_OF_TITLE = 0.82;

export const REVEAL_START = FROG_BLAST + 118;
export const REVEAL_END = REVEAL_START + 32;
export const SHAKE_END = REVEAL_END + 4;

// Layout: the title lands centred on screen; a horn that would leave the frame (closer than the margin) is
// scaled down about its root, so it stays attached to the title where the Blockbench scene put it.
export const TITLE_WIDTH = 760;
export const TITLE_ASPECT = 3995 / 8192; // height / width of docs/gallery/horns_&_whistles.png
export const TITLE_TOP = (VIDEO_HEIGHT - TITLE_WIDTH * TITLE_ASPECT) / 2;
export const GROUP_MARGIN_X = 24;

export const INTRO_SHOTS = {
  scooter: 'scooter_beep_title',
  bulb: 'bulb_horn_title',
  frog: 'ship_foghorn_side',
} as const;
