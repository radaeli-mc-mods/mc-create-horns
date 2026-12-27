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

## Commands

- `npm run studio` opens the preview.
- `npm run draft -- IntroTuning out/draft.mp4` renders at half size.
- `npm run render -- FullConcert out/full-concert.mp4` renders the final file.
