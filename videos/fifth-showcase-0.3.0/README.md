# 0.3.0 launch clip

Remotion project, 1920x1080 at 60 fps. The scripts are described in [ROTEIROS.md](ROTEIROS.md) and written in
`src/scripts.ts`, in game ticks from the first note (1 tick = 50 ms = 3 frames).

Until there is a recording, the animatic stands in for it: pictures of a rehearsal of the short scene up to 5.5 s of music,
then a panel of lamps that shows which of the 126 horns sound. It needs two things in `public/animatic/`, which is not in
Git: `movement.mp3`, the sound of the movement captured from the game, and `stage/<number>.jpg`, the pictures of
`runs/rehearsal/1.21.1/rehearsal`.

The compositions `IntroDirect`, `IntroTuning` and `IntroBaton` are prototypes to choose from, and `FullConcert` is the clip.
`python scripts/make-intro-sounds.py` builds the sounds of the intros.

## Put the recording in

1. Record `/showcase play fifth_symphony_movement` at 1920x1080 and 60 fps, with the game sound.
2. Save it as `public/footage/movement.mp4`. The folder is not in Git.
3. In `src/music.ts`, set `RECORDING` to the file and the second where its first note sounds. Every cut and logo follows.

## The version

`public/brand/version.png` is the "0.3.0" under the title, 8 times the size it is drawn at. To make it again, put
[Press Start 2P](https://fonts.google.com/specimen/Press+Start+2P) (SIL Open Font License 1.1) in
`public/fonts/press-start-2p.ttf`, which is not in Git, and run
`npm run still -- Version public/brand/version.png --image-format=png --scale=8`.

## The title intro

`TitleIntro` is silent. Its horns are frame sequences that are not in Git: export them with
`python blockbench/tools/render_anim.py --export` from the root of the repository, and copy `scooter_beep_title/` and
`bulb_horn_title/` from `videos/public/anim/` to `public/anim/`.

## The whole video

`Showcase` is the video of 0.3.0: the concert as the game played it, the title over the walk back to the podium, the cards of
the changelog and the end title. The words and times of the cards are in `src/data/changes.ts`. Picture and sound are
`public/footage/showcase.mp4` and `showcase.wav`, filmed as [Filming](../../docs/showcase-clips.md#filming) says, with the sound
trimmed to start with the picture. `--props='{"take":"other"}'` takes another pair.

It needs three files that are not in Git: `public/fonts/press-start-2p.ttf` (see above), the font of the first showcase as
`public/fonts/minecraft.ttf`, and `public/icons/grass_block.png`, a picture of 640x640 of the block of the game.

`npm run render:4k -- Showcase out/showcase.mp4` renders it in the size of the composition, and with `--scale=2` in 4K.

Reading the recording is what takes the time, and one render reads it with one process. Three at once take a third of it, with
16 GB of memory: `npx remotion bundle src/index.ts --out-dir <folder>`, then `npx remotion render <folder> Showcase` with
`--frames=0-8399 --concurrency=4 --timeout=300000 --muted` and so on for the others, and join them with the `concat` of ffmpeg
and `showcase.wav`. A fourth one left no memory.

## The opening in 4K

`Opening` is the opening of the concert with the title over it, up to 20 s of the music. By default it shows a quick take,
`public/footage/opening-draft.mp4`. With `--props='{"take":"4k"}'` it is 3840x2160 and shows `opening-4k.mp4` as the game drew
it, without scaling. Both use `opening.wav`, and are filmed as [Filming](../../docs/showcase-clips.md#filming) says, with the
sound trimmed to start with the picture. `npm run render:4k -- Opening out/opening-4k.mp4` keeps every
picture lossless until the final file.

## Commands

- `npm run studio` opens the preview.
- `npm run draft -- IntroTuning out/draft.mp4` renders at half size.
- `npm run render -- FullConcert out/full-concert.mp4` renders the final file.
