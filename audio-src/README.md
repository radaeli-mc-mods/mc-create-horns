# Horn audio masters

This folder holds one **master recording** per horn. The mod does not play them: its clips are
synthesized, one set per note (see `tools/audio/synth/README.md`). The recordings are what the
synthesizer measures and takes its loudness from. The build script here turns each master into
`.ogg` clips for the showcase mod, and updates the audio section of `CREDITS.md`.

```
audio-src/
  <horn_id>/
    master.wav   the recording
    meta.json    how to cut it, and who made it
```

`<horn_id>` must match the catalog id in `PRD.md` §3 exactly (`bike_bell`, `klaxon_horn`,
`truck_airhorn`, `ship_foghorn`, ...). Folders without both files are ignored.

## Build

```
python tools/audio/build_sounds.py                    # build every horn in this folder
python tools/audio/build_sounds.py --only klaxon_horn # build one horn
python tools/audio/build_sounds.py --check            # inspect the generated .ogg files
python tools/audio/build_sounds.py --placeholder      # (re)create synthesized pilot masters, then build
```

Needs Python 3.10+ and `ffmpeg`/`ffprobe` (with libvorbis) on PATH. No pip packages.

Output goes to `targets/1.21.1/neoforge/src/showcase/resources/assets/create_horns_showcase/sounds/recorded/<horn_id>/` as
`oneshot.ogg`, or `start.ogg` + `loop.ogg` + `end.ogg` (plus `<part>_muffled.ogg` when asked).
Events are named `create_horns_showcase:recorded.<horn_id>.<part>`.

## Dropping in a real recording

1. Create `audio-src/<horn_id>/` (or open the existing one).
2. Save the recording as `master.wav`. Any sample rate, bit depth or channel count works; the
   script mixes it to mono 44.1 kHz. Use an uncompressed export (16-bit or 24-bit WAV), not a
   converted MP3.
3. Trim it in an editor (Audacity is fine) so it starts right before the sound and ends once
   the tail has died out. Do not normalize or limit it yourself: the script sets the loudness
   (about -14 LUFS, true peak at most -1 dBTP) with a single gain for the whole master.
4. Write `meta.json` (schema below). For a three-part horn, pick the loop points (next section).
5. If the folder held a placeholder, remove `"placeholder": true` from `meta.json`. The
   `--placeholder` mode never overwrites a horn whose meta is not marked as placeholder.
6. Run the build, then `--check`, and make the horn's clips again with `tools/audio/synth`.

### meta.json

```json
{
  "mode": "three_part",
  "loop_start_ms": 450,
  "loop_end_ms": 2900,
  "attack_end_ms": 300,
  "quality": 5,
  "muffled_variant": false,
  "credits": {
    "title": "Truck air horn, close",
    "author": "Jane Doe",
    "source_url": "https://freesound.org/s/12345/",
    "license": "CC0-1.0",
    "modifications": "trimmed, mixed to mono, normalized"
  }
}
```

| Key | Required | Meaning |
| :-- | :-- | :-- |
| `mode` | yes | `oneshot` (short percussive sounds: bells, bulb horn) or `three_part` (sustained horns). |
| `loop_start_ms` | three_part | Where the attack ends and the steady sound begins. `start.ogg` is everything before it. |
| `loop_end_ms` | three_part | End of the steady part. `end.ogg` is everything after it (release and tail). |
| `attack_end_ms` | no | Where the audible attack finishes (at most `loop_start_ms`). Printed by the build to help tune the animation envelope. |
| `start_overlap_ms` | no | How far `start.ogg` runs on into the loop, so that it lasts through the game's crossfade. For a horn with `pulse` in `HornDefinitions`, use a whole number of beats, at least 50 ms. |
| `quality` | no | Vorbis VBR quality, `5` (default) or `4`. Use `4` only for light Tier 1 horns. |
| `muffled_variant` | no | `true` also writes `<part>_muffled.ogg` (lowpass at about 800 Hz, -6 dB). Meant for `submarine_klaxon`. |
| `crossfade_ms` | no | Length of the loop seam crossfade, default `40`. |
| `crossfade_curve` | no | `equal_power` (default) or `equal_gain`. Try `equal_gain` if the seam swells slightly on a very pure tone. |
| `placeholder` | no | `true` marks a synthesized provisional master. |
| `credits` | yes, for real recordings | One object, or a list of objects when the master mixes several sources. |

### Choosing loop points

- Open the master in an editor and look at the waveform. The loop must sit inside the part
  where the horn is **steady**: after the attack has settled, before the release starts.
- Aim for a loop of 1.5 to 3.5 s. Longer loops hide repetition better; shorter ones save size.
- Avoid moments with obvious events inside the loop (a crackle, a breath, a pitch wobble): the
  ear notices them repeating.
- Precise placement is not needed. The script moves both points to the nearest rising zero
  crossing (within 25 ms) and crossfades the last 40 ms of the loop into the audio right before
  `loop_start_ms`, so the loop wraps without a click.
- `start.ogg` should stay short (roughly 0.2 to 0.6 s) and `end.ogg` roughly 0.4 to 1.5 s.
- After the build, `--check` prints a seam line per loop. `PASS` means the jump at the wrap is
  no larger than what the waveform does on its own. The `start->loop` line is informational:
  the engine starts the loop as a separate sound, so that hand-off is never sample-exact.

## Licensing rules

Only use recordings you are allowed to redistribute inside a mod:

- **Accepted:** CC0 (`CC0-1.0`) and CC BY (`CC-BY-4.0`, `CC-BY-3.0`), or recordings you made
  yourself and release as CC0.
- **Rejected:** NC (non-commercial), ND (no derivatives), SA (share-alike), "free for personal
  use", unknown or unstated licenses, and anything ripped from videos, games or films.
  The build stops with an error for any other license value.
- Always record the **author** and the **source URL** of the exact recording page (for example the
  Freesound sound page), plus what you changed. For CC BY this attribution is a legal requirement;
  for CC0 it is good practice. Both are written to `CREDITS.md` automatically.
- Keep a copy of the original download next to the master if you like (for example
  `original.flac`); the script only reads `master.wav` and `meta.json`.

## Placeholders

`--placeholder` synthesizes provisional masters for the four pilot horns (`bike_bell`,
`klaxon_horn`, `truck_airhorn`, `ship_foghorn`) so the mod can be tested end to end before real
audio exists. They are marked `"placeholder": true` and credited as such in `CREDITS.md`.
Replace every placeholder before release.

## Version control

Generated `.ogg` files and `sounds.json` are committed. Masters can be large; if the
repository should not carry them, ignore `audio-src/**/*.wav` and keep the masters elsewhere, but
always commit `meta.json` so loop points and credits stay reproducible.
