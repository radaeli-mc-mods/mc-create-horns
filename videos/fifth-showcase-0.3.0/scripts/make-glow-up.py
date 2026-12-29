"""Draws three horns on a row of brass casings, with their old models and with the new ones, for the card of the glow up.

Usage: python scripts/make-glow-up.py <jar of Create> [view]
Output: public/glow-up/<old or new>/NNN.png and src/data/glow-up.json. With a view, only that one, to look at.

The old models are the ones of v0.2.0, read from Git. Both rows are drawn from the same places, while the camera goes slowly
around them, so that one can be laid over the other. The casing is a texture of Create, so public/glow-up/ is not in Git.
"""
import copy
import functools
import io
import json
import math
import shutil
import subprocess
import sys
import zipfile
from concurrent.futures import ProcessPoolExecutor
from pathlib import Path

import numpy as np
from PIL import Image

HERE = Path(__file__).resolve().parents[1]
REPO = HERE.parents[1]
sys.path.insert(0, str(REPO / 'blockbench/tools'))
from render_anim import ExportCanvas, camera, gui_shade  # noqa: E402
from render_preview import axis_rot, face_corners  # noqa: E402

OLD = 'v0.2.0:src/main/resources/assets/create_horns/'
NEW = REPO / 'shared/src/main/resources/assets/create_horns'
VIEWS = 130
# Pixels of the video for one of a model, and how many times larger it is drawn before it is made smaller
SCALE, SMOOTH = 24, 2
PITCH = 22
# Degrees to the right of the front, from the first view to the last
YAW = (27, 11)
MARGIN = 6
BLOCK = 16
# From left to right, by size: the block of the row, and how it stands there. The siren of the ship takes two.
ROW = [('bike_bell', 0, 'up'), ('klaxon_horn', 1, 'up'), ('ship_foghorn', 2, 'east')]
LENGTH = 4 * BLOCK


def read(version, path):
    if version == 'new':
        return (NEW / path).read_bytes()
    return subprocess.run(['git', 'show', OLD + path], cwd=REPO, capture_output=True, check=True).stdout


def texture(data):
    return np.asarray(Image.open(io.BytesIO(data)).convert('RGBA')).astype(np.float32)


def stand(facing, p, vec=False):
    """From a model that faces north to its block in the row, as the blockstates turn it."""
    middle = 0 if vec else BLOCK / 2
    turn = axis_rot('x', 90) if facing == 'up' else axis_rot('y', -90)
    return turn @ (np.asarray(p, float) - middle) + middle


class Picture(ExportCanvas):
    """The same drawing, but it only works out the pixels that are inside of the triangle."""

    def tri(self, p, q, r, tex, lit):
        x0, x1 = max(0, math.floor(min(p[0], q[0], r[0]))), min(self.W - 1, math.ceil(max(p[0], q[0], r[0])))
        y0, y1 = max(0, math.floor(min(p[1], q[1], r[1]))), min(self.H - 1, math.ceil(max(p[1], q[1], r[1])))
        den = (q[1] - r[1]) * (p[0] - r[0]) + (r[0] - q[0]) * (p[1] - r[1])
        if x0 > x1 or y0 > y1 or abs(den) < 1e-9:
            return
        x, y = np.arange(x0, x1 + 1) + 0.5 - r[0], (np.arange(y0, y1 + 1) + 0.5 - r[1])[:, None]
        s = ((q[1] - r[1]) * x + (r[0] - q[0]) * y) / den
        t = ((r[1] - p[1]) * x + (p[0] - r[0]) * y) / den
        rows, columns = np.nonzero((s >= -1e-6) & (t >= -1e-6) & (s + t <= 1 + 1e-6))
        s, t = s[rows, columns], t[rows, columns]
        rows, columns, c = rows + y0, columns + x0, 1 - s - t
        z, u, v = (s * p[i] + t * q[i] + c * r[i] for i in (2, 3, 4))
        colour = tex[np.clip(v.astype(int), 0, tex.shape[0] - 1), np.clip(u.astype(int), 0, tex.shape[1] - 1)]
        seen = (z > self.depth[rows, columns] + 1e-4) & (colour[:, 3] > 127)
        rows, columns = rows[seen], columns[seen]
        self.depth[rows, columns] = z[seen]
        self.px[rows, columns] = colour[seen, :3] * lit


@functools.cache
def horns(version):
    """(normal, corners, texture, its rectangle in pixels), with the top of the casings at 0 and the row centred."""
    out = []
    for horn, block, facing in ROW:
        model = json.loads(read(version, f'models/block/{horn}/item.json'))
        sheets = {f'#{key}': texture(read(version, f'textures/{name.split(":")[1]}.png'))
                  for key, name in model['textures'].items() if key != 'particle'}
        # The mouth of the foghorn is in the next block
        move = np.array([block * BLOCK - LENGTH / 2, 0, -BLOCK / 2], float)
        for element in model['elements']:
            corners = face_corners(element['from'], element['to'])
            for side, face in element['faces'].items():
                n, points = corners[side]
                n, points = np.array(n, float), np.array(points, float)
                if 'rotation' in element:
                    turned = element['rotation']
                    turn, origin = axis_rot(turned['axis'], turned['angle']), np.array(turned['origin'], float)
                    n, points = turn @ n, (points - origin) @ turn.T + origin
                sheet = sheets[face['texture']]
                size = sheet.shape[0] / 16
                out.append((stand(facing, n, True), np.array([stand(facing, p) for p in points]) + move, sheet, [c * size for c in face['uv']]))
    return out


@functools.cache
def casings(jar):
    """The row, joined as in the game: each side has the tile of the connected texture for its neighbours."""
    with zipfile.ZipFile(jar) as create:
        sheet = texture(create.read('assets/create/textures/block/brass_casing_connected.png'))
    tile = sheet.shape[0] // 8
    count, out = LENGTH // BLOCK, []
    for block in range(count):
        left = block * BLOCK - LENGTH / 2
        for side, (n, points) in face_corners((left, -BLOCK, -BLOCK / 2), (left + BLOCK, 0, BLOCK / 2)).items():
            # Rows of the sheet: alone, with one on the left, with one on the right, with both
            row = 0 if side in ('east', 'west') else (block > 0) + 2 * (block < count - 1)
            out.append((np.array(n, float), np.array(points, float), sheet, (0, row * tile, tile, (row + 1) * tile)))
    return out


def yaw(view):
    return YAW[0] + (YAW[1] - YAW[0]) * view / (VIEWS - 1)


def draw(job):
    view, jar, (half, over, under), paths = job
    toward, right, up = camera(180 - yaw(view), PITCH)

    def add(canvas, quads):
        for n, points, sheet, (u0, v0, u1, v1) in quads:
            if n @ toward <= 1e-6:
                continue
            corners = [(((p @ right) * SCALE + half) * SMOOTH, (-(p @ up) * SCALE + over) * SMOOTH, p @ toward * SCALE, *uv)
                       for p, uv in zip(points, ((u0, v0), (u1, v0), (u1, v1), (u0, v1)))]
            light = 0.2 + 0.88 * gui_shade(n)
            canvas.tri(corners[0], corners[1], corners[2], sheet, light)
            canvas.tri(corners[0], corners[2], corners[3], sheet, light)

    row = Picture(2 * half * SMOOTH, (over + under) * SMOOTH)
    add(row, casings(jar))
    for version, path in paths.items():
        canvas = copy.deepcopy(row)
        add(canvas, horns(version))
        canvas.rgba().convert('RGBa').resize((2 * half, over + under), Image.BOX).convert('RGBA').save(path)


def box(jar):
    """The picture that holds every view of both rows: half its width, and what is over and under the middle of the row."""
    reach = np.zeros(3)
    for version in ('old', 'new'):
        points = np.concatenate([p for _, p, _, _ in casings(jar) + horns(version)])
        for view in (0, VIEWS // 2, VIEWS - 1):
            _, right, up = camera(180 - yaw(view), PITCH)
            reach = np.maximum(reach, [np.abs(points @ right).max(), (points @ up).max(), -(points @ up).min()])
    return [math.ceil(v * SCALE) + MARGIN for v in reach]


def main():
    jar = sys.argv[1]
    size = box(jar)
    half, over, under = size
    if len(sys.argv) > 2:
        draw((int(sys.argv[2]), jar, size, {version: HERE / f'out/glow-up-{version}.png' for version in ('old', 'new')}))
        return
    out = HERE / 'public/glow-up'
    if out.exists():
        shutil.rmtree(out)
    for version in ('old', 'new'):
        (out / version).mkdir(parents=True)
    jobs = [(view, jar, size, {version: out / version / f'{view:03d}.png' for version in ('old', 'new')}) for view in range(VIEWS)]
    with ProcessPoolExecutor(max_workers=10) as pool:
        list(pool.map(draw, jobs, chunksize=4))
    data = {'views': VIEWS, 'width': 2 * half, 'height': over + under, 'over': over, 'length': LENGTH * SCALE, 'yaw': YAW, 'pitch': PITCH}
    (HERE / 'src/data/glow-up.json').write_text(json.dumps(data, indent=2) + '\n', encoding='utf-8')
    print(data)


if __name__ == '__main__':
    main()
