// What each horn is made of. analyze.mjs turns a recipe plus the reference recording into a first profile.
//   loop    [start, end] in ms inside the steady part, a multiple of 10 ms apart
//   pitches fundamental of each note, in Hz (refined from the recording)
//   lines   how many extra tones outside the harmonic series to look for
//   body    false when a change of note moves the whole tone, as with a bigger or smaller bell (see note.mjs)
//   tracks  rebuild from the measured movement of every partial; value = measuring window in seconds
//   events  one-shots: a pitched part with its active time in seconds and its partials (or a list of tones)
//   mids    for horns too deep to sound loud: settings of addMids (mids.mjs), used by horn-clips.mjs only
//   hits    one-shots: how many short clicks to look for in what the tones leave over
export const RECIPES = {
  // Diaphragm in one 129 Hz bell; many weak harmonics and a long hall-like tail.
  airship_tyfon: {loop: [450, 2150], pitches: [129.15], lines: 0, tracks: .02},
  // Slow 85 Hz diaphragm: energy in harmonics 1-3, pitch falls into place during the first 150 ms.
  ship_foghorn: {loop: [1100, 4890], pitches: [85.0], lines: 0, mids: {mix: .8, drive: 5, top: 3200, level: -7}},
  // Toothed wheel against a diaphragm: 171 Hz series plus the tones of the ratchet around it.
  klaxon_horn: {loop: [350, 3950], pitches: [170.7], lines: 14, tracks: .02},
  // Same idea, bigger. The 483 Hz tone is not in the series and rings on after the release.
  submarine_klaxon: {loop: [500, 5500], pitches: [227.0], lines: 14},
  // Electric buzzer at 416 Hz; the loud resonance at 3.3-3.7 kHz is slightly off the series.
  scooter_beep: {loop: [300, 4980], pitches: [415.8], lines: 10, tracks: .02},
  // Two snail horns.
  car_dual_horn: {loop: [250, 5050], pitches: [403.4, 500.3], lines: 6, tracks: .025},
  // Coiled brass horn with a reed: one clean series, brightness arrives late.
  brass_bugle: {loop: [500, 4500], pitches: [461.2], lines: 0, tracks: .02},
  // Named a 5-chime, but the recording has two clear notes. 45 Hz apart, so the window is long enough to split them.
  diesel_train_horn: {loop: [450, 4850], pitches: [241.0, 285.8], lines: 6, tracks: .045},
  // Two air trumpets.
  truck_airhorn: {loop: [400, 4520], pitches: [207.2, 247.1], lines: 4},
  // Whistle bells sounding together, with a lot of steam between the tones.
  steam_chime_whistle: {loop: [560, 2810], pitches: [369.3, 467.8, 593.5, 704.2], lines: 12, bandsPerOctave: 12},
  // Squeeze and return: a click of the bulb, then two honks with different reeds.
  bulb_horn: {tracks: .01, hits: 60, events: [{hz: 430.6, active: [0.06, 0.215], partials: 32}, {hz: 500, active: [0.215, 0.515], partials: 28}]},
  // Two strikes of a small steel bell: a few ringing tones, plus the clatter of the hammer as short hits.
  bike_bell: {body: false, tracks: .012, hits: 150, events: [{hz: 1892, active: [0, 0.95], tones: [1892, 4600, 4780, 4960, 8100, 8340, 9790, 10150]}]},
};
