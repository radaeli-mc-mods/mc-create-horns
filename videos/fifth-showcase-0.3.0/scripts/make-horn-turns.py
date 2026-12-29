"""Draws the three new horns going round, for the card of the new horns.

Usage: python scripts/make-horn-turns.py
Output: public/turns/<horn>/NNN.png, one full turn, and src/data/horn-turns.json.

The models are the ones of the game, from blockbench/tools. The light stays where it is while they turn.
"""
import functools
import json
import math
import shutil
import sys
from concurrent.futures import ProcessPoolExecutor
from pathlib import Path

import numpy as np
from PIL import Image

HERE = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(HERE.parents[1] / 'blockbench/tools'))
from build_horns import HORNS, UPRIGHT_HORNS  # noqa: E402
from horn_kit import SHEET, resolve_faces  # noqa: E402
from render_anim import ExportCanvas, camera, gui_shade  # noqa: E402
from render_preview import axis_rot, stand_up, world_quads  # noqa: E402

FRAMES = 240
# Pixels of the video for one of the model, and how many times larger it is drawn before it is made smaller
SCALE = {'ocean_liner_whistle': 18, 'british_whistle': 18, 'jericho_siren': 14}
SMOOTH = 3
PITCH = 20
MARGIN = 6
# Turns of the propeller in one turn of the horn: whole, so that the loop has no seam
PROPELLER = 6

# The middle of each horn, which it turns around, in its block
MIDDLE = {
    'ocean_liner_whistle': (8, 8, 8),
    'british_whistle': (8, 8, 8),
    'jericho_siren': (8, 8, 6),
}


@functools.cache
def model(horn_id):
    horn = HORNS[horn_id]()
    atlas, faces = resolve_faces(horn)
    return horn, [sheet.astype(np.float32) for sheet in atlas.sheets], faces


def quads(horn_id, propeller):
    """(normal, corners, texture, its rectangle in pixels), around the middle of the horn."""
    horn, sheets, faces = model(horn_id)
    middle = np.array(MIDDLE[horn_id], float)
    pose = {'propeller': [('rot', 'z', -propeller)]} if horn_id == 'jericho_siren' else {}
    for n, points, sheet, uv in world_quads(horn, faces, pose):
        if horn_id in UPRIGHT_HORNS:
            n, points = stand_up(n, True), np.array([stand_up(p) for p in points])
        yield n, points - middle, sheets[sheet], [c * SHEET / 16 for c in uv]


def project(points, scale):
    toward, right, up = camera(0, PITCH)
    return np.stack([points @ right, -(points @ up), points @ toward], -1) * scale


def box(horn_id):
    """The picture that holds the whole turn: half its width, and what is over and under the middle."""
    points = np.concatenate([p for angle in (0, 30, 60, 90, 120, 150) for _, p, _, _ in quads(horn_id, angle)])
    reach = np.hypot(points[:, 0], points[:, 2])
    slope, rise = math.sin(math.radians(PITCH)), math.cos(math.radians(PITCH))
    over = (points[:, 1] * rise + reach * slope).max()
    under = (-points[:, 1] * rise + reach * slope).max()
    return [math.ceil(v * SCALE[horn_id]) + MARGIN for v in (reach.max(), over, under)]


def draw(job):
    horn_id, index, (half, over, under) = job
    turned = axis_rot('y', 360 * index / FRAMES)
    canvas = ExportCanvas(2 * half * SMOOTH, (over + under) * SMOOTH)
    toward = camera(0, PITCH)[0]
    for n, points, texture, (u0, v0, u1, v1) in quads(horn_id, 360 * PROPELLER * index / FRAMES):
        n = turned @ n
        if n @ toward <= 1e-6:
            continue
        flat = project(points @ turned.T, SCALE[horn_id])
        corners = [((x + half) * SMOOTH, (y + over) * SMOOTH, z, *uv)
                   for (x, y, z), uv in zip(flat, ((u0, v0), (u1, v0), (u1, v1), (u0, v1)))]
        # A bit more light than an item in the inventory, for a dark card
        light = 0.22 + 0.88 * gui_shade(n)
        canvas.tri(corners[0], corners[1], corners[2], texture, light)
        canvas.tri(corners[0], corners[2], corners[3], texture, light)
    picture = canvas.rgba().convert('RGBa').resize((2 * half, over + under), Image.BOX).convert('RGBA')
    picture.save(HERE / f'public/turns/{horn_id}/{index:03d}.png')


def main():
    turns, jobs = {}, []
    for horn_id in MIDDLE:
        out = HERE / 'public/turns' / horn_id
        if out.exists():
            shutil.rmtree(out)
        out.mkdir(parents=True)
        half, over, under = box(horn_id)
        turns[horn_id] = {'width': 2 * half, 'height': over + under}
        jobs += [(horn_id, index, (half, over, under)) for index in range(FRAMES)]
    with ProcessPoolExecutor(max_workers=10) as pool:
        list(pool.map(draw, jobs, chunksize=8))
    (HERE / 'src/data/horn-turns.json').write_text(json.dumps({'frames': FRAMES, 'horns': turns}, indent=2) + '\n', encoding='utf-8')
    print(turns)


if __name__ == '__main__':
    main()
