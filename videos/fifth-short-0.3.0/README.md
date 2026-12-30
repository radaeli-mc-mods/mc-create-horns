# Fifth Short - 0.3.0

The short of 0.3.0, in Remotion, with one composition: `Short`. The long video is `../fifth-showcase-0.3.0`. This project has its
own copy of the cards and of everything else, so that a change in one does not reach the other.

```powershell
npm ci
npm run studio
```

## The cut

`src/data/cut.json` has the parts of the recording of `/showcase play fifth_symphony_movement` that stay, in ticks of the clip:

| Part | Music | Why it joins |
|---|---|---|
| False start | The first notes, spoiled by a horn | |
| Tuning | None | The cut of the camera to the horn, in silence |
| Theme | Bars 1 to 5 | Silence, without the walk back to the podium |
| Rise | Bars 25 to 47 | The pause after the long note, as long as in the score, and then three horns that grow to all of them |
| Orchestra | Bars 52 to 83 | Four loud bars less. No note sounds over the join, and both sides have a low C |
| Last chords | Bar 615 to the end, and the quiet hall for the title | F minor to G, and then home to C minor |

Bars count from the start of the recording, with the repeat. The picture always changes to another shot, and the sound changes just
before a beat.

`python scripts/make-cut.py <film.mp4> <sound.wav>` makes `public/footage/cut.mp4` and `cut.wav` out of the 4K film and its sound.
With `sound` at the end it makes only the sound. Run it again after a change in `cut.json`. `src/cut.ts` finds the frame of a tick of
the music or of the clip, so the cards stay on their notes. Their places are in `src/data/changes.ts`.

## The vertical picture

The film keeps its whole width, 3414 x 1920, and the short is a window of 1080 over it. `src/data/framing.ts` says what is in the
middle of the window at the start and at the end of each shot. The cards start 170 px from the top, and nothing to read is in the
lowest 300 px, where YouTube puts the name of the video.

The tuning screen is near the first note that changes, and then goes back to show all of itself. Its pictures are the ones of
the long video, 8 times as large with sharp pixels, so that they stay clean at any size. The glow up is the same drawing as there.

A render reads the large film for every picture, so keep `--concurrency=2`: more at once failed here.

## Thumbnail

`npx remotion still src/index.ts Thumbnail out/horns-0.3.0-thumbnail.png`. The hall behind the title is a picture of the game,
`public/thumbnail/hall.png`: a rehearsal of `fifth_symphony_movement` with `-Pempty -Pfrom=100 -Puntil=268 -Psize=1620x2880`, 10 s after
its start (see [showcase-clips.md](../../docs/showcase-clips.md#filming)). The text for the page of the video is in `description.txt`.

## Files that are not in Git

Copy `public/fonts`, `public/anim`, `public/turns`, `public/glow-up` and `public/icons/grass_block.png` from
`../fifth-showcase-0.3.0/public`. Its README tells how to make them.
