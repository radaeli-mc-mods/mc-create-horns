// node tools/audio/synth/horn-clips.mjs [horn ...]
// Clips of the synthesized horns (new_<id>): one set for each note of two octaves around the recording, as loud as the
// shipped clips played at the speed of that note, and tuned to the scale. Horns with `mids` in their recipe are louder
// than the shipped ones instead: see mids.mjs. Writes WAV files; horn_clips.py makes them .ogg.
import fs from 'node:fs';
import path from 'node:path';
import {DRAFTS, draft} from './drafts.mjs';
import {OUT_DIR, ROOT, fromDb, peak, writeWav} from './dsp.mjs';
import {addMids} from './mids.mjs';
import {atNote} from './note.mjs';
import {loudness, press, shippedClips, synthClips} from './press.mjs';
import {hornsFromArgs, loadProfile} from './profile.mjs';
import {RECIPES} from './recipes.mjs';

const OCTAVE = 12; // HornTuning: note 0 is an octave below the recording, note 24 an octave above
const PRESS_SECONDS = 2;
const TOP = 0.89; // -1 dBFS
const OVERLAP_SECONDS = 0.05; // the start of a horn with a pulse runs on by at least this, in whole pulses, for PulseLock

const java = fs.readFileSync(path.join(ROOT, 'src/main/java/com/radaeli/create_horns/registry/HornDefinitions.java'), 'utf8');
const recordedHz = (horn) => Number(java.match(new RegExp(`synthesized\\(${horn.toUpperCase()}, ([\\d.]+)\\)`))?.[1]);
/** Horns without a recording: their settled draft is the profile. */
const drafted = Object.keys(DRAFTS).filter(recordedHz);

/** Semitones from the recording to the closest note of the scale, from the pitches in HornDefinitions. */
function tuningFix(horn) {
  const semitone = 12 * Math.log2(recordedHz(horn) / 440);
  return Math.round(semitone) - semitone;
}

for (const horn of hornsFromArgs(drafted)) {
  const p = DRAFTS[horn] ? {...draft(horn, Object.keys(DRAFTS[horn])[0]).p, horn} : loadProfile(horn);
  const dir = path.join(OUT_DIR, 'clips', horn);
  fs.mkdirSync(dir, {recursive: true});
  const shipped = shippedClips(horn);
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
    const [voice] = tuned.voices; // the only one of a drafted horn: a turn of its fundamental is the pulse
    const clips = synthClips(tuned, DRAFTS[horn] ? Math.ceil(OVERLAP_SECONDS * voice.f0) / voice.f0 : 0);
    if (mids) {
      const {clips: loud, cutDb} = addMids(clips, mids);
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
    lowered > .1 ? `, up to ${lowered.toFixed(1)} dB quieter than the shipped clips to avoid clipping` : ''}${mids ? `, mids added, peaks lowered by up to ${limitedPeaks.toFixed(1)} dB` : ''}`);
}
