# 0.3.0 launch clip

Remotion project, 1920x1080 at 60 fps. The scripts are described in [ROTEIROS.md](ROTEIROS.md) and written in
`src/scripts.ts`, in game ticks from the first note (1 tick = 50 ms = 3 frames).

Until there is a recording, a panel of lamps shows which of the 126 horns sound, with the simulated music. Copy
`musica-video-0.3.0/quinta-sinfonia-movimento-completo.mp3` of the project files to `public/animatic/movement.mp3`.

## Put the recording in

1. Record `/showcase play fifth_symphony_movement` at 1920x1080 and 60 fps, with the game sound.
2. Save it as `public/footage/movement.mp4`. The folder is not in Git.
3. In `src/music.ts`, set `RECORDING` to the file and the second where its first note sounds. Every cut and logo follows.

## Commands

- `npm run studio` opens the preview.
- `npm run draft -- FirstAndLast out/draft.mp4` renders at half size.
- `npm run render -- FirstAndLast out/first-and-last.mp4` renders the final file.
