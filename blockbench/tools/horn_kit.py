"""Shared kit for the Create: Horns pilot models.

Builds, from one Python description per horn:
  * procedural pixel-art textures (Create palette, 1 texel = 1 model px, packed in 32x32 sheets)
  * blockbench/<id>.bbmodel (Generic Model format: groups with pivots + locators for emitter points)
  * Java block models (block.json / block_back.json / block_front.json, one JSON per moving part,
    item.json with display transforms) and models/item/<id>.json
  * rig data used by render_preview.py and by the docs

Coordinates are Minecraft block-model pixels (0..16 per block), modeled for facing=north:
the horn mouth points to -Z. Tier 4 uses the BACK block as origin (front block = z -16..0).
"""
from __future__ import annotations

import base64
import io
import json
import math
import uuid
from dataclasses import dataclass, field
from pathlib import Path

import numpy as np
from PIL import Image

PROJECT = Path(__file__).resolve().parents[2]
ASSETS = PROJECT / 'shared/src/main/resources/assets/create_horns'
MODID = 'create_horns'
SHEET = 32  # texture sheet size; UV space is 0..16 so 1 texel = 0.5 UV = 1 model px

# ---------------------------------------------------------------- palette (Create-style ramps, dark -> light)
def _hex(s):
    return tuple(int(s[i:i + 2], 16) for i in (0, 2, 4))

RAMPS = {k: [_hex(c) for c in v.split()] for k, v in {
    'brass':    '4f3118 9e6947 cea05a e4b763 f7cb6c ffeb8c',
    'copper':   '5b2924 904931 a75a40 c26b4c d67b5b e3826c',
    'andesite': '3c403e 585b58 707570 8f9691 9aa49d b4bdb6',
    'iron':     '222225 35343a 46454b 5a5960 77747a 9c9a9e',
    'chrome':   '2c3138 525c67 7c8893 a6b2bc cfd9e0 f6fafc',
    'interior': '0f0c0c 1a1515 251e1d 312826 3c3230 4a3e3a',
    'rubber':   '1c1a1c 2a272a 363236 433e43 524c52 615a61',
    'crimson':  '4a1019 7d1b2b b32b3e db4455 f56978 ffa8b2',
    'cream':    '7a7160 9c927d bdb39c d6cdb8 e8e0cc f5f0e2',
}.items()}

BAYER = np.array([[0, 2], [3, 1]]) / 4.0 - 0.375

# face -> (u axis, u sign, v axis, v sign) in world space (MC default UV orientation)
FACE_UV = {
    'north': (0, -1, 1, -1), 'south': (0, 1, 1, -1),
    'east': (2, -1, 1, -1), 'west': (2, 1, 1, -1),
    'up': (0, 1, 2, 1), 'down': (0, 1, 2, -1),
}
FACE_NORMAL = {'north': (2, -1), 'south': (2, 1), 'east': (0, 1), 'west': (0, -1), 'up': (1, 1), 'down': (1, -1)}
DIRS = ['north', 'east', 'south', 'west', 'up', 'down']


def _noise(x, y, seed):
    h = (x * 374761393 + y * 668265263 + seed * 2246822519) & 0xFFFFFFFF
    h = ((h ^ (h >> 13)) * 1274126177) & 0xFFFFFFFF
    return (h & 0xFFFF) / 65535.0


# One highlight across the stepped rim, with a quieter lower edge.
_SCOOTER_RIM = {
    'scooter_top': [[3.25, 4.25, 3.65, 3.15]],
    'scooter_w': [[3.25], [3.1], [2.85], [2.55]],
    'scooter_e': [[3.05], [2.85], [2.6], [2.4]],
    'scooter_bot': [[2.5, 2.45, 2.4, 2.4]],
}


def _snail_tile(mat, variant, w, h):
    """One light across the lip, a dark bore and a low-contrast flush copper hub."""
    y, x = np.mgrid[0:h, 0:w]
    v = y / max(1, h - 1)
    if variant == 'snail_rim_top':
        stops = np.array([[3.25, 4.55, 3.85, 3.4, 3.1][:w]])
    elif variant == 'snail_rim_bottom':
        stops = 2.25 - .2 * x / (w - 1)
    elif variant in ('snail_rim_east', 'snail_rim_west'):
        stops = (3.15 if variant.endswith('east') else 2.95) - .7 * v
    elif variant == 'snail_inner':
        stops = np.full((h, w), 1.05)
    elif variant == 'snail_edge_top' and w >= 4:
        stops = 3.25 + .9 * (x == w - 2) + .35 * (x == w - 3) - .25 * y
    elif variant.startswith('snail_edge_'):
        tone = {'top': 3.3, 'bottom': 2.1, 'east': 2.85, 'west': 2.7}[variant.removeprefix('snail_edge_')]
        stops = np.full((h, w), tone)
    elif variant in ('snail_scroll', 'snail_hub'):
        # At this scale the shell has just one pixel around its spindle.
        stops = 2.85 - 1.4 * v - .55 * (y == h - 1)
    elif variant in ('snail_crown', 'snail_top'):
        stops = 3.1 + .55 * ((x == 1) & (y == 0)) - .3 * (x == w - 1)
    elif variant == 'snail_front':
        stops = 2.8 - 1.45 * v
    elif variant == 'snail_back':
        stops = np.full((h, w), 2.35)
    elif variant == 'snail_neck':
        stops = 2.45 - .8 * v
    else:
        raise ValueError(variant)
    tile = np.full((h, w, 4), 255, dtype=np.uint8)
    for channel, values in enumerate(zip(*RAMPS[mat])):
        tile[:, :, channel] = np.rint(np.interp(stops, np.arange(len(values)), values))
    if variant == 'snail_hub':
        tile[:-1, 1:-1, :3] = RAMPS['copper'][1]
        tile[0, 1:-1, :3] = RAMPS['copper'][2]
    return tile


def _klaxon_tile(mat, variant, w, h):
    # The stepped cone shares one soft vertical gradient, with a short glint on the lip.
    tones = np.full((h, w), 3.0)
    if variant == 'klaxon_top':
        tones[:] = 3.45
        if w == 8:
            tones[0] = [3.45, 3.75, 4.35, 4.05, 3.65, 3.5, 3.45, 3.45]
    elif variant == 'klaxon_crown':
        tones[:] = 3.45
        if w == 8:
            tones[0, 4:7] = [3.9, 4.25, 3.7]
    elif variant == 'klaxon_bot':
        tones[:] = 2.55
    elif variant in ('klaxon_side', 'klaxon_inner', 'klaxon_vents'):
        tones[:] = np.linspace(3.4, 2.65, h)[:, None]
        if variant == 'klaxon_inner':
            tones[:] = np.linspace(2.25, 1.8, h)[:, None] if h == 6 else 2.0
        elif variant == 'klaxon_vents':
            # The drum's reflection crosses the plate above the slots and fades on the first slat.
            tones[0, 1:4] = [4.1, 4.8, 4.0]
            tones[2, 2] = 3.9
    elif variant == 'klaxon_tip':
        tones[:] = 5
    elif variant == 'klaxon_shadow':
        mat = 'iron'
        tones[:] = 0.85
    else:
        raise ValueError(variant)
    tile = np.full((h, w, 4), 255, dtype=np.uint8)
    for channel, values in enumerate(zip(*RAMPS[mat])):
        tile[:, :, channel] = np.rint(np.interp(tones, np.arange(len(values)), values))
    if variant == 'klaxon_vents':
        tile[1:5:2, 1:-1, :3] = RAMPS['interior'][5]
    return tile


def paint(mat, variant, w, h, circ=None, seed=0):
    """Return an (h, w, 4) uint8 tile. circ = 'u'|'v'|None: circumferential direction for tubes.

    A tuple of rows is a finished tile of fractional palette stops, see tone_face.
    """
    if isinstance(variant, tuple):
        stops = np.asarray(variant)
        assert stops.shape == (h, w), f'{stops.shape} tones on a {h}x{w} face'
        tile = np.full((h, w, 4), 255, dtype=np.uint8)
        for channel, values in enumerate(zip(*RAMPS[mat])):
            tile[:, :, channel] = np.rint(np.interp(stops, np.arange(len(values)), values))
        return tile
    if variant in ('bugle_pipe', 'bugle_top', 'bugle_bottom'):
        # The straight run of the loop, lit like its bends, with a copper ferrule painted at the centre.
        if variant == 'bugle_pipe':
            stops = np.array([[4.4] * w, [2.9] * w])
            ferrule = np.s_[:, 2]
        else:
            stops = np.array([[3.1, 4.6] if variant == 'bugle_top' else [2.3, 3.8]] * h)
            ferrule = np.s_[2, :]
        rows = tuple(map(tuple, stops))
        tile = paint(mat, rows, w, h)
        tile[ferrule] = paint('copper', rows, w, h)[ferrule]
        return tile
    if variant == 'truck_cap':
        assert w == h == 6
        tile = _klaxon_tile(mat, 'klaxon_side', w, h)
        tile[0, 1:4, :3] = [RAMPS[mat][4], RAMPS[mat][5], RAMPS[mat][4]]
        tile[1, 1:3, :3] = RAMPS[mat][4]
        tile[-1, :, :3] = RAMPS[mat][2]
        return tile
    if variant.startswith('snail_'):
        return _snail_tile(mat, variant, w, h)
    if variant.startswith('klaxon_'):
        return _klaxon_tile(mat, variant, w, h)
    ramp = RAMPS[mat]
    ys, xs = np.mgrid[0:h, 0:w]
    if variant in _SCOOTER_RIM or variant == 'bulb_copper':
        if variant in _SCOOTER_RIM:
            stops = np.asarray(_SCOOTER_RIM[variant])
        else:
            stops = 3.25 - 0.45 * ys / max(1, h - 1)
        assert stops.shape == (h, w), variant
        tile = np.full((h, w, 4), 255, dtype=np.uint8)
        for channel, values in enumerate(zip(*ramp)):
            tile[:, :, channel] = np.rint(np.interp(stops, np.arange(len(values)), values))
        return tile
    b = np.full((h, w), 0.56)
    override = {}  # (x, y) -> (ramp name, index)

    def bevel(strength=1.0):
        if w >= 3 and h >= 3:
            b[0, :] += 0.24 * strength
            b[:, 0] += 0.12 * strength
            b[-1, :] -= 0.26 * strength
            b[:, -1] -= 0.14 * strength
        elif h <= 2 and w >= 2:
            b[0, :] += 0.14
        elif w <= 2 and h >= 2:
            b[:, 0] += 0.14

    def speckle(amount=0.09):
        for y in range(h):
            for x in range(w):
                n = _noise(x, y, seed)
                if n > 0.86:
                    b[y, x] += amount
                elif n < 0.12:
                    b[y, x] -= amount

    if variant in ('tube', 'grillebar') and circ:
        n = w if circ == 'u' else h
        t = (np.arange(n) + 0.5) / n
        prof = 0.28 + 0.52 * np.sin(np.pi * t) ** 0.6
        prof += 0.26 * np.exp(-((t - 0.3) / 0.13) ** 2)  # specular stripe
        b = np.tile(prof, (h, 1)) if circ == 'u' else np.tile(prof[:, None], (1, w))
        if variant == 'tube' and mat != 'chrome':
            speckle(0.05)
    elif variant == 'bulb_shoulder':
        b[:] = np.array([[3, 4], [4, 4], [3, 3], [2, 2], [1, 1]]) / 5
    elif variant in ('bell_shell', 'bell_rim'):
        # A short, stepped reflection on the shell fades into a quieter lip.
        tones = np.array([[3, 4, 4, 3, 3],
                          [3, 4, 3, 3, 2]] if variant == 'bell_shell' else
                         [[2, 3, 3, 3, 3, 2]])
        b[:] = (tones if circ == 'u' else tones.T[::-1]) / 5
    elif variant == 'bell_edge':
        b[:] = 0.56
    elif variant == 'scooter_inner':
        b[:] = 0.3
    elif variant == 'bell_contact':
        b[:] = 0.24
    elif variant == 'foghorn_rod':
        # East face runs from the cylinder to the piston head.
        b[:] = 0.64
        b[:, 0] = 0.36
        b[:, -1] = 0.52
    elif variant == 'foghorn_glint':
        b[:] = 0.8
    elif variant == 'foghorn_shade':
        b[:] = 0.32
    elif variant == 'foghorn_inlet':
        b[0, :] = 0.7
        b[1, :] = 0.08
        b[2, :] = 0.32
    elif variant == 'foghorn_edge':
        b[0, :] = 0.48
        b[1, :] = 0.22
    elif variant == 'foghorn_plate':
        b[:] = 0.41
        b[:, (0, -1)] = 0.59
        speckle(0.04)
    elif variant == 'foghorn_shell':
        # A painted hoop across the sides (Z along U) and caps (Z along V).
        bevel(0.6)
        speckle(0.05)
        if circ == 'v':
            b[:, w // 2] -= 0.18
            b[:, (2, -3)] -= 0.14
        else:
            b[h // 2, :] -= 0.18
            b[(2, -3), :] -= 0.14
    elif variant == 'foghorn_cover':
        # The 10x6 centre and both 6x2 caps share the same vertical rib.
        b[:, w // 2 - 1] += 0.18
        b[:, w // 2] -= 0.16
        if h == 6:
            b[h // 2 - 1, :] += 0.18
            b[h // 2, :] -= 0.16
    elif variant == 'dome':
        if w <= 2 and h <= 2:
            cx, cy = 0.25 * (w - 1), 0.25 * (h - 1)
            r = np.hypot(xs - cx, ys - cy) / max(1.0, 0.9 * max(w, h))
            b = 0.96 - 0.45 * r
        else:
            cx, cy = 0.36 * (w - 1), 0.34 * (h - 1)
            r = np.hypot(xs - cx, ys - cy) / max(1.0, 0.75 * max(w, h))
            b = 0.98 - (0.55 if mat == 'chrome' else 0.75) * r
            if w >= 4:
                if mat == 'chrome':
                    b[0, :] -= 0.03; b[-1, :] -= 0.12; b[:, -1] -= 0.08; b[:, 0] -= 0.02
                else:
                    b[0, :] -= 0.05; b[-1, :] -= 0.22; b[:, -1] -= 0.15; b[:, 0] -= 0.03
        if mat == 'chrome':
            b = np.maximum(b, 0.38)
    elif variant == 'coil':
        # Helical spring coils (works down to 1x2)
        for y in range(h):
            for x in range(w):
                if y % 2 == 0:
                    override[(x, y)] = (mat, 5 if x == 0 else 4)
                else:
                    override[(x, y)] = (mat, 0 if mat == 'chrome' else 1)
    elif variant == 'louver':
        # Armored horizontal louver slat with crisp top highlight, deep bottom shadow, and corner rivets
        b[:] = 0.56
        if h >= 2:
            b[0, :] += 0.22
            b[-1, :] -= 0.24
        if w >= 4:
            b[:, 0] += 0.10
            b[:, -1] -= 0.12
            override[(1, 0)] = (mat, 5)
            override[(w - 2, 0)] = (mat, 5)
            if h >= 2:
                override[(1, 1)] = (mat, 1)
                override[(w - 2, 1)] = (mat, 1)
    elif variant == 'hole':
        cx, cy = (w - 1) / 2, (h - 1) / 2
        r = np.maximum(np.abs(xs - cx) / max(cx, 0.5), np.abs(ys - cy) / max(cy, 0.5))
        for y in range(h):
            for x in range(w):
                v = 0.05 + 0.5 * r[y, x] ** 1.8 - (0.12 if y == 0 else 0) + BAYER[y % 2, x % 2] * 0.25
                override[(x, y)] = ('interior', int(np.clip(round(v * 5), 0, 5)))
    elif variant == 'mouth':
        if w <= 2 and h <= 2:
            for y in range(h):
                for x in range(w):
                    if x == w - 1 and y == h - 1:
                        override[(x, y)] = ('interior', 0)
                    elif x == 0 and y == 0:
                        override[(x, y)] = (mat, 4)
                    else:
                        override[(x, y)] = (mat, 2)
        else:
            cx, cy = (w - 1) / 2, (h - 1) / 2
            r = np.maximum(np.abs(xs - cx) / max(cx, 0.5), np.abs(ys - cy) / max(cy, 0.5))
            ring = (xs == 0) | (ys == 0) | (xs == w - 1) | (ys == h - 1)
            inner_ring = ((xs == 1) | (ys == 1) | (xs == w - 2) | (ys == h - 2)) & ~ring
            for y in range(h):
                for x in range(w):
                    if ring[y, x]:
                        v = 0.82 if (y == 0 or x == 0) else 0.42
                        override[(x, y)] = (mat, int(np.clip(round(v * 5), 0, 5)))
                    elif inner_ring[y, x] and w >= 8:
                        v = 0.5 if (y == 1 or x == 1) else 0.3
                        override[(x, y)] = (mat, int(np.clip(round(v * 5), 0, 5)))
                    else:
                        v = 0.08 + 0.55 * r[y, x] ** 1.6
                        if y <= 1 + (w >= 8):
                            v -= 0.12  # shadow under the top lip
                        v += BAYER[y % 2, x % 2] * 0.25
                        override[(x, y)] = ('interior', int(np.clip(round(v * 5), 0, 5)))
    elif variant == 'beacon':
        cx, cy = (w - 1) / 2, (h - 1) / 2
        r = np.hypot(xs - cx, ys - cy) / max(1.0, 0.7 * max(w, h))
        b = 1.0 - 0.55 * r
        if w >= 3 and h >= 3:
            b[0, :] -= 0.12; b[-1, :] -= 0.18; b[:, 0] -= 0.12; b[:, -1] -= 0.18
    elif variant == 'gauge':
        # Vintage brass-bezeled pressure gauge dial with crimson red danger zone on upper-right
        cx, cy = (w - 1) / 2, (h - 1) / 2
        for y in range(h):
            for x in range(w):
                border = (x == 0 or y == 0 or x == w - 1 or y == h - 1)
                if border:
                    v = 4 if (y == 0 or x == 0) else 1
                    override[(x, y)] = ('brass', v)
                else:
                    dx, dy = x - cx, y - cy
                    # upper-right quadrant red zone (near outer edge of dial)
                    if dx > 0 and dy <= 0 and (x == w - 2 or y == 1):
                        override[(x, y)] = ('crimson', 3 if y == 1 else 2)
                    elif (x == 1 and y == h - 2) or (x == w // 2 and y == 1):
                        override[(x, y)] = ('interior', 1)  # tick marks
                    elif abs(dx) < 0.7 and abs(dy) < 0.7:
                        override[(x, y)] = ('iron', 2)  # hub shadow
                    else:
                        v = 4 if (y <= 2 and x <= 2) else (3 if y < h - 2 else 2)
                        override[(x, y)] = ('cream', v)
    elif variant == 'slit':
        # Whistle labium cutout slot centered on the pipe face (respects tube circumference axis)
        bevel(0.8)
        if circ == 'u' or (circ is None and w >= h):
            # Pipe axis along V (e.g. 3x2 up/down faces): centered dark mouth + highlighted bottom lip
            xs_s = range(1, w - 1) if w >= 3 else range(w)
            y_cut = 0 if h <= 2 else max(1, h // 2 - 1)
            for x in xs_s:
                override[(x, y_cut)] = ('interior', 0)
                if y_cut + 1 < h:
                    override[(x, y_cut + 1)] = (mat, 4)
        else:
            # Pipe axis along U (e.g. 2x3 east/west faces): centered dark mouth + chamfered lip, never edge-bleeding
            ys_s = range(1, h - 1) if h >= 3 else range(h)
            x_cut = 0 if w <= 2 else max(1, w // 2 - 1)
            for y in ys_s:
                override[(x_cut, y)] = ('interior', 0)
                if x_cut + 1 < w:
                    override[(x_cut + 1, y)] = (mat, 4)
    else:
        bevel(1.0 if variant != 'soft' else 0.6)
        if mat != 'chrome':
            speckle()

    if variant == 'scooter_slots':
        # The 2x2 cap covers the centre. Cut the slots into the exposed rows.
        b[:] = np.array([[3, 2, 2, 3], [3, 2, 2, 2], [2, 2, 2, 2], [2, 1, 1, 2]]) / 5
        for row in (0, 3):
            override[1, row] = ('interior', 0)
            override[2, row] = ('interior', 1)
    if variant == 'vent':
        if w >= 3 and h >= 3:
            for y in range(1, h - 1):
                for x in range(1, w - 1):
                    if y % 2 == 1:
                        override[(x, y)] = ('interior', 1 if x > 1 else 0)
                    else:
                        b[y, x] = 0.62
        elif w == 2 and h >= 4:
            for y in range(1, h - 1):
                if y % 2 == 1:
                    override[(0, y)] = ('interior', 0)
                    override[(1, y)] = ('interior', 2)
        elif h == 2 and w >= 4:
            for x in range(1, w - 1):
                if x % 2 == 1:
                    override[(x, 0)] = ('interior', 0)
                    override[(x, 1)] = ('interior', 2)
    if variant == 'slots':  # vertical slots
        for y in range(1, h - 1):
            for x in range(1, w - 1):
                if x % 2 == 1:
                    override[(x, y)] = ('interior', 1 if y > 1 else 0)
    if variant in ('rivets', 'rivet_row'):
        pts = []
        if w >= 4 and h >= 4:
            if variant == 'rivets':
                xs_r = [1, w - 2] + ([w // 2] if w >= 9 else [])
                ys_r = [1, h - 2] + ([h // 2] if h >= 9 else [])
                pts = [(x, y) for x in xs_r for y in ys_r if (x in (1, w - 2) or y in (1, h - 2))]
            else:
                for x in range(1, w - 1, 3):
                    pts += [(x, 1), (x, h - 2)]
        elif max(w, h) >= 3 and min(w, h) >= 2:
            if w == 3 and h == 3:
                pts = [(1, 1)]
            elif w >= h:
                ry = 0 if h == 2 else 1
                if variant == 'rivet_row':
                    pts = [(x, ry) for x in range(1, w - 1, 3)]
                else:
                    xs_r = [1, w - 2] + ([w // 2] if w >= 7 else [])
                    pts = [(x, ry) for x in xs_r]
            else:
                rx = 0 if w == 2 else 1
                if variant == 'rivet_row':
                    pts = [(rx, y) for y in range(1, h - 1, 3)]
                else:
                    ys_r = [1, h - 2] + ([h // 2] if h >= 7 else [])
                    pts = [(rx, y) for y in ys_r]
        elif max(w, h) >= 4 and min(w, h) == 1:
            if w >= h:
                for x in range(1, w - 1, 3):
                    override[(x, 0)] = (mat, 5)
                    if x + 1 < w:
                        override[(x + 1, 0)] = (mat, 1)
            else:
                for y in range(1, h - 1, 3):
                    override[(0, y)] = (mat, 5)
                    if y + 1 < h:
                        override[(0, y + 1)] = (mat, 1)
        elif w == 2 and h == 2:
            override[(0, 0)] = (mat, 5)
            override[(1, 1)] = (mat, 1)
        for x, y in pts:
            override[(x, y)] = (mat, 5)
            if x + 1 < w and y + 1 < h and min(w, h) >= 4:
                override[(x + 1, y + 1)] = (mat, 0 if mat != 'chrome' else 1)
            if y + 1 < h:
                override.setdefault((x, y + 1), (mat, 1))

    tile = np.zeros((h, w, 4), np.uint8)
    for y in range(h):
        for x in range(w):
            if (x, y) in override:
                rn, i = override[(x, y)]
                c = RAMPS[rn][i]
            else:
                v = b[y, x] * 5 + BAYER[y % 2, x % 2] * 0.6
                c = ramp[int(np.clip(round(v), 0, 5))]
            tile[y, x] = (*c, 255)
    return tile


# ---------------------------------------------------------------- scene description
@dataclass
class Box:
    name: str
    frm: tuple
    to: tuple
    mat: str
    axis: str | None = None          # cylinder axis ('x'|'y'|'z') for tube shading
    faces: dict | None = None        # dir -> variant | None (omitted); missing dirs use default
    rot: tuple | None = None         # (axis, angle, origin)
    skip: tuple = ()                 # faces to omit
    seed: int = 0
    crop_uv: bool = False            # reserve whole texels but crop the last one on fractional faces
    texel: int = 1                   # model pixels that one texel covers


@dataclass
class Locator:
    name: str
    pos: tuple
    direction: tuple                 # unit vector of the emission (block space, facing north)
    note: str = ''


@dataclass
class Group:
    name: str
    pivot: tuple
    file: str                        # 'block', 'block_back', 'block_front' or partial name
    role: str = 'body'               # root | body | bell | actuator
    boxes: list = field(default_factory=list)
    children: list = field(default_factory=list)
    locators: list = field(default_factory=list)
    motion: str = ''                 # doc: main motion axis
    motion_range: str = ''           # doc: suggested range
    file_offset: tuple = (0, 0, 0)   # added to coords when exporting this group's file (T4 front block)

    def walk(self, parent=None):
        yield self, parent
        for c in self.children:
            yield from c.walk(self)


@dataclass
class Horn:
    id: str
    root: Group
    display: dict
    particle_mat: str = 'brass'
    item_offset: tuple = (0, 0, 0)

    def groups(self):
        return list(self.root.walk())


def tube(name, cx, cy, z0, z1, size, mat, **kw):
    """Square section 'tube' along Z centred on (cx, cy)."""
    s = size / 2
    return Box(name, (cx - s, cy - s, z0), (cx + s, cy + s, z1), mat, axis='z', **kw)


def octo(name, cx, cy, z0, z1, d, mat, cut=2, front=None, back=None, side=None):
    """Octagon-ish drum along Z built from 3 non-overlapping boxes (no coplanar end faces):
    a full-width middle slab (d x d-cut) plus top and bottom caps (d-cut x cut/2)."""
    r, rc = d / 2, (d - cut) / 2
    ends = {k: v for k, v in {'north': front, 'south': back}.items() if v}
    mid = Box(name + '_mid', (cx - r, cy - rc, z0), (cx + r, cy + rc, z1), mat, axis='z',
              faces=ends | ({'east': side, 'west': side} if side else {}))
    top = Box(name + '_top', (cx - rc, cy + rc, z0), (cx + rc, cy + r, z1), mat, axis='z',
              faces=ends | ({'up': side} if side else {}), skip=('down',))
    bot = Box(name + '_bot', (cx - rc, cy - r, z0), (cx + rc, cy - rc, z1), mat, axis='z',
              faces=ends | ({'down': side} if side else {}), skip=('up',))
    return [mid, top, bot]


def ring(name, cx, cy, z0, z1, outer, mat, t=1, front='flat', face_dir='north'):
    """Hollow square mouth rim (4 bars) along Z; the opening is (outer - 2t) wide."""
    r = outer / 2
    f = {face_dir: front}
    return [
        Box(name + '_top', (cx - r, cy + r - t, z0), (cx + r, cy + r, z1), mat, axis='z', faces=f),
        Box(name + '_bottom', (cx - r, cy - r, z0), (cx + r, cy - r + t, z1), mat, axis='z', faces=f),
        Box(name + '_west', (cx - r, cy - r + t, z0), (cx - r + t, cy + r - t, z1), mat, axis='z', faces=f,
            skip=('up', 'down')),
        Box(name + '_east', (cx + r - t, cy - r + t, z0), (cx + r, cy + r - t, z1), mat, axis='z', faces=f,
            skip=('up', 'down')),
    ]


# ---------------------------------------------------------------- face resolution + atlas
def face_size(box, d):
    """In texels."""
    f, t = box.frm, box.to
    ua, _, va, _ = FACE_UV[d]
    return (round((t[ua] - f[ua]) / box.texel, 3), round((t[va] - f[va]) / box.texel, 3))


def tone_face(box, d, tone):
    """Paint face `d` from tone(x, y, z), sampled at each texel centre in model space.

    Neighbouring boxes sample the same function, so a highlight crosses their seams unbroken.
    """
    ua, us, va, vs = FACE_UV[d]
    na, ns = FACE_NORMAL[d]
    w, h = (math.ceil(n) for n in face_size(box, d))
    rows = []
    for j in range(h):
        row = []
        for i in range(w):
            pos = [0, 0, 0]
            pos[na] = box.to[na] if ns > 0 else box.frm[na]
            pos[ua] = box.frm[ua] + i + 0.5 if us > 0 else box.to[ua] - i - 0.5
            pos[va] = box.frm[va] + j + 0.5 if vs > 0 else box.to[va] - j - 0.5
            row.append(round(tone(*pos), 2))
        rows.append(tuple(row))
    box.faces = {**(box.faces or {}), d: tuple(rows)}


def face_variant(box, d):
    if d in box.skip:
        return None
    if box.faces and d in box.faces:
        return box.faces[d]
    na = FACE_NORMAL[d][0]
    if box.axis is not None and 'xyz'.index(box.axis) != na:
        return 'tube'
    return 'flat'


def circ_dir(box, d):
    if box.axis is None:
        return None
    ax = 'xyz'.index(box.axis)
    ua, _, va, _ = FACE_UV[d]
    if FACE_NORMAL[d][0] == ax:
        return None
    return 'v' if ua == ax else 'u'


class Atlas:
    def __init__(self):
        self.sheets = []      # list of np arrays SHEET x SHEET x 4
        self.shelves = []     # per sheet: list of [y, height, x_cursor]
        self.cache = {}

    def _alloc(self, w, h):
        for si, shelves in enumerate(self.shelves):
            for sh in shelves:
                if h <= sh[1] and sh[2] + w <= SHEET:
                    x = sh[2]; sh[2] += w
                    return si, x, sh[0]
            top = sum(s[1] for s in shelves)
            if top + h <= SHEET and w <= SHEET:
                shelves.append([top, h, w])
                return si, 0, top
        self.sheets.append(np.zeros((SHEET, SHEET, 4), np.uint8))
        self.shelves.append([[0, h, w]])
        return len(self.sheets) - 1, 0, 0

    def get(self, mat, variant, w, h, circ, seed):
        iw, ih = int(round(w)), int(round(h))
        assert abs(iw - w) < 1e-6 and abs(ih - h) < 1e-6, f'non-integer face {w}x{h}'
        key = (mat, variant, iw, ih, circ, seed)
        if key not in self.cache:
            tile = paint(mat, variant, iw, ih, circ, seed)
            si, x, y = self._alloc(iw, ih)
            self.sheets[si][y:y + ih, x:x + iw] = tile
            self.cache[key] = (si, x, y, iw, ih)
        return self.cache[key]


def _is_occluded_in_file(box, d, peers):
    """True if face `d` of axis-aligned `box` is 100% covered by another axis-aligned box in the same static file."""
    if box.rot:
        return False
    na, sg = FACE_NORMAL[d]
    p = box.to[na] if sg > 0 else box.frm[na]
    axes = [k for k in range(3) if k != na]
    r0, r1, r2, r3 = box.frm[axes[0]], box.to[axes[0]], box.frm[axes[1]], box.to[axes[1]]
    eps = 1e-4
    for other in peers:
        if other is box or other.rot:
            continue
        if other.frm[na] - eps <= p <= other.to[na] + eps:
            extends_out = (other.to[na] > p + eps) if sg > 0 else (other.frm[na] < p - eps)
            if (extends_out
                    and other.frm[axes[0]] <= r0 + eps and other.to[axes[0]] >= r1 - eps
                    and other.frm[axes[1]] <= r2 + eps and other.to[axes[1]] >= r3 - eps):
                return True
    return False


def resolve_faces(horn):
    """Assign atlas regions to every visible face. Returns atlas + {id(box): {dir: (sheet, uv)}}."""
    atlas = Atlas()
    faces = {}
    static_peers = {}
    for g, _ in horn.groups():
        if g.file.startswith('block'):
            static_peers.setdefault(g.file, []).extend(g.boxes)
    # big faces first for better packing
    reqs = []
    for g, _ in horn.groups():
        peers = static_peers.get(g.file, ()) if g.file.startswith('block') else ()
        for b in g.boxes:
            faces.setdefault(id(b), {})
            for d in DIRS:
                v = face_variant(b, d)
                if v is None:
                    continue
                w, h = face_size(b, d)
                if w <= 0 or h <= 0:
                    continue
                if peers and _is_occluded_in_file(b, d, peers):
                    continue
                reqs.append((h * 100 + w, b, d, v, w, h))
    reqs.sort(key=lambda r: -r[0])
    for _, b, d, v, w, h in reqs:
        if not b.crop_uv and (abs(w - round(w)) > 1e-6 or abs(h - round(h)) > 1e-6):
            raise ValueError(f'{horn.id}:{b.name}.{d} has non-integer size {w}x{h}')
        si, x, y, _, _ = atlas.get(b.mat, v, math.ceil(w), math.ceil(h), circ_dir(b, d), b.seed)
        s = 16 / SHEET
        faces[id(b)][d] = (si, [x * s, y * s, (x + w) * s, (y + h) * s])
    return atlas, faces


def _box_world_faces(box):
    a, y0, z0 = box.frm
    A, y1, z1 = box.to
    raw = {
        'north': ((0, 0, -1), [(A, y1, z0), (a, y1, z0), (a, y0, z0), (A, y0, z0)]),
        'south': ((0, 0, 1), [(a, y1, z1), (A, y1, z1), (A, y0, z1), (a, y0, z1)]),
        'east': ((1, 0, 0), [(A, y1, z1), (A, y1, z0), (A, y0, z0), (A, y0, z1)]),
        'west': ((-1, 0, 0), [(a, y1, z0), (a, y1, z1), (a, y0, z1), (a, y0, z0)]),
        'up': ((0, 1, 0), [(a, y1, z0), (A, y1, z0), (A, y1, z1), (a, y1, z1)]),
        'down': ((0, -1, 0), [(a, y0, z1), (A, y0, z1), (A, y0, z0), (a, y0, z0)]),
    }
    if not box.rot:
        return {d: (np.array(n, float), np.array(pts, float)) for d, (n, pts) in raw.items()}
    ax, ang, org = box.rot
    rad = math.radians(ang)
    c, s = math.cos(rad), math.sin(rad)
    if ax == 'x':
        R = np.array([[1, 0, 0], [0, c, -s], [0, s, c]])
    elif ax == 'y':
        R = np.array([[c, 0, s], [0, 1, 0], [-s, 0, c]])
    else:
        R = np.array([[c, -s, 0], [s, c, 0], [0, 0, 1]])
    org = np.array(org, float)
    return {d: (R @ np.array(n, float), np.array([org + R @ (np.array(p, float) - org) for p in pts]))
            for d, (n, pts) in raw.items()}


def check_zfighting(horn, faces):
    """Raise ValueError if any two visible faces in `horn` are coplanar, same-facing, and overlapping."""
    eps = 1e-4
    items = [(g.name, b, faces[id(b)]) for g, _ in horn.groups() for b in g.boxes]
    wf_cache = {}
    errors = []
    for i in range(len(items)):
        g1, b1, fm1 = items[i]
        for j in range(i + 1, len(items)):
            g2, b2, fm2 = items[j]
            if not b1.rot and not b2.rot:
                for d in DIRS:
                    if d not in fm1 or d not in fm2:
                        continue
                    na, sg = FACE_NORMAL[d]
                    p1 = b1.to[na] if sg > 0 else b1.frm[na]
                    p2 = b2.to[na] if sg > 0 else b2.frm[na]
                    if abs(p1 - p2) >= eps:
                        continue
                    axes = [k for k in range(3) if k != na]
                    ox = min(b1.to[axes[0]], b2.to[axes[0]]) - max(b1.frm[axes[0]], b2.frm[axes[0]])
                    oy = min(b1.to[axes[1]], b2.to[axes[1]]) - max(b1.frm[axes[1]], b2.frm[axes[1]])
                    if ox > eps and oy > eps:
                        errors.append(f'{horn.id}: z-fighting on {d}@{round(p1, 2)} between {g1}.{b1.name} and {g2}.{b2.name}')
            else:
                fc1 = wf_cache.setdefault(i, _box_world_faces(b1))
                fc2 = wf_cache.setdefault(j, _box_world_faces(b2))
                for d1 in fm1:
                    n1, p1 = fc1[d1]
                    for d2 in fm2:
                        n2, p2 = fc2[d2]
                        if np.dot(n1, n2) > 1.0 - 1e-3 and abs(np.dot(p2[0] - p1[0], n1)) < eps:
                            u = p1[1] - p1[0]
                            u = u / np.linalg.norm(u)
                            v = np.cross(n1, u)
                            q1u, q1v = (p1 - p1[0]) @ u, (p1 - p1[0]) @ v
                            q2u, q2v = (p2 - p1[0]) @ u, (p2 - p1[0]) @ v
                            ox = min(q1u.max(), q2u.max()) - max(q1u.min(), q2u.min())
                            oy = min(q1v.max(), q2v.max()) - max(q1v.min(), q2v.min())
                            if ox > eps and oy > eps:
                                errors.append(f'{horn.id}: rotated z-fighting {d1}/{d2} between {g1}.{b1.name} and {g2}.{b2.name}')
    if errors:
        raise ValueError('Z-fighting detected:\n  ' + '\n  '.join(errors))


# ---------------------------------------------------------------- exporters
def tex_names(horn, atlas):
    return ['atlas' if i == 0 else f'atlas_{i + 1}' for i in range(len(atlas.sheets))]


def r3(v):
    return [round(float(x), 4) for x in v]


def java_element(box, fmap, offset=(0, 0, 0), cull=False):
    frm = [box.frm[i] + offset[i] for i in range(3)]
    to = [box.to[i] + offset[i] for i in range(3)]
    el = {'name': box.name, 'from': r3(frm), 'to': r3(to)}
    if box.rot:
        ax, ang, org = box.rot
        el['rotation'] = {'angle': ang, 'axis': ax, 'origin': r3([org[i] + offset[i] for i in range(3)])}
    faces = {}
    for d in DIRS:
        if d not in fmap:
            continue
        si, uv = fmap[d]
        f = {'uv': r3(uv), 'texture': f'#{si}'}
        if cull and not box.rot:
            na, sg = FACE_NORMAL[d]
            edge = to[na] if sg > 0 else frm[na]
            if (sg > 0 and abs(edge - 16) < 1e-6) or (sg < 0 and abs(edge) < 1e-6):
                f['cullface'] = d
        faces[d] = f
    el['faces'] = faces
    return el


def model_json(horn, atlas, elements, display=None, comment=''):
    names = tex_names(horn, atlas)
    tex = {str(i): f'{MODID}:block/{horn.id}/{n}' for i, n in enumerate(names)}
    tex['particle'] = f'{MODID}:block/{horn.id}/particle'
    m = {}
    if comment:
        m['__comment'] = comment
    m['parent'] = 'block/block'
    m['texture_size'] = [SHEET, SHEET]
    m['textures'] = tex
    m['elements'] = elements
    if display:
        m['display'] = display
    return m


def check_elements(elements, where):
    for e in elements:
        for c in e['from'] + e['to']:
            assert -16 <= c <= 32, f'{where}:{e["name"]} coord {c} out of -16..32'
        rot = e.get('rotation')
        if rot:
            assert rot['angle'] in (-45, -22.5, 0, 22.5, 45), f'{where}:{e["name"]} bad angle'
            assert rot['axis'] in 'xyz'
        for f in e['faces'].values():
            assert all(0 <= u <= 16 for u in f['uv']), f'{where}:{e["name"]} uv'


def export_java(horn, atlas, faces):
    out = ASSETS / 'models/block' / horn.id
    out.mkdir(parents=True, exist_ok=True)
    files = {}
    for g, _ in horn.groups():
        files.setdefault(g.file, []).append(g)
    written = []
    for fname, gs in files.items():
        static = fname.startswith('block')
        off = gs[0].file_offset
        els = [java_element(b, faces[id(b)], off, cull=static) for g in gs for b in g.boxes]
        check_elements(els, f'{horn.id}/{fname}')
        if static:
            note = 'Static (baked) parts, facing=north. Generated by blockbench/tools/build_horns.py.'
        else:
            piv = r3([gs[0].pivot[i] + off[i] for i in range(3)])
            note = (f'Moving part "{fname}" (partial model), block space, facing=north. '
                    f'Pivot {piv} px. Generated by blockbench/tools/build_horns.py.')
        m = model_json(horn, atlas, els, comment=note)
        if not static:
            m.pop('parent')
        p = out / f'{fname}.json'
        p.write_text(json.dumps(m, indent=2) + '\n', encoding='utf8')
        written.append(p)
    # item: full assembly in rest pose
    els = [java_element(b, faces[id(b)], horn.item_offset) for g, _ in horn.groups() for b in g.boxes]
    check_elements(els, f'{horn.id}/item')
    m = model_json(horn, atlas, els, display=horn.display,
                   comment='Full assembly (rest pose) for the item. Generated by blockbench/tools/build_horns.py.')
    (out / 'item.json').write_text(json.dumps(m, indent=2) + '\n', encoding='utf8')
    written.append(out / 'item.json')
    item = ASSETS / 'models/item' / f'{horn.id}.json'
    item.parent.mkdir(parents=True, exist_ok=True)
    item_model = {'parent': f'{MODID}:block/{horn.id}/item'}
    if horn.id == 'bulb_horn':
        # The display transforms are tuned by hand in this file.
        item_model['display'] = json.loads(item.read_text(encoding='utf8'))['display']
        grip = [e for e in els if e['name'] in ('throat_clamp', 'bulb_ring', 'spigot')]
        path = out / 'grip.json'
        path.write_text(json.dumps(model_json(horn, atlas, grip), indent=2) + '\n', encoding='utf8')
        written.append(path)
    item.write_text(json.dumps(item_model, indent=2) + '\n', encoding='utf8')
    written.append(item)
    # textures (clean stale extra atlas_*.png if sheet count shrank)
    tdir = ASSETS / 'textures/block' / horn.id
    tdir.mkdir(parents=True, exist_ok=True)
    expected_atlas = {f'{n}.png' for n in tex_names(horn, atlas)}
    for old in tdir.glob('atlas*.png'):
        if old.name not in expected_atlas:
            old.unlink()
    for name, sheet in zip(tex_names(horn, atlas), atlas.sheets):
        Image.fromarray(sheet, 'RGBA').save(tdir / f'{name}.png')
        written.append(tdir / f'{name}.png')
    particle = paint(horn.particle_mat, 'flat', 16, 16, seed=7)
    Image.fromarray(particle, 'RGBA').save(tdir / 'particle.png')
    written.append(tdir / 'particle.png')
    return written


def _uid(*parts):
    return str(uuid.uuid5(uuid.NAMESPACE_URL, 'create_horns/' + '/'.join(parts)))


def export_bbmodel(horn, atlas, faces):
    elements, textures = [], []
    for i, (name, sheet) in enumerate(zip(tex_names(horn, atlas), atlas.sheets)):
        buf = io.BytesIO(); Image.fromarray(sheet, 'RGBA').save(buf, 'PNG')
        textures.append({
            'name': f'{name}.png', 'path': '', 'folder': f'block/{horn.id}', 'namespace': MODID,
            'id': str(i), 'width': SHEET, 'height': SHEET, 'uv_width': 16, 'uv_height': 16,
            'particle': i == 0, 'render_mode': 'default', 'render_sides': 'auto', 'internal': True,
            'saved': True, 'uuid': _uid(horn.id, 'tex', name),
            'source': 'data:image/png;base64,' + base64.b64encode(buf.getvalue()).decode()})

    def node(g):
        ch = []
        for b in g.boxes:
            u = _uid(horn.id, g.name, b.name)
            rot = [0, 0, 0]
            org = [(b.frm[i] + b.to[i]) / 2 for i in range(3)]
            if b.rot:
                rot['xyz'.index(b.rot[0])] = b.rot[1]
                org = list(b.rot[2])
            elements.append({
                'name': b.name, 'box_uv': False, 'rescale': False, 'locked': False, 'render_order': 'default',
                'allow_mirror_modeling': True, 'from': r3(b.frm), 'to': r3(b.to), 'autouv': 0, 'color': 0,
                'rotation': rot, 'origin': r3(org),
                # Blockbench reads all six directions; hidden faces are written with texture null.
                'faces': {d: ({'uv': r3(faces[id(b)][d][1]), 'texture': faces[id(b)][d][0]}
                              if d in faces[id(b)] else {'uv': [0, 0, 0, 0], 'texture': None}) for d in DIRS},
                'type': 'cube', 'uuid': u})
            ch.append(u)
        for loc in g.locators:
            u = _uid(horn.id, g.name, 'loc', loc.name)
            elements.append({'name': loc.name, 'position': r3(loc.pos), 'rotation': [0, 0, 0],
                             'ignore_inherited_scale': False, 'locked': False, 'type': 'locator', 'uuid': u})
            ch.append(u)
        ch += [node(c) for c in g.children]
        return {'name': g.name, 'origin': r3(g.pivot), 'rotation': [0, 0, 0], 'color': 0,
                'uuid': _uid(horn.id, 'group', g.name), 'export': True, 'mirror_uv': False,
                'isOpen': True, 'locked': False, 'visibility': True, 'autouv': 0, 'children': ch}

    outliner = [node(horn.root)]
    bb = {
        'meta': {'format_version': '4.10', 'model_format': 'free', 'box_uv': False},
        'name': horn.id, 'model_identifier': horn.id,
        'visible_box': [1, 1, 0], 'variable_placeholders': '', 'variable_placeholder_buttons': [],
        'timeline_setups': [], 'unhandled_root_fields': {},
        'resolution': {'width': 16, 'height': 16},
        'elements': elements, 'outliner': outliner, 'textures': textures, 'animations': [],
    }
    p = PROJECT / 'blockbench' / f'{horn.id}.bbmodel'
    p.write_text(json.dumps(bb, indent=1), encoding='utf8')
    return p


# ---------------------------------------------------------------- display transforms
def _rot_xyz(deg):
    x, y, z = [math.radians(a) for a in deg]
    cx, sx, cy, sy, cz, sz = math.cos(x), math.sin(x), math.cos(y), math.sin(y), math.cos(z), math.sin(z)
    rx = np.array([[1, 0, 0], [0, cx, -sx], [0, sx, cx]])
    ry = np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]])
    rz = np.array([[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]])
    return rx @ ry @ rz  # JOML rotationXYZ, as used by ItemTransform


def model_bounds(horn):
    pts = []
    for g, _ in horn.groups():
        for b in g.boxes:
            pts += [b.frm, b.to]
    pts = np.array(pts, float) + np.array(horn.item_offset)
    return pts.min(0), pts.max(0)


def centered_display(horn, specs):
    """specs: ctx -> (rotation, scale, extra_translation, fit) ; fit = target projected size (px) or None."""
    lo, hi = model_bounds(horn)
    center = (lo + hi) / 2 - 8
    corners = np.array([[x, y, z] for x in (lo[0], hi[0]) for y in (lo[1], hi[1]) for z in (lo[2], hi[2])]) - 8
    allpts = np.array([[x, y, z] for g, _ in horn.groups() for b in g.boxes
                       for x in (b.frm[0], b.to[0]) for y in (b.frm[1], b.to[1]) for z in (b.frm[2], b.to[2])],
                      float) + np.array(horn.item_offset) - 8
    disp = {}
    for ctx, (rot, scale, extra, fit) in specs.items():
        left = ctx.endswith('lefthand')
        applied = [rot[0], -rot[1], -rot[2]] if left else list(rot)
        R = _rot_xyz(applied)
        if fit:
            proj = allpts @ R.T
            span = max(proj[:, 0].max() - proj[:, 0].min(), proj[:, 1].max() - proj[:, 1].min())
            scale = min(round(fit / span, 3), 4.0)
        # centre the visible (projected) silhouette, keep depth centred on the bounding box
        proj = allpts @ R.T * scale
        mid = (proj.min(0) + proj.max(0)) / 2
        mid[2] = (R @ (center * scale))[2]
        t = -mid + np.array(extra)
        if left:
            t[0] = -t[0]
        t = np.clip(t, -80, 80)
        disp[ctx] = {'rotation': [round(a, 2) for a in rot], 'translation': [round(float(v), 2) for v in t],
                     'scale': [scale] * 3}
    return disp


def build(horn):
    atlas, faces = resolve_faces(horn)
    check_zfighting(horn, faces)
    written = export_java(horn, atlas, faces)
    written.append(export_bbmodel(horn, atlas, faces))
    return atlas, faces, written
