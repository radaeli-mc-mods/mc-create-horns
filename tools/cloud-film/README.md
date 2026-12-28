# Filming on Google Colab

Films a showcase clip of 1.21.1 on a rented machine with an NVIDIA GPU, so the computer stays free. How filming works is in
[showcase-clips.md](../../docs/showcase-clips.md#filming).

| Script | Runs on | What it does |
|---|---|---|
| `pack.sh` | the computer | Packs the code, with changes that are not committed, `libs/`, and the mods, shaders, settings and world of `runs/rehearsal/1.21.1` |
| `setup.sh` | the machine | Installs Java, ffmpeg, a virtual screen and VirtualGL, and fails if OpenGL does not run on the GPU |
| `film.sh` | the machine | Films a clip without a screen or sound, and saves it |
| `mount-drive.sh` | the computer, in WSL | Connects the machine to Google Drive |
| `save.sh` | the machine | Copies the film to Google Drive and checks the copy. `film.sh` calls it |

## Once

The [Colab CLI](https://github.com/googlecolab/google-colab-cli) does not run on Windows, so it lives in WSL (Ubuntu). It needs
`uv tool install google-colab-cli`, an SSH key in `~/.ssh`, and a sign-in with `gcloud`:

```bash
gcloud auth application-default login --no-launch-browser \
    --scopes=openid,https://www.googleapis.com/auth/cloud-platform,https://www.googleapis.com/auth/userinfo.email,https://www.googleapis.com/auth/colaboratory
```

## Each time

In WSL, from the root of the repository. The machine spends compute units from `new` until `stop`, even when it does nothing.

```bash
bash tools/cloud-film/pack.sh /tmp/project.tar.gz
colab --auth=adc new -s film --gpu L4
colab --auth=adc upload -s film /tmp/project.tar.gz /content/project.tar.gz
colab --auth=adc ssh -s film -- 'mkdir -p horns && tar -xzf project.tar.gz -C horns && bash horns/tools/cloud-film/setup.sh'
bash tools/cloud-film/mount-drive.sh film
colab --auth=adc ssh -s film -- 'bash horns/tools/cloud-film/film.sh fifth_symphony_movement 1920x1080 test 200'
echo 'from google.colab import drive; drive.flush_and_unmount()' | colab --auth=adc exec -s film
colab --auth=adc stop -s film
```

Do not leave out `flush_and_unmount`: Drive sends the film in the background, and what it has not sent goes away with the
machine. The first `mount-drive.sh` shows an address where the owner of the Drive
has to allow the access, all of it. Later ones use the same permission.

`200` stops the clip after that many ticks; leave it out for the whole clip. `colab usage` shows the units left.

## Where the films go

To `My Drive/mc-mods/colab renders/horns` (one folder for each mod), each in a folder of its own with the date (UTC), the clip, the size and the name:

- `Films/` has whole clips and `Tests/` the ones that stop after some ticks.
- Next to the film are its SHA-256 and a text with the graphics card, the shader and the time it took.

Without Drive, `film.sh` stops before it films. It cannot see how much space is left there, only on the disk of the machine:
a whole film in 4K needs 23 GB. `SAVE=no` films anyway and leaves the film
on the machine. `ENCODER=x264` uses the processor instead of the graphics card.

## Good to know

- Colab closes a machine after some 20 minutes without code running in its kernel, and a download does not count.
- Downloading a whole film in 4K, 23 GB, from the machine was slow and kept stalling. That is why it goes to Drive.
- One GPU at a time. When there is no G4 free, `new` fails with 503.
