"""Cuts the film of the movement down to the short: public/footage/cut.mp4 and cut.wav, from the parts in src/data/cut.json.

    python scripts/make-cut.py <film.mp4> <sound.wav> [sound]

The film keeps its whole width, in the height of the short. With `sound` only the sound is made again.
"""
import json
import subprocess
import sys
from pathlib import Path

import numpy as np

HERE = Path(__file__).resolve().parent.parent
OUT = HERE / 'public/footage'
PARTS = json.loads((HERE / 'src/data/cut.json').read_text(encoding='utf-8'))['parts']
FPS, FRAMES, RATE = 60, 3, 48000
TICK = RATE // 20
# The new sound starts this much before its beat, and what sounded before rings on under it for some more
EARLY, RISE, RING = round(0.012 * RATE), round(0.008 * RATE), round(0.12 * RATE)


def picture(film):
    pieces = []
    for index, part in enumerate(PARTS):
        piece = OUT / f'part-{index}.mp4'
        # Half a frame early, so that rounding never skips the first one
        start = max(0, part['from'] * FRAMES - 0.5) / FPS
        subprocess.run(['ffmpeg', '-v', 'error', '-y', '-ss', f'{start:.5f}', '-i', film, '-an', '-frames:v', str((part['to'] - part['from']) * FRAMES),
                        '-vf', 'scale=-2:1920:flags=lanczos,format=yuv420p', '-c:v', 'h264_amf', '-rc', 'cqp', '-qp_i', '17', '-qp_p', '17', '-g', '30',
                        '-colorspace', 'bt709', '-color_primaries', 'bt709', '-color_trc', 'bt709', str(piece)], check=True)
        pieces.append(piece)
    names = OUT / 'parts.txt'
    names.write_text(''.join(f"file '{piece.name}'\n" for piece in pieces), encoding='utf-8')
    subprocess.run(['ffmpeg', '-v', 'error', '-y', '-f', 'concat', '-i', str(names), '-c', 'copy', '-movflags', '+faststart', str(OUT / 'cut.mp4')], check=True)
    for file in (*pieces, names):
        file.unlink()


def sound(wav):
    raw = subprocess.run(['ffmpeg', '-v', 'error', '-i', wav, '-ac', '2', '-ar', str(RATE), '-f', 'f32le', '-'], capture_output=True, check=True).stdout
    whole = np.frombuffer(raw, np.float32).reshape(-1, 2)
    out = np.zeros((sum(part['to'] - part['from'] for part in PARTS) * TICK, 2), np.float32)
    at = 0
    for index, part in enumerate(PARTS):
        length, late = (part['to'] - part['from']) * TICK, part['sound'] * TICK
        first = at + late - (EARLY if index else 0)
        following = PARTS[index + 1]['sound'] if index + 1 < len(PARTS) else 0
        ends = at + length + (part.get('until', following) * TICK - EARLY if following else 0)
        last = min(ends + RING, len(out))
        piece = whole[part['from'] * TICK + first - at:][:last - first].copy()
        if index:
            piece[:RISE] *= np.linspace(0, 1, RISE)[:, None] ** 0.5
        # The next beat of the old place must not be heard: most of it is gone before that
        fall = len(piece) - (ends - first)
        if fall > 0:
            piece[-fall:] *= np.exp(-np.linspace(0, 7, fall))[:, None] * np.linspace(1, 0, fall)[:, None]
        out[first:first + len(piece)] += piece
        at += length
    peak = float(np.abs(out).max())
    print(f'{len(out) / RATE:.2f} s, peak {peak:.3f}')
    subprocess.run(['ffmpeg', '-v', 'error', '-y', '-f', 'f32le', '-ar', str(RATE), '-ac', '2', '-i', '-', '-c:a', 'pcm_s16le', str(OUT / 'cut.wav')],
                   input=(out / max(1, peak)).tobytes(), check=True)


if __name__ == '__main__':
    OUT.mkdir(parents=True, exist_ok=True)
    sound(sys.argv[2])
    if 'sound' not in sys.argv[3:]:
        picture(sys.argv[1])
