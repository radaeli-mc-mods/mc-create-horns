// node tools/audio/synth/horn-clips.mjs [horn ...]
// Every clip that the mod ships: one set for each note of two octaves around the pitch of the horn, as loud as its
// recording played at the speed of that note, and tuned to the scale. Horns with `mids` in their recipe are louder
// than the recording instead: see mids.mjs. Writes WAV files; horn_clips.py makes them .ogg.
import fs from 'node:fs';
import path from 'node:path';
import {BEATS, DRAFTS, draft} from './drafts.mjs';
import {OUT_DIR, ROOT, fromDb, peak, writeWav} from './dsp.mjs';
import {addMids} from './mids.mjs';
import {atNote} from './note.mjs';
import {loudness, press, recordedClips, startOverlap, synthClips} from './press.mjs';
import {hornsFromArgs, loadProfile} from './profile.mjs';
import {RECIPES} from './recipes.mjs';

const OCTAVE = 12; // HornTuning: note 0 is an octave below the recording, note 24 an octave above
const PRESS_SECONDS = 2;
const TOP = 0.89; // -1 dBFS
// The game hands over from start to loop on its own ticks, which run late whenever a frame does. The start clip goes on
// into the loop by at least this much, in whole beats for PulseLock, so that it is never over before the loop is up.
const OVERLAP_SECONDS = 0.5;

const java = fs.readFileSync(path.join(ROOT, 'shared/src/main/java/com/radaeli/create_horns/registry/HornDefinitions.java'), 'utf8');
const recordedHz = (horn) => Number(java.slice(java.indexOf(`id("${horn}")`)).match(/\.tuned\(([\d.]+)\)/)[1]);

/** Semitones from the recording to the closest note of the scale, from the pitches in HornDefinitions. */
function tuningFix(horn) {
  const semitone = 12 * Math.log2(recordedHz(horn) / 440);
  return Math.round(semitone) - semitone;
}

for (const horn of hornsFromArgs(Object.keys(DRAFTS))) {
  const p = DRAFTS[horn] ? {...draft(horn, Object.keys(DRAFTS[horn])[0]).p, horn, beats: BEATS[horn]} : loadProfile(horn);
  const dir = path.join(OUT_DIR, 'clips', horn);
  fs.mkdirSync(dir, {recursive: true});
  const shipped = recordedClips(horn);
  const temp = path.join(dir, 'loudness.tmp.wav');
  const fix = tuningFix(horn);
  const mids = RECIPES[horn]?.mids;
  const save = (note, clips, gain = 1) => {
    for (const [part, x] of Object.entries(clips)) writeWav(path.join(dir, `${note}_${part}.wav`), x.map((v) => v * gain));
  };
  let lowered = 0;
  let limitedPeaks = 0;
  for (let note = 0; note <= 2 * OCTAVE; note++) {
    const semitones = note - OCTAVE + fix;
    const tuned = atNote(p, semitones);
    const beat = p.beats ? tuned.period / Math.round(p.beats * 2 ** (semitones / OCTAVE)) : 0;
    const overlap = beat ? Math.ceil(OVERLAP_SECONDS / beat) * beat : OVERLAP_SECONDS;
    const clips = synthClips(tuned, overlap);
    if (mids) {
      const {clips: loud, cutDb} = addMids(clips, mids, startOverlap(tuned, overlap));
      limitedPeaks = Math.max(limitedPeaks, cutDb);
      save(note, loud);
      continue;
    }
    // measured at half level, so that nothing clips
    const half = Object.fromEntries(Object.entries(clips).map(([part, x]) => [part, x.map((v) => v / 2)]));
    const wanted = loudness(press(horn, shipped, PRESS_SECONDS, 2 ** (semitones / OCTAVE)).map((v) => v / 2), temp);
    const gain = fromDb(wanted - loudness(press(horn, half, PRESS_SECONDS), temp));
    const limited = Math.min(gain, TOP / Math.max(...Object.values(clips).map(peak)));
    lowered = Math.max(lowered, 20 * Math.log10(gain / limited));
    save(note, clips, limited);
  }
  fs.rmSync(temp, {force: true});
  console.log(`${horn}: ${2 * OCTAVE + 1} notes, tuned by ${Math.round(100 * fix)} cents${
    lowered > .1 ? `, up to ${lowered.toFixed(1)} dB quieter than the recording to avoid clipping` : ''}${mids ? `, mids added, peaks lowered by up to ${limitedPeaks.toFixed(1)} dB` : ''}`);
}
