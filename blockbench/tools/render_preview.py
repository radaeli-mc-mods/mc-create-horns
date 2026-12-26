"""Offline QA preview sheets for the pilot horns (orthographic, no perspective, simple MC-like face shading).

Not a Blockbench screenshot and not in-game evidence: it rasterizes the same cubes/UVs/textures the build
writes, applies the documented pivots with right-handed rotations (JOML convention, as the Java renderer
will) and lays out labelled cells.

Usage: python blockbench/tools/render_preview.py [horn_id ...]
Output: docs/models/previews/<id>.png
"""
import math
import sys

import numpy as np
from PIL import Image, ImageDraw, ImageFont

from build_horns import HORNS, TWO_BLOCK_HORNS, HANDHELD_HORNS, UPRIGHT_HORNS
from horn_kit import PROJECT, SHEET, resolve_faces, _rot_xyz

CELL, SS = 300, 2
OUT = PROJECT / 'docs/models/previews'

VIEWS = {
    '3/4 front-left': (-0.62, 0.5, -0.78),
    '3/4 front-right': (0.62, 0.5, -0.78),
    'front (north)': (0, 0.0, -1),
    'side (east)': (1, 0.0, 0),
    '3/4 back': (0.55, 0.45, 0.85),
    'top': (0, 1, -0.25),
}


def norm(v):
    v = np.asarray(v, float)
    return v / np.linalg.norm(v)


def axis_rot(axis, deg):
    a = math.radians(deg)
    c, s = math.cos(a), math.sin(a)
    if axis == 'x':
        return np.array([[1, 0, 0], [0, c, -s], [0, s, c]])
    if axis == 'y':
        return np.array([[c, 0, s], [0, 1, 0], [-s, 0, c]])
    return np.array([[c, -s, 0], [s, c, 0], [0, 0, 1]])


def affine(R=np.eye(3), t=(0, 0, 0)):
    m = np.eye(4); m[:3, :3] = R; m[:3, 3] = t
    return m


def local_matrix(pivot, ops):
    """ops applied in order around the pivot: ('rot', axis, deg) | ('move', (dx,dy,dz)) | ('scale', (sx,sy,sz))."""
    p = np.array(pivot, float)
    m = np.eye(4)
    for op in ops:
        if op[0] == 'rot':
            m = affine(axis_rot(op[1], op[2])) @ m
        elif op[0] == 'scale':
            m = affine(np.diag(op[1])) @ m
        elif op[0] == 'move':
            m = affine(t=op[1]) @ m
    return affine(t=p) @ m @ affine(t=-p)


def face_corners(f, t):
    a, b, d = f; A, B, D = t
    return {
        'north': ((0, 0, -1), [(A, B, d), (a, B, d), (a, b, d), (A, b, d)]),
        'south': ((0, 0, 1), [(a, B, D), (A, B, D), (A, b, D), (a, b, D)]),
        'east': ((1, 0, 0), [(A, B, D), (A, B, d), (A, b, d), (A, b, D)]),
        'west': ((-1, 0, 0), [(a, B, d), (a, B, D), (a, b, D), (a, b, d)]),
        'up': ((0, 1, 0), [(a, B, d), (A, B, d), (A, B, D), (a, B, D)]),
        'down': ((0, -1, 0), [(a, b, D), (A, b, D), (A, b, d), (a, b, d)]),
    }


def world_quads(horn, faces, pose):
    """Yield (normal, 4 world corners, sheet index, uv rect) for every face."""
    mats = {}
    for g, parent in horn.groups():
        pm = mats[parent.name] if parent else np.eye(4)
        mats[g.name] = pm @ local_matrix(g.pivot, pose.get(g.name, []))
        M = mats[g.name]
        for b in g.boxes:
            E = np.eye(4)
            if b.rot:
                ax, ang, org = b.rot
                E = affine(t=org) @ affine(axis_rot(ax, ang)) @ affine(t=-np.array(org))
            W = M @ E
            for d, (n, pts) in face_corners(b.frm, b.to).items():
                if d not in faces[id(b)]:
                    continue
                si, uv = faces[id(b)][d]
                P = np.array([W @ np.array([*p, 1.0]) for p in pts])[:, :3]
                N = W[:3, :3] @ np.array(n, float)
                yield norm(N), P, si, uv
    return


def emitters(horn, pose):
    mats, out = {}, []
    for g, parent in horn.groups():
        pm = mats[parent.name] if parent else np.eye(4)
        mats[g.name] = pm @ local_matrix(g.pivot, pose.get(g.name, []))
        for loc in g.locators:
            out.append((mats[g.name] @ np.array([*loc.pos, 1.0]))[:3])
    return out


def shade(n):
    # Minecraft block shading: up 1.0, down 0.5, north/south 0.8, east/west 0.6
    return n[0] ** 2 * 0.6 + n[2] ** 2 * 0.8 + (n[1] ** 2) * (1.0 if n[1] > 0 else 0.5)


class Canvas:
    def __init__(self, w, h):
        self.W, self.H = w * SS, h * SS
        self.px = np.zeros((self.H, self.W, 3), np.float32)
        yy, xx = np.mgrid[0:self.H, 0:self.W]
        chk = ((xx // (20 * SS) + yy // (20 * SS)) % 2).astype(np.float32)
        self.px[:] = np.stack([38 + 4 * chk, 42 + 4 * chk, 50 + 4 * chk], -1)
        self.depth = np.full((self.H, self.W), -np.inf)

    def tri(self, p, q, r, tex, lit):
        xs = [p[0], q[0], r[0]]; ys = [p[1], q[1], r[1]]
        x0, x1 = max(0, int(math.floor(min(xs)))), min(self.W - 1, int(math.ceil(max(xs))))
        y0, y1 = max(0, int(math.floor(min(ys)))), min(self.H - 1, int(math.ceil(max(ys))))
        if x0 > x1 or y0 > y1:
            return
        den = (q[1] - r[1]) * (p[0] - r[0]) + (r[0] - q[0]) * (p[1] - r[1])
        if abs(den) < 1e-9:
            return
        yy, xx = np.mgrid[y0:y1 + 1, x0:x1 + 1] + 0.5
        s = ((q[1] - r[1]) * (xx - r[0]) + (r[0] - q[0]) * (yy - r[1])) / den
        t = ((r[1] - p[1]) * (xx - r[0]) + (p[0] - r[0]) * (yy - r[1])) / den
        c = 1 - s - t
        inside = (s >= -1e-6) & (t >= -1e-6) & (c >= -1e-6)
        z = s * p[2] + t * q[2] + c * r[2]
        u = s * p[3] + t * q[3] + c * r[3]
        v = s * p[4] + t * q[4] + c * r[4]
        th, tw = tex.shape[:2]
        tu = np.clip(np.floor(u).astype(int), 0, tw - 1)
        tv = np.clip(np.floor(v).astype(int), 0, th - 1)
        col = tex[tv, tu]
        dsub = self.depth[y0:y1 + 1, x0:x1 + 1]
        m = inside & (z > dsub + 1e-4) & (col[..., 3] > 127)
        dsub[m] = z[m]
        self.px[y0:y1 + 1, x0:x1 + 1][m] = col[..., :3][m] * lit

    def line(self, a, b, color, width=1):
        n = int(max(abs(b[0] - a[0]), abs(b[1] - a[1]))) + 1
        for i in range(n + 1):
            x = a[0] + (b[0] - a[0]) * i / n; y = a[1] + (b[1] - a[1]) * i / n
            xi, yi = int(x), int(y)
            for dx in range(-width + 1, width):
                for dy in range(-width + 1, width):
                    if 0 <= xi + dx < self.W and 0 <= yi + dy < self.H and self.depth[yi + dy, xi + dx] == -np.inf:
                        self.px[yi + dy, xi + dx] = color

    def dot(self, p, color, r=3):
        xi, yi = int(p[0]), int(p[1])
        for dx in range(-r, r + 1):
            for dy in range(-r, r + 1):
                if dx * dx + dy * dy <= r * r and 0 <= xi + dx < self.W and 0 <= yi + dy < self.H:
                    self.px[yi + dy, xi + dx] = color

    def image(self):
        img = Image.fromarray(np.clip(self.px, 0, 255).astype(np.uint8), 'RGB')
        return img.resize((self.W // SS, self.H // SS), Image.LANCZOS)


def basis(cam):
    cam = norm(cam)
    right = norm(np.cross([0, 1, 0], cam))
    up = np.cross(cam, right)
    return cam, right, up


def render(horn, faces, sheets, pose, cam, center, scale, blocks, transform=None, frame=None, show_emitters=True):
    cv = Canvas(CELL, CELL)
    cam, right, up = basis(cam)
    k = scale * SS

    def proj(p):
        q = np.asarray(p, float) - center
        return (cv.W / 2 + q @ right * k, cv.H / 2 - q @ up * k, q @ cam)

    for n, P, si, uv in world_quads(horn, faces, pose):
        if transform is not None:
            P = np.array([transform(p) for p in P])
        if transform is not None:
            e1, e2 = P[1] - P[0], P[3] - P[0]
            n = norm(np.cross(e2, e1)) if np.linalg.norm(np.cross(e2, e1)) > 1e-9 else n
        if n @ cam <= 1e-6:
            continue
        tex = sheets[si]
        u0, v0, u1, v1 = [c * SHEET / 16 for c in uv]
        base = [(u0, v0), (u1, v0), (u1, v1), (u0, v1)]
        pts = [(*proj(P[i])[:2], proj(P[i])[2], *base[i]) for i in range(4)]
        lit = 0.25 + 0.75 * shade(n) if transform is None else 0.35 + 0.65 * shade(n)
        cv.tri(pts[0], pts[1], pts[2], tex, lit)
        cv.tri(pts[0], pts[2], pts[3], tex, lit)
    # block-space reference wireframe (drawn only where no geometry covers it)
    for lo, hi in blocks:
        cs = [(x, y, z) for x in (lo[0], hi[0]) for y in (lo[1], hi[1]) for z in (lo[2], hi[2])]
        for i in range(8):
            for j in range(i + 1, 8):
                if sum(cs[i][a] != cs[j][a] for a in range(3)) == 1:
                    cv.line(proj(cs[i]), proj(cs[j]), (88, 96, 110))
    if frame is not None:
        for a, b in frame:
            cv.line(proj(a), proj(b), (130, 120, 90), 2)
    if show_emitters and transform is None:
        for e in emitters(horn, pose):
            cv.dot(proj(e), (90, 230, 255), 3)
    return cv.image()


def display_transform(disp):
    rot, tr, sc = disp['rotation'], np.array(disp['translation'], float), np.array(disp['scale'], float)
    R = _rot_xyz(rot)
    return lambda p, vec=False: tr + R @ ((np.asarray(p, float) - 8) * sc)


def stand_up(p, vec=False):
    """Rig space to block space for facing=up, as HornPartials.facing does."""
    x, y, z = np.asarray(p, float)
    return np.array([x, -z if vec else 16 - z, y])


def sheet(horn_id):
    horn = HORNS[horn_id]()
    atlas, faces = resolve_faces(horn)
    sheets = [s.astype(np.float32) for s in atlas.sheets]
    poses = POSES[horn_id]
    is_t4 = horn_id in TWO_BLOCK_HORNS
    blocks = [((0, 0, 0), (16, 16, 16))] + ([((0, 0, -16), (16, 16, 0))] if is_t4 else [])
    from horn_kit import model_bounds
    lo, hi = model_bounds(horn)
    center = (lo + hi) / 2
    # fit: largest projected half-extent of the model over all views at rest
    pts = np.array([[x, y, z] for x in (lo[0], hi[0]) for y in (lo[1], hi[1]) for z in (lo[2], hi[2])], float)
    ext = 0
    for v in VIEWS.values():
        c, r, u = basis(v)
        q = pts - center
        ext = max(ext, np.abs(q @ r).max(), np.abs(q @ u).max())
    ext = max(ext * 1.12, 7.0)
    scale = CELL * 0.44 / ext

    stand = stand_up if horn_id in UPRIGHT_HORNS else None
    if stand:
        center = stand(center)
    cells = [(f'rest - {name}', render(horn, faces, sheets, {}, v, center, scale, blocks, transform=stand))
             for name, v in VIEWS.items()]
    for name, pose, view in poses:
        cells.append((name, render(horn, faces, sheets, pose, VIEWS[view], center, scale, blocks, transform=stand)))
    # item GUI preview (display.gui applied, viewed like the inventory slot)
    gui = horn.display['gui']
    slot = [((-8, -8, 0), (8, -8, 0)), ((8, -8, 0), (8, 8, 0)), ((8, 8, 0), (-8, 8, 0)), ((-8, 8, 0), (-8, -8, 0))]
    cells.append(('item GUI (display.gui, 16px slot)',
                  render(horn, faces, sheets, {}, (0, 0, 1), np.zeros(3), CELL * 0.38 / 8, [],
                         transform=display_transform(gui), frame=slot)))
    if 'firstperson_righthand' in horn.display and horn_id in HANDHELD_HORNS:
        fp = horn.display['firstperson_righthand']
        if horn_id == 'bike_bell':
            # Neutral item JSON: the carrying pose comes from BikeBellPose.transform.
            fp = {'rotation': [0, -155, 0], 'translation': [0, 0, 0], 'scale': [.68] * 3}
            wrist = _rot_xyz([90, 0, 0])
            hand_transform = display_transform(fp)
            def first_person(p, vec=False):
                return hand_transform(wrist @ (np.asarray(p) - [8, 8, 16]) + [8, 4, 8], vec)
        else:
            first_person = display_transform(fp)
        cells.append(('item 1st-person R (orientation only)',
                      render(horn, faces, sheets, {}, (0, 0, 1), np.zeros(3), CELL * 0.38 / 8, [],
                             transform=first_person, frame=slot)))

    cols = 4
    rows = math.ceil(len(cells) / cols)
    head, title_h = 26, 40
    out = Image.new('RGB', (cols * CELL, title_h + rows * (CELL + head)), (30, 34, 41))
    dr = ImageDraw.Draw(out)
    try:
        font = ImageFont.truetype('arial.ttf', 15); big = ImageFont.truetype('arialbd.ttf', 19)
    except OSError:
        font = big = ImageFont.load_default()
    dr.text((10, 9), f'{horn_id}  -  offline QA preview (orthographic, no perspective; not in-game evidence).'
                     + ('  Placed on the floor (facing=up).' if stand else
                        '  Facing north: mouth -> -Z.  Cyan dots = emitter points.'), fill=(225, 220, 205), font=big)
    for i, (label, img) in enumerate(cells):
        x, y = (i % cols) * CELL, title_h + (i // cols) * (CELL + head)
        out.paste(img, (x, y + head))
        dr.text((x + 8, y + 5), label, fill=(214, 207, 190), font=font)
    OUT.mkdir(parents=True, exist_ok=True)
    p = OUT / f'{horn_id}.png'
    out.save(p)
    print('saved', p)


# poses: (label, {group: ops}, view)
POSES = {
    'bike_bell': [
        ('lever -45 deg (pressed)', {'lever': [('rot', 'z', -45)]}, '3/4 front-right'),
        ('dome ring peak (scale 1.04 + wobble)', {'dome': [('scale', (1.04, 1.04, 1)), ('rot', 'x', 1.5)],
                                                 'lever': [('rot', 'z', -20)]}, '3/4 front-left'),
    ],
    'klaxon_horn': [
        ('rotor 22.5 deg + cone pulse', {'rotor': [('rot', 'z', 22.5)], 'cone': [('scale', (1.03, 1.03, 1.06))]},
         'side (east)'),
        ('rotor 45 deg + cone wobble', {'rotor': [('rot', 'z', 45)], 'cone': [('rot', 'y', 2)]}, '3/4 front-right'),
    ],
    'truck_airhorn': [
        ('caps open +75 deg', {'cap_left': [('rot', 'x', 75)], 'cap_right': [('rot', 'x', 75)]}, '3/4 front-left'),
        ('caps overshoot +88 / flutter', {'cap_left': [('rot', 'x', 88)], 'cap_right': [('rot', 'x', 70)],
                                          'horn_left': [('move', (0, 0.15, 0))]}, 'side (east)'),
    ],
    'ship_foghorn': [
        ('piston recoiled +2 px Z', {'piston': [('move', (0, 0, 2))], 'bell': [('move', (0, 0, 0.5))]}, 'side (east)'),
        ('loop wobble (bell rot X 0.6)', {'bell': [('rot', 'x', 0.6), ('scale', (1.02, 1.02, 1.0))]},
         '3/4 front-right'),
    ],
    'bulb_horn': [
        ('bulb squeezed (-35% Y, +20% XZ)', {'bulb': [('scale', (1.20, 0.65, 1.20))],
                                             'horn': [('scale', (1.10, 1.10, 1.04))]}, '3/4 front-left'),
        ('bulb rebound stretch', {'bulb': [('scale', (0.94, 1.08, 0.94))]}, 'side (east)'),
    ],
    'scooter_beep': [
        ('attack push -0.4 px Z', {'disc': [('move', (0, 0, -0.4))],
                                   'grille': [('move', (0, 0, -0.12)), ('scale', (1.03, 1.03, 1))]}, 'side (east)'),
        ('grille buzz peak', {'disc': [('move', (0, 0, -0.2))],
                              'grille': [('scale', (1.03, 1.03, 1.0))]}, '3/4 front-right'),
    ],
    'car_dual_horn': [
        ('Y-bracket splay +-2 deg', {'shell_low': [('rot', 'y', 2.0)], 'shell_high': [('rot', 'y', -2.0)]}, 'top'),
        ('out-of-phase wobble', {'shell_low': [('rot', 'y', 2.0), ('rot', 'x', 1.2)],
                                 'shell_high': [('rot', 'y', -2.0), ('rot', 'x', -0.7)]}, '3/4 front-left'),
    ],
    'brass_bugle': [
        ('valve +35 deg + loop wave', {'valve': [('rot', 'x', 35)], 'loop': [('scale', (1.03, 1.03, 1.03))]},
         '3/4 front-right'),
        ('mouth wave peak', {'valve': [('rot', 'x', 35)], 'bell': [('scale', (1.045, 1.045, 1.04))]}, 'side (east)'),
    ],
    'diesel_train_horn': [
        ('recoil +1.5 px Z', {'manifold': [('move', (0, 0, 1.5))]}, 'side (east)'),
        ('chimes vibrating', {'manifold': [('move', (0, 0, 0.6))],
                              'chime_1': [('rot', 'x', 0.8)], 'chime_3': [('rot', 'y', -0.8)],
                              'chime_4': [('rot', 'x', -0.7)]}, '3/4 front-left'),
    ],
    'steam_chime_whistle': [
        ('valve pulled -32 deg + spring stretch', {'valve_arm': [('rot', 'x', -32)],
                                                   'valve_spring': [('scale', (1, 1.35, 1))],
                                                   'chimes': [('move', (0, 0, -0.25))]}, 'side (east)'),
        ('loop steam resonance', {'valve_arm': [('rot', 'x', -30)], 'valve_spring': [('scale', (1, 1.32, 1))],
                                  'chimes': [('scale', (1.03, 1.03, 1.0))]}, '3/4 front-right'),
    ],
    'airship_tyfon': [
        ('needle in red zone (-175 deg)', {'needle': [('rot', 'x', -175)],
                                           'bell_left': [('move', (0, 0, 0.4))]}, 'side (east)'),
        ('release bleed valve pop', {'needle': [('rot', 'x', -90)],
                                     'valve': [('move', (-1.2, 0, 0))],
                                     'bell_right': [('scale', (1.025, 1.025, 1))]}, '3/4 front-left'),
    ],
    'submarine_klaxon': [
        ('louvers open +50 deg + lamp 45', {'lamp': [('rot', 'y', 45)],
                                            'louver_top': [('rot', 'x', 50)],
                                            'louver_mid': [('rot', 'x', 50)],
                                            'louver_bot': [('rot', 'x', 50)]}, '3/4 front-right'),
        ('dive pulse side view', {'lamp': [('rot', 'y', 135)],
                                  'louver_top': [('rot', 'x', 50)],
                                  'louver_mid': [('rot', 'x', 50)],
                                  'louver_bot': [('rot', 'x', 50)]}, 'side (east)'),
    ],
    'jericho_siren': [
        ('propeller 45 deg', {'propeller': [('rot', 'z', -45)]}, '3/4 front-right'),
        ('propeller 90 deg', {'propeller': [('rot', 'z', -90)]}, 'front (north)'),
    ],
    'ocean_liner_whistle': [
        ('grip pulled -20 deg', {'lever': [('rot', 'x', -20)]}, 'side (east)'),
        ('grip pulled, bells lifted', {'lever': [('rot', 'x', -20)], **{f'bell_{b}': [('move', (0, 0, -0.25))] for b in
                                       ('low', 'mid', 'high')}}, '3/4 front-left'),
    ],
    'british_whistle': [
        ('grip pulled 24 deg', {'lever': [('rot', 'x', 24)]}, 'side (east)'),
        ('grip pulled, bells lifted', {'lever': [('rot', 'x', 24)], **{f'bell_{b}': [('move', (0, 0, -0.25))] for b in
                                       ('low', 'high')}}, '3/4 front-left'),
    ],
}

if __name__ == '__main__':
    for hid in sys.argv[1:] or list(HORNS):
        sheet(hid)
