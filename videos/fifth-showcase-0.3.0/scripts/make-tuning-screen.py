"""Takes the panel of the tuning screen, with what shines through it, out of its film for src/components/TuningPanel.tsx.

Run in this project, with numpy, Pillow and ffmpeg: python scripts/make-tuning-screen.py <film of fifth_symphony_tuning>
The clip plays over black and then over white. What is behind shows by the difference of the two. Nothing glides on the
screen, so it is a few still pictures, public/tuning/<n>.png, and src/data/tuning-screen.json tells when each one comes.
"""
import json
import subprocess
import sys
from pathlib import Path

import numpy as np
from PIL import Image

WIDTH, HEIGHT, FPS = 2560, 1440, 60
FRAMES_PER_TICK = 3
# From PreludeScreenClip: when the shot of the tuning starts, when the mouse leaves for the button, over other chords, and the time over white
FROM, TO, AGAIN = 100, 181, 200
# One pixel of the interface
DOT = 5
# The film is not lossless
NOISE = 24
PROJECT = Path(__file__).resolve().parent.parent


def pictures(tick):
    frames = (TO - FROM) * FRAMES_PER_TICK
    command = ['ffmpeg', '-v', 'error', '-ss', str(tick / 20), '-i', sys.argv[1], '-frames:v', str(frames),
               '-f', 'rawvideo', '-pix_fmt', 'rgb24', '-']
    with subprocess.Popen(command, stdout=subprocess.PIPE) as film:
        for _ in range(frames):
            yield np.frombuffer(film.stdout.read(WIDTH * HEIGHT * 3), np.uint8).reshape(HEIGHT, WIDTH, 3)


def dots(picture):
    """The middle of each pixel of the interface."""
    return picture[DOT // 2::DOT, DOT // 2::DOT].astype(np.int16)


def changes(tick):
    """Frames from the start of the shot, with the picture from there on."""
    found = []
    for frame, picture in enumerate(pictures(tick)):
        now = dots(picture)
        if not found or np.abs(now - found[-1][1]).max() > NOISE:
            found.append((frame, now))
    return found


black, white = changes(FROM), changes(FROM + AGAIN)
print('over black', [frame for frame, _ in black], 'over white', [frame for frame, _ in white])
if len(black) != len(white) or any(abs(a[0] - b[0]) > 1 for a, b in zip(black, white)):
    raise SystemExit('The two times are not alike')

# Around the panel there is only the shade that the game lays over the world: how much, and of which color
through = 1 - (white[0][1] - black[0][1]).mean(axis=2)[0].mean() / 255
shade = 1 - through
shaded = black[0][1][0].mean(axis=0)
cards = []
for (_, dark), (_, light) in zip(black, white):
    alpha = np.clip(1 - (light - dark).mean(axis=2) / 255, 0, 1)
    # Without the shade, which belongs to the whole picture
    own = np.clip(1 - (1 - alpha) / (1 - shade), 0, 1)
    own[own < 0.03] = 0
    color = np.clip((dark - shaded * (1 - own[..., None])) / np.maximum(own, 1 / 255)[..., None], 0, 255)
    cards.append(np.dstack([color, own * 255]).round().astype(np.uint8))
# The first one has no tip under the button
inside = cards[0][..., 3] > 0
rows, columns = np.flatnonzero(inside.any(axis=1)), np.flatnonzero(inside.any(axis=0))
top, bottom, left, right = rows[0], rows[-1] + 1, columns[0], columns[-1] + 1
print('shade', round(shade, 3), shaded, 'panel', left, top, right - left, bottom - top)

folder = PROJECT / 'public/tuning'
folder.mkdir(exist_ok=True)
for index, card in enumerate(cards):
    Image.fromarray(card[top:bottom, left:right]).save(folder / f'{index}.png', optimize=True)
data = {'width': int(right - left), 'height': int(bottom - top), 'dot': DOT,
        'pictures': [{'frame': FROM * FRAMES_PER_TICK + frame, 'file': f'tuning/{index}.png'} for index, (frame, _) in enumerate(black)]}
(PROJECT / 'src/data/tuning-screen.json').write_text(json.dumps(data, indent=2) + '\n', encoding='utf-8')
print(data)
