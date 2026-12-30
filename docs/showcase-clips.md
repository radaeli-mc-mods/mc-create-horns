# Showcase clips

The shots of the 0.3.0 video that need no vehicle play by themselves with one command. They live in
`shared/src/showcase`, run on the three targets and never go in the JARs.

## Playing them

Open the client with `Create Horns: Run Showcase Client`, `Run Forge 1.20.1 Showcase` or `Run Fabric 1.20.1 Showcase`
(VS Code tasks), or with Gradle: `:neoforge:runShowcase`, `:forge:runShowcase`, `:fabric:runShowcase`. Then, in any
singleplayer world with cheats:

| Script scene | Version | Command | Shot |
|---|---|---|---|
| 4 | 1.21.1 | `/showcase play tuning_screen` | Six notes and the Train chord on the tuning screen |
| 4 | 1.21.1 | `/showcase play tuning_clipboard` | Tuning copied to another horn with the Clipboard |
| 5 | 1.21.1 | `/showcase play blast_short` | Steam whistle, short blast |
| 5 | 1.21.1 | `/showcase play blast_normal` | Steam whistle, normal blast |
| 5 | 1.21.1 | `/showcase play blast_expressive` | Steam whistle that follows the lever |
| 6 | 1.21.1 | `/showcase play t2_klaxon_horn`, `t3_diesel_train_horn`, `t4_ship_foghorn` | Same shots as the first video |
| 7 | 1.20.1 | `/showcase play port_forge`, `port_fabric` | One horn for each loader |
| 9 | 1.21.1 | `/showcase play bike_bell_outro` | Bike Bell rung in hand |
| 10 | 1.21.1 | `/showcase play fifth_symphony` | The opening of Beethoven's Fifth on 14 horns in a concert hall, conducted by the player |
| 11 | 1.21.1 | `/showcase play fifth_symphony_movement` | The whole first movement on 126 horns of 13 kinds, from a false start to a bow: 6 min 59 s |
| 11 | 1.21.1 | `/showcase play fifth_symphony_tuning` | The tuning screen of that false start, on the same ticks, to lay over it |

`/showcase release <scene>` plays every shot of a scene in a row. `/showcase stop` ends the current one, and
`/showcase list` shows them all.

The picture is black while the stage is built; the clip starts when it opens and ends when it goes black again. Do not
move the mouse in the middle: the clips of the tuning screen use it. The position, inventory and options of the player come back
at the end.

`fifth_symphony_movement` opens with a false start: a Scooter Beep two steps too low spoils the first notes, the conductor
walks to it, tunes it with the Wrench and goes back to the podium. The first note of the movement sounds at 17.85 s. From
the tuning until all the horns are on the screen, 16 s into the music, it is one shot. After the last chord the camera comes
down from the wall of horns to the eyes of the conductor, who turns, puts the sticks away and bows. Then nothing moves for
5 s, for the title of the video.

`fifth_symphony_tuning` shows only the tuning screen of that horn, with every choice on the tick it has in the movement. At
2560 x 1440 the panel is three quarters of the picture wide. For the musical names, set `advancedTuningPanel = true` in
`create_horns-client.toml` before.

On 1.21.1 the player is called `Radaeli` and wears the skin in `textures/entity/player/radaeli.png` of the showcase, which
needs no account (`ShowcaseSkin`). The conductor wears it too.

The two of the symphony are not in the script of the first cut, so they have the next numbers.

Each clip builds a stage of its own at y 150, z -400 (the concert halls at z -600 and -792), and stops the daylight, weather and mob spawning of the world.

At 1920 x 1080 every clip fits the 9:16 crop in the middle, except `tuning_screen`: its screen is 1140 pixels wide there.

## Differences from playing by hand

- The Analog Lever passes its strength on at once. By hand, Create waits 15 ticks after it stops moving.
- `port_forge` and `port_fabric` play the horn without a player or redstone.
- `fifth_symphony` moves the levers behind the horns itself, and the horns sound by redstone and by their own tuning.
  `fifth_symphony_movement` starts and stops them through `HornsApi`: many of its notes last 1 tick, and redstone turns a
  signal of less than 5 ticks into a longer blast.
- In both, candles make no sound, and the horns are the same from any camera: no side, no distance and no Doppler effect, so a cut does not change
  the mix. Each kind of horn has a fixed volume. All of it, and the render distance, comes back when the clip ends or is
  stopped. Other clips and the game keep the sound of the mod.
- In the prelude of the movement the conductor points the Wrench at the horn while the notes change, without the tuning
  screen on the picture.
- The conductor is a double of the player, with their skin and a stick in each hand, that only this client sees. The
  player is the camera, in spectator mode: a body that gets into a block is sent back, and the picture would flicker.
- The world does not save itself while a clip plays, because that stops the game for a moment.

## Rehearsal

`-Prehearse="release 4;release 5"` plays the commands by itself, saves a picture of every fifth tick in
`rehearsal/` and logs the tick of each horn sound, then closes the game. It runs in `runs/rehearsal/1.21.1` or
`runs/rehearsal/1.20.1/<loader>`, which need a world called `clips` in `saves`. Set `ALSOFT_DRIVERS=null` for silence.
`-Ppictures=1` takes a smaller picture of every tick, for a video, and `-Ppictures=0` none.
`-Puntil=700` stops each command after 700 ticks, to look at the start of a long clip (1.21.1). The task fails if something
took the camera away from the script. Do not minimize the window: shaders fail without a size.

## Filming

On 1.21.1, `-Pfilm=runs/film/clip.mp4` films the first clip of a rehearsal picture by picture at 60 fps, without sound:
the game draws each one however long it takes, so none is lost and the shaders can be the heaviest ones. `-Psize=3840x2160`
sets how much it draws, whatever the window and the screen are. Needs `ffmpeg` on the path. The opening of
`fifth_symphony_movement` takes about 8 minutes for each minute of film on a Radeon RX 5700 XT, and 4 GB.

`-Pencoder=nvenc` packs the film with an NVIDIA card instead of the processor: much faster in 4K, in HEVC, and as good to the
eye. [gravar-em-outra-maquina.md](gravar-em-outra-maquina.md) takes a film on another computer step by step, and
[medicoes-filmagem.md](medicoes-filmagem.md) has how long each one took (both in Portuguese).

`-Plive` films at the real speed instead, and repeats a picture when the game is late for the next one. The log counts them.
The heavy shaders cost much the same at any size here, so the concert only gets some 26 different pictures a second.

`-Pfrom=8054` leaves out what comes before a tick, to rehearse one shot: use the first tick of it.

`-Pempty` leaves the conductor out of `fifth_symphony_movement`, for a picture of the hall with the same camera, such as a thumbnail.

The sound comes from another rehearsal, at normal speed. Turn the shaders off in `config/iris.properties` for it and keep the
picture small, because a horn waits for the next picture to start: a slow game plays out of time. Set `ALSOFT_CONF` to the
full path of `videos/fifth-showcase-0.3.0/scripts/alsoft-wave.ini`: OpenAL writes it to `runs/film/sound.wav`, from the start of
the game. The log has the time of each horn after the picture opened, and the film starts 50 ms after that.

## Writing one

Add a `Clip` to `Clips`: what is on the stage, and a `Take` with what happens on each tick. `ReleaseClipsTest` covers
ids, length and reach. A clip with scenery of its own has a `Place`, and `cut()` in the `Take` starts another shot.

The two concert clips are in `showcase/symphony` of the 1.21.1 target; 1 tick is 50 ms in both.

- `SymphonyScore` has the notes of the short one. Those of the movement are in `score/fifth_symphony.json`, with each horn
  as `[id, note, key]` and each note as `[tick, horn, ticks]`.
- The `*_conducting.json` files are the beats, holds, cuts and entries of each score. `Baton` turns them into the arms and
  the head of the conductor, and `MovementCamera` into the cuts and the shots.
- `Prelude` has what the conductor does before the movement and its times, and `Lens` a field of view that changes on every
  frame.
- `ConcertHall` builds the hall in both sizes, and `Audience` fills the seats: on every row at least half, with 85%
  villagers, 10% peaceful mobs and 5% monsters. In peaceful difficulty the monsters stay home.

`SymphonyClipTest`, `MovementClipTest`, `PreludeTest` and `AudienceTest` check the tuning, the places, the gestures and the shots.
