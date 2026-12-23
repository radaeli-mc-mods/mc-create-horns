// node tools/audio/synth/render.mjs [horn ...]
// Renders profiles to build/audio-synth/<horn>.wav, plus one file per voice when the horn has several.
import path from 'node:path';
import {OUT_DIR, writeWav, peak, toDb} from './dsp.mjs';
import {hornsFromArgs, loadProfile} from './profile.mjs';
import {render} from './synth.mjs';

for (const horn of hornsFromArgs()) {
  const {mix, voices} = render(loadProfile(horn));
  writeWav(path.join(OUT_DIR, `${horn}.wav`), mix);
  if (voices.length > 1) voices.forEach((v, i) => writeWav(path.join(OUT_DIR, `${horn}_voice${i + 1}.wav`), v));
  console.log(`${horn}: ${voices.length} voice(s), peak ${toDb(peak(mix)).toFixed(1)} dBFS -> build/audio-synth/${horn}.wav`);
}
