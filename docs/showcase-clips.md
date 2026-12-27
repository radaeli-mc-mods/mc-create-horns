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
| 10 | 1.21.1 | `/showcase play fifth_symphony` | The opening of Beethoven's Fifth on 14 horns in a concert hall |

`/showcase release <scene>` plays every shot of a scene in a row. `/showcase stop` ends the current one, and
`/showcase list` shows them all.

The picture is black while the stage is built; the clip starts when it opens and ends when it goes black again. Do not
move the mouse in the middle: the clips of scene 4 use it. The position, inventory and options of the player come back
at the end.

`fifth_symphony` is not in the script of the first cut, so it has the next number.

Each clip builds a stage of its own at y 150, z -400 (the concert hall at z -600), and stops the daylight, weather and mob spawning of the world.

At 1920 x 1080 every clip fits the 9:16 crop in the middle, except `tuning_screen`: its screen is 1140 pixels wide there.

## Differences from playing by hand

- The Analog Lever passes its strength on at once. By hand, Create waits 15 ticks after it stops moving.
- `port_forge` and `port_fabric` play the horn without a player or redstone.

- `fifth_symphony` moves the levers behind the horns itself. The horns sound by redstone and by their own tuning, but the
  volume of each one is set for the clip and the Doppler effect is off, because the moving camera would put them out of
  tune. Both settings, and the render distance, come back at the end.

## Rehearsal

`-Prehearse="release 4;release 5"` plays the commands by itself, saves a picture of every fifth tick in
`rehearsal/` and logs the tick of each horn sound, then closes the game. It runs in `runs/rehearsal/1.21.1` or
`runs/rehearsal/1.20.1/<loader>`, which need a world called `clips` in `saves`. Set `ALSOFT_DRIVERS=null` for silence.
`-Ppictures=1` takes a picture of every tick and `-Ppictures=0` none. Do not minimize the window: shaders fail without a size.

## Writing one

Add a `Clip` to `Clips`: what is on the stage, and a `Take` with what happens on each tick. `ReleaseClipsTest` covers
ids, length and reach. A clip with scenery of its own has a `Place`, and `cut()` in the `Take` starts another shot.

The hall, the score and the camera of `fifth_symphony` are in `showcase/symphony` of the 1.21.1 target. `SymphonyScore` is
the only place with notes: 1 tick is 50 ms, and `SymphonyClipTest` checks every horn against its key.