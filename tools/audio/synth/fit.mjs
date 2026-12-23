// node tools/audio/synth/fit.mjs <horn ...> [--rounds=6] [--write]
// Measures the reference recording and corrects the profile until the synth measures the same.
// Pitch, glide, envelope times, bands and slowDb are kept from the profile. Result: build/audio-synth/<horn>.fitted.json,
// or the profile itself with --write (this discards any change made by ear).
import path from 'node:path';
import {OUT_DIR, load, referencePath} from './dsp.mjs';
import {match} from './match.mjs';
import {hornsFromArgs, loadProfile, saveProfile} from './profile.mjs';

const roundsArg = process.argv.find((a) => a.startsWith('--rounds='));
const rounds = roundsArg ? Number(roundsArg.slice(9)) : 6;
if (!process.argv.slice(2).some((a) => !a.startsWith('--'))) throw new Error('name at least one horn');

for (const horn of hornsFromArgs()) {
  const p = loadProfile(horn);
  if (p.mode === 'tracks') throw new Error(`${horn}: this profile follows the recording directly; use analyze.mjs to measure it again`);
  const x = load(referencePath(horn));
  if (x.length !== p.samples) throw new Error(`${horn}: reference has ${x.length} samples, profile says ${p.samples}`);
  match(p, x, rounds, (line) => console.log(`${horn} ${line}`));
  saveProfile(p, process.argv.includes('--write') ? undefined : path.join(OUT_DIR, `${horn}.fitted.json`));
}
