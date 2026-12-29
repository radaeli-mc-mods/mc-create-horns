"""Cuts the recordings of the Short into public/short/: vertical, light to preview, and with the sounds at even loudness.

python scripts/make-short-media.py <folder of the OBS recordings> [<film of the tuning_screen clip>]
"""
import subprocess
import sys
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

PROJECT = Path(__file__).resolve().parent.parent
OUT = PROJECT / 'public/short'
CONCERT = PROJECT / 'public/footage/showcase.mp4'
OBS = Path(sys.argv[1])
TUNING = Path(sys.argv[2]) if len(sys.argv) > 2 else PROJECT.parents[1] / 'runs/film/short-0.3.0/tuning_screen.mp4'
FPS = 60

# Name, file, first second, seconds, and the left edge of the 9:16 crop. The plane is not in the middle, so its crop moves
PICTURES = [
    ('train', OBS / 'britsh-horn.mkv', 13.7, 5.5, '550'),
    ('plane', OBS / 'jericho2.mkv', 162.6, 8.5, "'940-80*clip((t-3)/2.6,0,1)'"),
    ('sour', CONCERT, 0.1, 3.2, '656'),
    ('tune', CONCERT, 5.2, 4.5, '540'),
    ('motif', CONCERT, 17.55, 2.1, '656'),
    ('finale', CONCERT, 405.13, 4.6, '656'),
]
# Name, file, first second, seconds, and gain in dB
SOUNDS = [
    ('train-far', OBS / 'britsh-horn.mkv', 11.15, 1.6, 16),
    ('train-near', OBS / 'britsh-horn.mkv', 15.7, 3.4, 11),
    ('steam', OBS / 'britsh-horn.mkv', 20.55, 1.7, 9),
    ('plane', OBS / 'jericho2.mkv', 161.0, 10.1, 2),
    ('sour', CONCERT.with_suffix('.wav'), 0.1, 3.2, 0),
    ('tune', CONCERT.with_suffix('.wav'), 5.2, 4.5, 4),
    ('motif', CONCERT.with_suffix('.wav'), 17.55, 2.1, 0),
    ('finale', CONCERT.with_suffix('.wav'), 405.13, 4.6, 0),
]
# The panel in the 1440x2560 film, and the seconds of it for each second of `tune`: it rests on each note until the next one
PANEL = (1156, 296, 150, 1128)
MOUSE = [(0, 1.55), (0.35, 1.55), (1.0, 2.2), (1.05, 2.25), (1.75, 2.25), (2.0, 2.55), (2.05, 2.6), (2.75, 2.6), (3.0, 2.9), (3.05, 2.95), (4.5, 2.95)]
LIGHT = ['-c:v', 'libx264', '-crf', '15', '-preset', 'fast', '-g', '10', '-pix_fmt', 'yuv420p']


def ffmpeg(*args, **more):
    return subprocess.run(['ffmpeg', '-v', 'error', '-y', *map(str, args)], check=True, **more)


def picture(name, file, start, seconds, left):
    ffmpeg('-ss', start, '-t', seconds, '-i', file, '-an', '-vf', f'crop=608:1080:{left}:0,fps={FPS}', *LIGHT, OUT / f'{name}.mp4')


def sound(name, file, start, seconds, gain):
    ffmpeg('-ss', start, '-t', seconds, '-i', file, '-vn', '-af', f'volume={gain}dB,alimiter=limit=0.89:level=0', '-ar', 48000, '-c:a', 'pcm_s16le', OUT / f'{name}.wav')


def panel():
    width, height, left, top = PANEL
    first = MOUSE[0][1]
    raw = ffmpeg('-ss', first, '-t', MOUSE[-1][1] - first + 0.1, '-i', TUNING, '-an', '-vf', f'crop={width}:{height}:{left}:{top}',
                 '-f', 'rawvideo', '-pix_fmt', 'rgb24', '-', stdout=subprocess.PIPE).stdout
    size = width * height * 3
    frames = []
    for frame in range(round(MOUSE[-1][0] * FPS)):
        time = frame / FPS
        (a, x), (b, y) = next(pair for pair in zip(MOUSE, MOUSE[1:]) if time <= pair[1][0])
        at = round((x + (y - x) * (time - a) / (b - a) - first) * FPS) * size
        frames.append(raw[at:at + size])
    ffmpeg('-f', 'rawvideo', '-pix_fmt', 'rgb24', '-s', f'{width}x{height}', '-r', FPS, '-i', '-', *LIGHT, OUT / 'panel.mp4', input=b''.join(frames))


OUT.mkdir(parents=True, exist_ok=True)
with ThreadPoolExecutor(4) as pool:
    jobs = [pool.submit(picture, *row) for row in PICTURES] + [pool.submit(sound, *row) for row in SOUNDS] + [pool.submit(panel)]
    for job in jobs:
        job.result()
