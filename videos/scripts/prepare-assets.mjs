import { execFileSync } from 'node:child_process';
import {
  copyFileSync,
  existsSync,
  mkdirSync,
  readdirSync,
  readFileSync,
} from 'node:fs';
import { dirname, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

const __dirname = dirname(fileURLToPath(import.meta.url));
const videosDir = resolve(__dirname, '..');
const repoRoot = resolve(videosDir, '..');

const rawVideoPath = resolve(videosDir, 'raw-footage-complete.mp4');
const timestampsPath = resolve(videosDir, 'timestamps.txt');
// Takes re-recorded on their own (sky bookends): cut from their dedicated raw instead of the full session.
// start/end = scene start (end of the black cut) and the last frame before the closing black cut, at 60 fps.
const RAW_OVERRIDES = {
  t1_bike_bell: { raw: 'bike-with-sky-raw.mp4', startSec: 58 / 60, endSec: 897 / 60 },
  wrench_t4: { raw: 'wrench-t4-with-sky-raw.mp4', startSec: 25 / 60, endSec: 1141 / 60 },
};
// Intro exit whoosh: the title whoosh pitched down (asetrate also slows it, like a tape).
const EXIT_WOOSH_RATE = 0.75;
const clipsOutDir = resolve(videosDir, 'public', 'clips');
const sfxOutDir = resolve(videosDir, 'public', 'sfx');
const iconsOutDir = resolve(videosDir, 'public', 'icons');
const titleOutDir = resolve(videosDir, 'public', 'title');
const outroOutDir = resolve(videosDir, 'public', 'outro');
const availableNowPath = resolve(videosDir, 'available_now_on_curseforge.png');
const skyRawPath = resolve(videosDir, 'sky-background-raw.mp4');
const bgOutDir = resolve(videosDir, 'public', 'bg');
// Generated SFX (ElevenLabs): every take is versioned in sfx-src/elevenlabs; sources.json names the picks.
const elevenSfxDir = resolve(videosDir, 'sfx-src', 'elevenlabs');
const animDir = resolve(videosDir, 'public', 'anim');
// Intro sprites: transparent frame sequences rendered by the Blockbench tooling.
const INTRO_SHOTS = ['scooter_beep_title', 'bulb_horn_title', 'ship_foghorn_side'];
const rendersSrcDir = resolve(
  repoRoot,
  'tools',
  'media-kit',
  'assets',
  'renders',
);

const DEFAULT_CLIP_IDS = [
  't1_bike_bell',
  't1_bulb_horn',
  't1_scooter_beep',
  't2_klaxon_horn',
  't2_car_dual_horn',
  't2_brass_bugle',
  't3_truck_airhorn',
  't3_diesel_train_horn',
  't3_steam_chime_whistle',
  't4_ship_foghorn',
  't4_airship_tyfon',
  't4_submarine_klaxon',
  'wrench_t1',
  'wrench_t2',
  'wrench_t3',
  'wrench_t4',
];

function parseTimestampToSeconds(ts) {
  const [minutes, seconds] = ts.split(':').map(Number);
  return minutes * 60 + seconds;
}

function loadClipsFromTimestamps() {
  const content = readFileSync(timestampsPath, 'utf8');
  const clips = [];
  const lineRegex =
    /^\d+\.\s+\[(\d{2}:\d{2}\.\d{3})\s+->\s+(\d{2}:\d{2}\.\d{3})\]\s+\([^)]+\)\s+(\S+)\s+(.+)$/;

  for (const rawLine of content.split(/\r?\n/)) {
    const match = rawLine.trim().match(lineRegex);
    if (!match) continue;
    clips.push({
      startSec: parseTimestampToSeconds(match[1]),
      endSec: parseTimestampToSeconds(match[2]),
      id: match[3],
      title: match[4].trim(),
    });
  }
  return clips;
}

function getSelectedIds() {
  const args = process.argv.slice(2);
  if (args.includes('--all')) {
    return null;
  }
  const onlyArg = args.find((arg) => arg.startsWith('--only='));
  if (onlyArg) {
    return onlyArg
      .slice('--only='.length)
      .split(',')
      .map((s) => s.trim())
      .filter(Boolean);
  }
  return DEFAULT_CLIP_IDS;
}

function runFfmpeg(args, label) {
  console.log(`[prepare-assets] ${label}...`);
  execFileSync('ffmpeg', args, { stdio: 'inherit' });
}

function prepareIntroAssets() {
  const missing = INTRO_SHOTS.filter(
    (id) => !existsSync(resolve(animDir, `${id}.json`)),
  );
  if (missing.length > 0) {
    throw new Error(
      `Missing intro frame sequences (${missing.join(', ')}). Run from the repo root:\n` +
        '  python blockbench/tools/render_anim.py --export',
    );
  }

  if (!existsSync(skyRawPath)) {
    throw new Error(`Sky background footage not found: ${skyRawPath}`);
  }
  mkdirSync(bgOutDir, { recursive: true });
  // Landscape sky -> centre crop to the 9:16 frame, silent H.264 (the raw file is HEVC with audio).
  runFfmpeg(
    [
      '-y',
      '-v',
      'error',
      '-i',
      skyRawPath,
      '-vf',
      'crop=ih*9/16:ih,scale=1080:1920:flags=lanczos',
      '-an',
      '-c:v',
      'libx264',
      '-preset',
      'slow',
      '-crf',
      '16',
      '-pix_fmt',
      'yuv420p',
      '-r',
      '60',
      '-g',
      '30',
      '-movflags',
      '+faststart',
      resolve(bgOutDir, 'sky.mp4'),
    ],
    'Building bg/sky.mp4',
  );

  const { picked, trims = {} } = JSON.parse(
    readFileSync(resolve(elevenSfxDir, 'sources.json'), 'utf8'),
  );
  for (const [out, take] of Object.entries(picked)) {
    const trim = trims[out];
    if (!trim) {
      copyFileSync(resolve(elevenSfxDir, take), resolve(sfxOutDir, out));
      continue;
    }
    // Trimmed picks: cut to [start, end] (seconds) with a fade-out over the last `fadeOut` seconds.
    const length = trim.end - trim.start;
    runFfmpeg(
      [
        '-y',
        '-v',
        'error',
        '-i',
        resolve(elevenSfxDir, take),
        '-af',
        `atrim=${trim.start}:${trim.end},asetpts=PTS-STARTPTS,afade=t=out:st=${(length - trim.fadeOut).toFixed(3)}:d=${trim.fadeOut}`,
        resolve(sfxOutDir, out),
      ],
      `Trimming sfx/${out}`,
    );
  }
  console.log(`[prepare-assets] Copied ${Object.keys(picked).length} ElevenLabs SFX to public/sfx/.`);
  runFfmpeg(
    [
      '-y',
      '-v',
      'error',
      '-i',
      resolve(sfxOutDir, 'title_woosh.mp3'),
      '-af',
      `asetrate=44100*${EXIT_WOOSH_RATE},aresample=44100`,
      resolve(sfxOutDir, 'title_woosh_exit.mp3'),
    ],
    'Building sfx/title_woosh_exit.mp3',
  );

  mkdirSync(titleOutDir, { recursive: true });
  runFfmpeg(
    [
      '-y',
      '-v',
      'error',
      '-i',
      resolve(repoRoot, 'docs', 'gallery', 'horns_&_whistles.png'),
      '-vf',
      'scale=2048:-1:flags=lanczos',
      resolve(titleOutDir, 'horns_and_whistles.png'),
    ],
    'Building title/horns_and_whistles.png',
  );

}

/** Outro artwork: the "Available now" badge, scaled down for the 1080-wide frame. */
function prepareOutroAssets() {
  mkdirSync(outroOutDir, { recursive: true });

  if (!existsSync(availableNowPath)) {
    throw new Error(`"Available now" artwork not found: ${availableNowPath}`);
  }
  runFfmpeg(
    [
      '-y',
      '-v',
      'error',
      '-i',
      availableNowPath,
      '-vf',
      'scale=2048:-1:flags=lanczos',
      resolve(outroOutDir, 'available_now.png'),
    ],
    'Building outro/available_now.png',
  );
}

function main() {
  if (!existsSync(rawVideoPath)) {
    throw new Error(`Raw footage not found: ${rawVideoPath}`);
  }

  mkdirSync(clipsOutDir, { recursive: true });
  mkdirSync(sfxOutDir, { recursive: true });
  mkdirSync(iconsOutDir, { recursive: true });

  if (!existsSync(rendersSrcDir)) {
    throw new Error(`Media Kit renders not found: ${rendersSrcDir}`);
  }
  const pngFiles = readdirSync(rendersSrcDir).filter((file) =>
    file.endsWith('.png'),
  );
  for (const file of pngFiles) {
    copyFileSync(resolve(rendersSrcDir, file), resolve(iconsOutDir, file));
  }
  console.log(`[prepare-assets] Copied ${pngFiles.length} icons to public/icons/.`);

  prepareIntroAssets();
  prepareOutroAssets();

  const allClips = loadClipsFromTimestamps();
  const selectedIds = getSelectedIds();
  const clipsToProcess = selectedIds
    ? allClips.filter((clip) => selectedIds.includes(clip.id))
    : allClips;

  if (clipsToProcess.length === 0) {
    throw new Error('No matching clips found to process.');
  }

  const force = process.argv.includes('--force');

  for (const timed of clipsToProcess) {
    const override = RAW_OVERRIDES[timed.id];
    const clip = override ? { ...timed, ...override } : timed;
    const outFile = resolve(clipsOutDir, `${clip.id}.mp4`);
    if (!force && existsSync(outFile)) {
      console.log(`[prepare-assets] Skipping existing ${clip.id}.mp4`);
      continue;
    }
    runFfmpeg(
      [
        '-y',
        '-v',
        'error',
        '-ss',
        clip.startSec.toFixed(3),
        '-to',
        clip.endSec.toFixed(3),
        '-i',
        clip.raw ? resolve(videosDir, clip.raw) : rawVideoPath,
        '-c:v',
        'libx264',
        '-preset',
        'fast',
        '-crf',
        '18',
        '-pix_fmt',
        'yuv420p',
        '-r',
        '60',
        '-g',
        '30',
        '-c:a',
        'aac',
        '-b:a',
        '192k',
        '-ar',
        '48000',
        '-movflags',
        '+faststart',
        outFile,
      ],
      `Transcoding ${clip.id}.mp4 (${clip.startSec.toFixed(3)}s -> ${clip.endSec.toFixed(3)}s)`,
    );
  }

  const shipSfxDir = resolve(
    repoRoot,
    'src',
    'main',
    'resources',
    'assets',
    'create_horns',
    'sounds',
    'horns',
    'ship_foghorn',
  );
  const startOgg = resolve(shipSfxDir, 'start.ogg');
  const loopOgg = resolve(shipSfxDir, 'loop.ogg');
  const blastWav = resolve(sfxOutDir, 'ship_foghorn_blast.wav');

  if (!existsSync(startOgg) || !existsSync(loopOgg)) {
    throw new Error(`Missing ship_foghorn SFX files in ${shipSfxDir}`);
  }

  runFfmpeg(
    [
      '-y',
      '-v',
      'error',
      '-i',
      startOgg,
      '-i',
      loopOgg,
      '-filter_complex',
      '[0:a][1:a]acrossfade=d=0.04:c1=tri:c2=tri[out]',
      '-map',
      '[out]',
      '-ar',
      '48000',
      '-ac',
      '2',
      blastWav,
    ],
    'Building ship_foghorn_blast.wav',
  );

  console.log('[prepare-assets] Done.');
}

main();
