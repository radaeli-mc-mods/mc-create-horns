// node tools/audio/synth/blind-test.mjs [horn ...] [--press]
// Builds build/audio-synth/blind-test.html: one self-contained page to compare every synth with its recording
// without knowing which is which. Both sounds of a horn are encoded the same way.
// With --press the sounds are presses as heard in the game: a long one, then an octave below and above.
import {execFileSync} from 'node:child_process';
import {createHash} from 'node:crypto';
import fs from 'node:fs';
import path from 'node:path';
import {OUT_DIR, ROOT, SR, fromDb, peak, referencePath, writeWav} from './dsp.mjs';
import {atNote} from './note.mjs';
import {loudness, press, recordedClips, synthClips} from './press.mjs';
import {hornsFromArgs, loadProfile} from './profile.mjs';
import {render} from './synth.mjs';

const ORDER = ['bike_bell', 'bulb_horn', 'scooter_beep', 'klaxon_horn', 'car_dual_horn', 'brass_bugle', 'truck_airhorn',
  'diesel_train_horn', 'steam_chime_whistle', 'ship_foghorn', 'airship_tyfon', 'submarine_klaxon'];
const chosen = hornsFromArgs();
const unordered = chosen.filter((h) => !ORDER.includes(h));
if (unordered.length) throw new Error(`add to ORDER: ${unordered.join(', ')}`);

const names = JSON.parse(fs.readFileSync(path.join(ROOT, 'shared/src/main/resources/assets/create_horns/lang/pt_br.json'), 'utf8'));
const pressTest = process.argv.includes('--press');
const HOLD_SECONDS = 9;
const NOTE_SECONDS = 2;

const mp3 = (file) => execFileSync('ffmpeg', ['-v', 'error', '-i', file, '-map_metadata', '-1', '-ac', '1', '-c:a', 'libmp3lame',
  '-b:a', pressTest ? '128k' : '192k', '-f', 'mp3', '-'], {maxBuffer: 1e8}).toString('base64');

/** Same loudness and same length for both, so that neither gives the answer away. */
function pair(id, current, synth) {
  const files = [current, synth].map((_, i) => path.join(OUT_DIR, `press_${id}_${i ? 'synth' : 'current'}.wav`));
  const sounds = [current, synth].map((x) => x.map((v) => v / 2));
  const difference = loudness(sounds[0], files[0]) - loudness(sounds[1], files[1]);
  if (!Number.isFinite(difference)) throw new Error(`${id}: loudness could not be measured`);
  const gains = [1, fromDb(difference)];
  const top = Math.max(...sounds.map((x, i) => peak(x) * gains[i]));
  const length = Math.max(current.length, synth.length);
  sounds.forEach((x, i) => {
    const out = new Float32Array(length);
    out.set(x.map((v) => v * gains[i] * .8 / top));
    writeWav(files[i], out);
  });
  return {current: mp3(files[0]), synth: mp3(files[1])};
}

const title = (horn) => ({name: names[`block.create_horns.${horn}`] ?? horn, number: ORDER.indexOf(horn) + 1});
const selected = ORDER.filter((h) => chosen.includes(h));
let data;
if (pressTest) {
  const parts = [['hold', 0, HOLD_SECONDS, 'Parte 1: segurando o botão'], ['low', -12, NOTE_SECONDS, 'Parte 2: uma oitava mais grave'],
    ['high', 12, NOTE_SECONDS, 'Parte 3: uma oitava mais aguda']];
  data = parts.flatMap(([part, semitones, seconds, section]) => selected.filter((h) => part !== 'hold' || !loadProfile(h).oneshot).map((horn) => ({
    id: `${horn}_${part}`, section, ...title(horn),
    ...pair(`${horn}_${part}`, press(horn, recordedClips(horn), seconds, 2 ** (semitones / 12)), press(horn, synthClips(atNote(loadProfile(horn), semitones)), seconds)),
  })));
} else {
  data = selected.map((horn) => {
    const wav = path.join(OUT_DIR, `${horn}.wav`);
    writeWav(wav, render(loadProfile(horn)).mix);
    return {id: horn, ...title(horn), current: mp3(referencePath(horn)), synth: mp3(wav)};
  });
}
const template = fs.readFileSync(new URL('./blind-test.template.html', import.meta.url), 'utf8');
const file = path.join(OUT_DIR, pressTest ? 'blind-test-press.html' : 'blind-test.html');
const json = JSON.stringify(data);
const round = createHash('sha256').update(json).digest('hex').slice(0, 12); // new sounds start a new test
fs.writeFileSync(file, template.replace('/*DATA*/[]', () => json).replace('ROUND', round));
console.log(`${path.relative(ROOT, file)}: ${data.length} comparisons, ${(fs.statSync(file).size / 1e6).toFixed(1)} MB`);
