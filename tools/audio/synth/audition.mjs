// node tools/audio/synth/audition.mjs <folder with the reference recordings> [horn ...]
// Builds build/audio-synth/drafts/audition.html (audition-<horn>.html when horns are named): one self-contained page to choose between the variants of drafts.mjs,
// next to the recordings they were measured from. The page holds the recordings, so do not publish it.
import {execFile, execFileSync} from 'node:child_process';
import {createHash} from 'node:crypto';
import fs from 'node:fs';
import path from 'node:path';
import {fileURLToPath} from 'node:url';
import {promisify} from 'node:util';
import {ROOT, SR, fromDb, load, peak, slice, writeWav} from './dsp.mjs';
import {DRAFTS, DRAFT_DIR, draftPath} from './drafts.mjs';
import {loudness} from './press.mjs';
import {loadProfile} from './profile.mjs';

const CROSSFADE_SECONDS = .15; // HornVoice: 3 ticks
const TARGET_LUFS = -18;
const TOP = .89;

// All three horns are settled. Add variants to drafts.mjs, with their notes here, to compare again.
const HORNS = {
  jericho_siren: {
    title: 'Sirene de Jericó', tapSeconds: .63,
    question: 'Som já escolhido. Agora a passagem para a queda é montada como no jogo.',
    references: [['Gravação 2, uivo', 'p2-jerico-9m30-9m48.mp3', 2.3, 17.9]],
    notes: {e_aberto: 'Tom de 410 Hz, timbre aberto. Ronco bem presente.'},
  },
  ocean_liner_whistle: {
    title: 'Apito Transatlântico', tapSeconds: 1,
    question: 'Agora o vapor sai primeiro, depois entra o sino grave e por último o agudo. O tom sobe até firmar.',
    references: [['Gravação', 'naval-titanic-0m00-0m08.mp3', 2.3, 7.95]],
    notes: {dois: 'A do início abrupto. Só para comparar.', dois_medio: 'Chega ao volume cheio em cerca de 0,8 s.', dois_longo: 'Chega ao volume cheio em cerca de 1,4 s.',
      tres_medio: 'Início médio, com o terceiro sino.', tres_longo: 'Início longo, com o terceiro sino.'},
  },
};

const [folder, ...only] = process.argv.slice(2);
if (!folder || only.some((horn) => !HORNS[horn])) throw new Error(`usage: audition.mjs <folder with the reference recordings> [${Object.keys(HORNS).join('|')} ...]`);
const horns = only.length ? only : Object.keys(HORNS);
const temp = path.join(DRAFT_DIR, `audition-${process.pid}.tmp.wav`);

function mp3(x) {
  const half = x.map((v) => v / 2); // measured at half level, so that nothing clips
  const gain = Math.min(fromDb(TARGET_LUFS - loudness(half, temp)), TOP / peak(half));
  writeWav(temp, half.map((v) => v * gain));
  return execFileSync('ffmpeg', ['-v', 'error', '-i', temp, '-map_metadata', '-1', '-c:a', 'libmp3lame', '-b:a', '160k', '-f', 'mp3', '-'],
    {maxBuffer: 1e8}).toString('base64');
}

function excerpt(file, from, to) {
  const x = slice(load(path.join(folder, file)), from, to).slice();
  const fade = Math.round(.03 * SR);
  for (let i = 0; i < fade; i++) {
    x[i] *= i / fade;
    x[x.length - 1 - i] *= i / fade;
  }
  return x;
}

/**
 * The button held for `seconds` after the start clip, with the game's crossfade into the end clip. A horn with one voice
 * has a pulse: PulseLock starts its end clip at the same point of the pulse, and the fade is linear.
 */
function press(p, mix, seconds) {
  const loopEnd = p.loopStartSample + p.loopSamples;
  const release = p.loopStartSample + Math.round(seconds * SR);
  const fade = Math.round(CROSSFADE_SECONDS * SR);
  const pulse = p.voices.length === 1 ? SR / p.voices[0].f0 : 0;
  const end = mix.subarray(loopEnd + (pulse && Math.round((release - p.loopStartSample) % pulse)));
  const at = (i) => mix[i < loopEnd ? i : p.loopStartSample + (i - p.loopStartSample) % p.loopSamples];
  return Float32Array.from({length: release + end.length}, (_, i) => {
    if (i < release) return at(i);
    const u = (i - release) / fade;
    const [out, into] = pulse ? [1 - u, u] : [Math.cos(u * Math.PI / 2), Math.sin(u * Math.PI / 2)];
    return u >= 1 ? end[i - release] : at(i) * out + end[i - release] * into;
  });
}

// one process per variant
const script = fileURLToPath(new URL('./drafts.mjs', import.meta.url));
await Promise.all(horns.flatMap((horn) => Object.keys(DRAFTS[horn]).map((variant) => promisify(execFile)(process.execPath, [script, `${horn}/${variant}`]))));

const data = horns.map((horn) => [horn, HORNS[horn]]).map(([horn, info]) => ({
  id: horn, title: info.title, question: info.question,
  references: info.references.map(([name, file, from, to]) => ({name, sound: mp3(excerpt(file, from, to))})),
  variants: Object.entries(DRAFTS[horn]).map(([variant, {name}]) => {
    const saved = draftPath(horn, variant);
    const p = loadProfile(horn, saved);
    const mix = load(saved.replace(/json$/, 'wav'));
    return {id: variant, name, note: info.notes[variant], hold: mp3(press(p, mix, 2 * p.period)), tap: mp3(press(p, mix, info.tapSeconds))};
  }),
}));
fs.rmSync(temp, {force: true});

const template = fs.readFileSync(new URL('./audition.template.html', import.meta.url), 'utf8');
const file = path.join(DRAFT_DIR, `${['audition', ...only].join('-')}.html`);
const json = JSON.stringify(data);
const round = createHash('sha256').update(json).digest('hex').slice(0, 12); // new sounds start with no choice made
fs.writeFileSync(file, template.replace('/*DATA*/[]', () => json).replace('ROUND', round));
console.log(`${path.relative(ROOT, file)}: ${(fs.statSync(file).size / 1e6).toFixed(1)} MB`);
