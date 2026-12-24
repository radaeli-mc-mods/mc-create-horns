# Horn synthesizer

Generates horn recordings from numbers instead of samples. Each horn has a profile in `profiles/`; the same
profile always renders the same file, byte for byte. Needs Node 22+ and `ffmpeg` on PATH. No npm packages.

```
node tools/audio/synth/render.mjs brass_bugle    # profile -> build/audio-synth/brass_bugle.wav
node tools/audio/synth/compare.mjs brass_bugle   # render, measure against the recording, write listening files
node tools/audio/synth/fit.mjs brass_bugle       # re-measure the recording -> build/audio-synth/brass_bugle.fitted.json
node tools/audio/synth/analyze.mjs klaxon_horn   # start over: recipe + recording -> a new profile
node tools/audio/synth/blind-test.mjs            # all horns -> build/audio-synth/blind-test.html
node tools/audio/synth/blind-test.mjs --press    # long presses and octaves -> build/audio-synth/blind-test-press.html
```

`render` and `compare` without a horn name process every profile. `compare` exits with an error when a value
passes the `limits` in the profile. Nothing here touches `audio-src/` or the mod's sounds.

`recipes.mjs` says what each horn is made of (notes, extra tones, hits). `analyze` overwrites the profile, so use it
only for a new horn or to discard the current one.

There are two kinds of profile:

- **Statistical** (`truck_airhorn`, `steam_chime_whistle`, `ship_foghorn`, `submarine_klaxon`): every harmonic has a
  level and shakes at random by the measured amount. Fully described by the JSON file, easy to change by ear.
- **`"mode": "tracks"`** (the other eight): every harmonic follows the movement measured in the recording, stored in
  `<horn>.tracks.bin`; only the air noise is random. In a blind listening test the random shake made these horns
  sound dirty or distant, because in the recording the harmonics move together. The result depends on the recording
  much more than a statistical profile does.

`blind-test.html` is one self-contained page (in Portuguese) that plays recording and synth of all 12 horns (or
only the ones named) as A and B in random order, with a button to reveal which is which.

`blind-test-press.html` compares presses as the game plays them (`press.mjs` repeats what `HornVoice` does): held for
9 seconds, one octave down and one octave up. The current sound changes note by playback speed, so its length and
tone change too. The synth is rendered at the new note (`note.mjs`): attack, loop and release keep their length, and
the loudness of the harmonics follows the horn's own body.

## Horns without a clean recording

`jericho_siren`, `ocean_liner_whistle` and `british_whistle` were measured from real scenes with crowd, engines and echo,
which `analyze` would copy into the horn. `drafts.mjs` holds their variants as numbers instead (measurements:
`docs/sintese-novas-horns.md`). They are statistical profiles, kept out of `profiles/`, which is only for horns that have a recording to compare with.

```
node tools/audio/synth/drafts.mjs                # variants -> build/audio-synth/drafts/*.json and *.wav
node tools/audio/synth/audition.mjs <recordings> [horn ...] # -> build/audio-synth/drafts/audition.html, a page to compare and choose (audition-<horn>.html when horns are named)
```

The page contains the recordings, so keep it local.

All three are settled. Their `audio-src/<horn>/master.wav` is the `.wav` of the variant left in `drafts.mjs`: after a change, render it, copy it over and run `tools/audio/build_sounds.py`. `HornDefinitions.pulse`
must match how often the whole sound repeats per second, and `JerichoSirenAnimator` repeats the siren's two glides, since its propeller
turns as fast as it sounds. `horn-clips.mjs` makes the notes of `new_jericho_siren` from the draft.

## Hearing it in the game

Every horn but the two upright whistles has a synthesized copy, `create_horns:new_<horn>`, that only `/give` hands out. It has one set of clips for
each note of two octaves, tuned to the scale. The clips (about 20 MB) are generated, not committed:

```
node tools/audio/synth/horn-clips.mjs            # or name horns; up to a few minutes each, so run several at once
python tools/audio/synth/horn_clips.py           # -> generated/synth-horns, a resource folder of the mod
.\gradlew runShowcase
```

Without that folder the `new_` horns are silent; with it, `gradlew build` puts the clips in the JAR. In the game,
`/showcase new` places every current horn on wood with its copy next to it on iron. Hold right-click with a Wrench on a
copy to tune it.

### Loudness

Clips are as loud as the shipped ones, which are all about equally loud. Two things make the colossal copies stand out:

- **In the game**, copies of tiers 1 to 3 play 6, 4.5 and 3 dB lower (`HornDefinition.synthesized`). Colossal copies keep
  full volume for 8 blocks and may use all of the gain that `gainHardCap` normally holds back (`HornVoice`).
- **In the clips**, a horn with `mids` in `recipes.mjs` gets a louder middle range made from its own low tones
  (`mids.mjs`). `ship_foghorn` needs it: nearly all of its sound is below 300 Hz, where ears and small speakers are weak.

| `mids` | Meaning |
| :-- | :-- |
| `mix` | Strength of the new range. Up for more presence. |
| `drive` | How hard the low tones are clipped. Up for a rougher tone. |
| `top` | Where the new range fades out, in Hz. Down if it sounds shrill. |
| `level` | Loudness of the loop in dBFS RMS. Above about -7, the peaks that have to be turned down become audible. |

Do not raise the upper harmonics in the profile for this: it was tried, and sounded shrill and robotic.

The recording used as reference is `audio-src/<horn>/reference.wav` when it exists, otherwise `master.wav`.

## Using a render in the mod

1. Listen to `<horn>_AB.wav` (recording, pause, synth) and `<horn>_loop_x4.wav`.
2. Keep the old recording as `audio-src/<horn>/reference.wav` and copy the render to `master.wav`.
3. In `meta.json` set `"crossfade_curve": "equal_gain"`. The rendered loop repeats exactly, so both sides of the
   seam are identical; the default `equal_power` would make the last 40 ms about 2 dB louder on every pass.
4. Set `loop_start_ms` and `loop_end_ms` to the profile's values. They differ from the current `meta.json`
   for `car_dual_horn`, `diesel_train_horn`, `ship_foghorn` and `steam_chime_whistle`. For the last two, also remove
   `start_end_ms`, `end_start_ms` and `start_overlap_ms`.
5. Run `tools/audio/build_sounds.py` as usual (see `audio-src/README.md`).

## Profile fields

| Field | Meaning |
| :-- | :-- |
| `samples`, `loopStartMs`, `loopEndMs` | File length at 44.1 kHz and loop points. A profile without loop points is a one-shot. |
| `outputGainDb` | Final gain. `fit` sets it so the steady part is as loud as the recording. |
| `flutterHz`, `slowHz` | Speed of the per-harmonic shake and of the slow breathing. |
| `analysis` | Measuring windows (seconds) and the width skipped around each harmonic (Hz) when measuring noise. |
| `limits` | Largest differences `compare` accepts. `loopEndDropDb` is a sudden drop where the loop meets the release, heard as a glitch. |
| `voices[].cyclesPerLoop` | Pitch, as whole vibrations per loop: `Hz = cyclesPerLoop / loop seconds`. Whole numbers keep the loop seamless. |
| `voices[].glide` | Pitch bend at the start: `[seconds, cents]`. Must end at 0 before the loop. |
| `voices[].releaseGlide` | Optional. Pitch bend after the loop: `[seconds from loop end, cents]`, starting at `[0, 0]`. For horns that wind down. |
| `voices[].jitterCents`, `jitterHz` | Size and speed of the small pitch drift. |
| `voices[].amp`, `flutter` | Per harmonic: level in dBFS, and how much it shakes (0 = perfectly steady). |
| `voices[].bands` | Harmonics `k` that share an envelope. `attack` is `[seconds from file start, dB]`, `release` is `[seconds from loop end, dB]`, `slowDb` is the breathing depth. |
| `voices[].cycles` | Optional. Exact pitch of every partial, for tones that are off the harmonic series. |
| `voices[].phase` | Optional. Starting phase of every partial, kept when the recording has a stable one. |
| `noise.bands` | Air noise: `[Hz, dBFS per band]`, with `bandsPerOctave` bands per octave (3 when absent). |
| `trackHop` | Tracks only: samples between two track points. Must divide the loop exactly. |
| `voices[].hz` | One-shots only: pitch; `cycles` are multiples of it. |
| `noise.parts` | Tracks only: the noise split into ranges, each with its own attack and release. |
| `noise.grid` | One-shots only: noise level per band and moment. |
| `modes` | One-shots only: clicks and hits as `hz`, level `db`, `start` seconds, fading speed `decay` and `phase`. |
| `seed` | Changes the random detail without changing the character. |

## Adjusting by ear

For statistical profiles. In a tracks profile only the noise levels and `outputGainDb` can be edited by hand.

Change one thing at a time and listen again. Do not run `fit --write` afterwards: it replaces these edits.

| It sounds... | Change |
| :-- | :-- |
| like an organ | `flutter` of harmonics 1-4 up 20-30%, `jitterCents` up to 5 |
| wobbly | `flutter` down 20%, `flutterHz` down to 6 |
| too rough / too clean | noise bands from 1.6 to 6.4 kHz down / up 2 dB |
| dull / shrill | `amp` from harmonic 6 up / down 1.5 dB |
| soft at the start | attack points of harmonics 4 and above 10-15 ms earlier |
| meowing at the start | halve `glide` |
| cut off at the end | release points after 250 ms up 3 dB |
| obviously looped | another `seed`, then a lower `slowDb` |
