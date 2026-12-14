"""Offline motion check: frame sheets of each pilot horn's animation (attack / peak / loop / release).

Re-implements the Java animation primitives and animators of
src/main/java/com/radaeli/create_horns/client/anim/ (SpringDamper, HarmonicJitter, EnvelopeProgress and the four
*Animator classes) with the same constants and the same tick/partial-tick timeline, drives them with the client
voice's phase/envelope sequence (HornVoice.envelope) and renders the poses with render_preview's rasterizer.
Keep the TUNING blocks below in step with the Java constants.

Not in-game evidence: orthographic offline raster, seeds = 0 (the game desynchronises jitter per horn).

Usage: python blockbench/tools/render_anim.py [horn_id ...]
Output: docs/models/previews/<id>_anim.png
"""
import math
import sys

import numpy as np
from PIL import Image, ImageDraw, ImageFont

from build_horns import HORNS
from horn_kit import resolve_faces, model_bounds
from render_preview import CELL, OUT, VIEWS, basis, render

TICK = 0.05
SUBSTEPS = 8
FPS = 60

# clip timings: registry/HornDefinitions.java
TIMING = {
    'bike_bell': dict(mode='oneshot', oneshot=36),
    'klaxon_horn': dict(mode='three', start=10, end=17),
    'truck_airhorn': dict(mode='three', start=9, end=21),
    'ship_foghorn': dict(mode='three', start=18, end=34),
}
SUSTAIN_TICKS = 30


# ---------------------------------------------------------------- primitives (SpringDamper / HarmonicJitter)

class Spring:
    def __init__(self, omega, zeta):
        self.omega, self.zeta = omega, zeta
        self.target = self.pos = self.prev = self.vel = 0.0
        self.floor, self.ceiling, self.rest = -math.inf, math.inf, 0.3

    def tune(self, omega, zeta):
        self.omega, self.zeta = omega, zeta
        return self

    def set_target(self, t):
        self.target = t
        return self

    def kick_to_peak(self, peak):
        w, z = self.omega, self.zeta
        if z >= 0.999:
            per = 1 / (w * math.e)
        else:
            wd = w * math.sqrt(1 - z * z)
            tp = math.atan2(math.sqrt(1 - z * z), z) / wd
            per = math.exp(-z * w * tp) * math.sin(wd * tp) / wd
        self.vel += peak / per

    @staticmethod
    def _resting(bounce, press, dt):
        return 0.0 if bounce < max(0.0, press) * dt * 2 else bounce

    def tick(self):
        self.prev = self.pos
        dt = TICK / SUBSTEPS
        k, c = self.omega ** 2, 2 * self.zeta * self.omega
        for _ in range(SUBSTEPS):
            self.vel += (-k * (self.pos - self.target) - c * self.vel) * dt
            self.pos += self.vel * dt
            if self.pos < self.floor:
                self.pos = self.floor
                if self.vel < 0:
                    self.vel = self._resting(-self.vel * self.rest, k * (self.floor - self.target), dt)
            elif self.pos > self.ceiling:
                self.pos = self.ceiling
                if self.vel > 0:
                    self.vel = -self._resting(self.vel * self.rest, k * (self.target - self.ceiling), dt)

    def value(self, pt):
        return self.prev + (self.pos - self.prev) * pt


def jitter(terms, t, seed=0.0):
    return sum(a * math.sin(2 * math.pi * f * t + p + seed * (i + 1)) for i, (a, f, p) in enumerate(terms))


def decay(s, tau):
    return 0.0 if s < 0 else math.exp(-s / tau)


def clamp01(v):
    return max(0.0, min(1.0, v))


class Env:
    """EnvelopeProgress snapshot."""
    def __init__(self, phase, start, envelope, seconds):
        self.phase, self.start, self.envelope, self.seconds = phase, start, envelope, seconds

    def sounding(self):
        return self.phase in ('ATTACK', 'SUSTAIN', 'ONESHOT')


def motion():
    return dict(move=[0.0, 0.0, 0.0], rot=[0.0, 0.0, 0.0], scale=[1.0, 1.0, 1.0])


def ops(m):
    return [('scale', tuple(m['scale'])), ('rot', 'x', m['rot'][0]), ('rot', 'y', m['rot'][1]),
            ('rot', 'z', m['rot'][2]), ('move', tuple(m['move']))]


class Animator:
    parts = []

    def __init__(self):
        self.last_phase, self.last_start = 'IDLE', None

    def tick(self, e):
        if e.phase != self.last_phase or (e.phase != 'IDLE' and e.start != self.last_start):
            prev = self.last_phase
            self.last_phase, self.last_start = e.phase, e.start
            self.on_phase(prev, e.phase, e)
        self.on_tick(e)

    def pose(self, e, pt):
        ms = {p: motion() for p in self.parts}
        self.animate(e, pt, ms)
        return {p: ops(m) for p, m in ms.items()}


# ---------------------------------------------------------------- animators (TUNING = Java constants)

class BikeBell(Animator):
    parts = ['dome', 'lever']
    # TUNING: BikeBellAnimator
    PRESSED, PRESS_W, PRESS_Z, RET_W, RET_Z, HOLD, STRIKE = -45, 70, 0.9, 26, 0.54, 2, 2
    TAU, HZ, SCALE, WOB = 0.45, 15, 0.04, 1.5

    def __init__(self):
        super().__init__()
        self.lever = Spring(self.RET_W, self.RET_Z)
        self.ring, self.pressing = -1, False

    def on_phase(self, prev, to, e):
        if to in ('ONESHOT', 'ATTACK'):
            self.ring, self.pressing = 0, True
            self.lever.tune(self.PRESS_W, self.PRESS_Z).set_target(self.PRESSED)

    def on_tick(self, e):
        if self.ring >= 0:
            if self.pressing and self.ring >= self.HOLD:
                self.pressing = False
                self.lever.tune(self.RET_W, self.RET_Z).set_target(0)
            self.ring += 1
        self.lever.tick()

    def animate(self, e, pt, m):
        m['lever']['rot'][2] = self.lever.value(pt)
        if self.ring >= 0:
            s = (self.ring - 1 + pt - self.STRIKE) * TICK
            d = decay(s, self.TAU)
            if d > 0.002:
                sc = 1 + self.SCALE * 0.5 * d * (1 - math.cos(2 * math.pi * self.HZ * s))
                m['dome']['scale'][0] = m['dome']['scale'][1] = sc
                m['dome']['rot'][0] = self.WOB * d * jitter([(1, 13, 0)], s)
                m['dome']['rot'][1] = self.WOB * d * jitter([(1, 17, 1.1)], s)

    def channels(self, pose):
        return {'lever rotZ (deg)': pose['lever'][3][2], 'dome scale X/Y x100-100': (pose['dome'][0][1][0] - 1) * 100,
                'dome rotX (deg)': pose['dome'][1][2]}


class Klaxon(Animator):
    parts = ['rotor', 'cone']
    # TUNING: KlaxonAnimator
    MAXDPS, HZ, PZ, PXY, WOB, POP_W, POP_Z, POP = 720, 9, 0.06, 0.03, 1, 30, 0.3, 0.05

    def __init__(self):
        super().__init__()
        self.pop = Spring(self.POP_W, self.POP_Z)
        self.angle = self.prev_angle = self.speed = 0.0

    def on_phase(self, prev, to, e):
        if to in ('ATTACK', 'ONESHOT'):
            self.pop.kick_to_peak(self.POP)

    def on_tick(self, e):
        self.speed = e.envelope
        self.prev_angle = self.angle
        self.angle += self.MAXDPS * TICK * self.speed
        if self.angle >= 360:
            self.angle -= 360
            self.prev_angle -= 360
        self.pop.tick()

    def animate(self, e, pt, m):
        m['rotor']['rot'][2] = -(self.prev_angle + (self.angle - self.prev_angle) * pt)
        a, p = e.envelope, self.pop.value(pt)
        if a > 0.001 or abs(p) > 0.0005:
            t = e.seconds
            w = 2 * math.pi * self.HZ * t
            m['cone']['scale'][2] = 1 + self.PZ * 0.5 * a * (1 + math.sin(w)) + p
            xy = 1 + self.PXY * 0.5 * a * (1 + math.sin(w + 0.6)) + p * 0.5
            m['cone']['scale'][0] = m['cone']['scale'][1] = xy
            m['cone']['rot'][0] = self.WOB * a * jitter([(1, 6.3, 0)], t)
            m['cone']['rot'][1] = self.WOB * a * jitter([(1, 7.7, 2)], t)

    def channels(self, pose):
        return {'rotor speed (x100 %)': self.speed * 100, 'cone scale Z x100-100': (pose['cone'][0][1][2] - 1) * 100,
                'cone rotX x10 (deg)': pose['cone'][1][2] * 10}


class Truck(Animator):
    parts = ['horn_left', 'cap_left', 'horn_right', 'cap_right']
    # TUNING: TruckAirhornAnimator
    OPEN, OW, OZ = 75, 30, 0.49
    CT, CW, CZ, BOUNCE = -30, 10, 0.15, 0.35
    RDELAY, FLUT, RW, RZ, RPX, JPX, JDEG = 2, 4, 28, 0.35, 0.35, 0.15, 0.6
    FL = [(0.65, 11, 0), (0.35, 17.5, 0.7)]
    FR = [(0.6, 12.3, 1.9), (0.4, 19.1, 0.3)]
    JL = [[(1, 7, 0)], [(1, 9.1, 0.5)], [(1, 6.2, 1)], [(1, 8.4, 2.1)]]
    JR = [[(1, 11, 0.3)], [(1, 13.5, 1.4)], [(1, 10.2, 2.6)], [(1, 12.7, 0.9)]]

    def __init__(self):
        super().__init__()
        self.cl, self.cr = Spring(self.OW, self.OZ), Spring(self.OW, self.OZ)
        for c in (self.cl, self.cr):
            c.floor, c.rest = 0.0, self.BOUNCE
        self.rl, self.rr = Spring(self.RW, self.RZ), Spring(self.RW, self.RZ)
        self.open, self.pending, self.env = False, -1, 0.0

    def set_cap(self, c, open_):
        if open_:
            c.tune(self.OW, self.OZ).set_target(self.OPEN)
        else:
            c.tune(self.CW, self.CZ).set_target(self.CT)

    def on_phase(self, prev, to, e):
        now = e.sounding()
        if now and not self.open:
            self.set_cap(self.cl, True)
            if to != 'SUSTAIN':
                self.rl.kick_to_peak(self.RPX)
                self.rr.kick_to_peak(self.RPX * 0.85)
        elif not now and self.open:
            self.set_cap(self.cl, False)
        if now != self.open:
            self.pending = self.RDELAY
        self.open = now

    def on_tick(self, e):
        if self.pending >= 0:
            if self.pending == 0:
                self.set_cap(self.cr, self.open)
            self.pending -= 1
        self.env = e.envelope
        for s in (self.cl, self.cr, self.rl, self.rr):
            s.tick()

    def animate(self, e, pt, m):
        t, a = e.seconds, e.envelope
        cl, cr = self.cl.value(pt), self.cr.value(pt)
        m['cap_left']['rot'][0] = cl + self.FLUT * a * clamp01(cl / self.OPEN) * jitter(self.FL, t)
        m['cap_right']['rot'][0] = cr + self.FLUT * a * clamp01(cr / self.OPEN) * jitter(self.FR, t)
        for name, j in (('horn_left', self.JL), ('horn_right', self.JR)):
            if a > 0.001:
                m[name]['move'][0] = self.JPX * a * jitter(j[0], t)
                m[name]['move'][1] = self.JPX * a * jitter(j[1], t)
                m[name]['rot'][0] = self.JDEG * a * jitter(j[2], t)
                m[name]['rot'][1] = self.JDEG * a * jitter(j[3], t)
        m['horn_left']['move'][2] += self.rl.value(pt)
        m['horn_right']['move'][2] += self.rr.value(pt)

    def channels(self, pose):
        return {'cap_left rotX (deg)': pose['cap_left'][1][2], 'cap_right rotX (deg)': pose['cap_right'][1][2],
                'horn_left moveZ x100 (px)': pose['horn_left'][4][1][2] * 100}


class Foghorn(Animator):
    parts = ['bell', 'piston']
    # TUNING: ShipFoghornAnimator
    PX, SW, SZ, STOP, RW, RZ, THROB, THZ = 2, 55, 0.7, 0.25, 9, 0.8, 0.06, 5
    JW, JZ, JPX, RJPX, WOB, BREATH, BHZ = 32, 0.28, 0.5, -0.2, 0.6, 0.02, 5
    WX = [(0.65, 4.3, 0), (0.35, 5.9, 1.3)]
    WY = [(0.6, 4.9, 0.4), (0.4, 5.3, 2.2)]

    def __init__(self):
        super().__init__()
        self.piston = Spring(self.RW, self.RZ)
        self.piston.ceiling, self.piston.rest = self.PX, self.STOP
        self.jolt = Spring(self.JW, self.JZ)
        self.press, self.env = False, 0.0

    def on_phase(self, prev, to, e):
        now = e.sounding()
        if now and not self.press:
            self.piston.tune(self.SW, self.SZ).set_target(self.PX)
            if to != 'SUSTAIN':
                self.jolt.kick_to_peak(self.JPX)
        elif not now and self.press:
            self.piston.tune(self.RW, self.RZ).set_target(0)
            self.jolt.kick_to_peak(self.RJPX)
        self.press = now

    def on_tick(self, e):
        self.env = e.envelope
        self.piston.tick()
        self.jolt.tick()

    def animate(self, e, pt, m):
        t, a = e.seconds, e.envelope
        m['piston']['move'][2] = self.piston.value(pt) - self.THROB * a * 0.5 * (1 + math.sin(2 * math.pi * self.THZ * t))
        m['bell']['move'][2] = self.jolt.value(pt)
        if a > 0.001:
            m['bell']['rot'][0] = self.WOB * a * jitter(self.WX, t)
            m['bell']['rot'][1] = self.WOB * a * jitter(self.WY, t)
            s = 1 + self.BREATH * 0.5 * a * (1 + math.sin(2 * math.pi * self.BHZ * t))
            m['bell']['scale'][0] = m['bell']['scale'][1] = s

    def channels(self, pose):
        return {'piston moveZ (px)': pose['piston'][4][1][2], 'bell jolt moveZ x4 (px)': pose['bell'][4][1][2] * 4,
                'bell rotX x4 (deg)': pose['bell'][1][2] * 4}


ANIMATORS = {'bike_bell': BikeBell, 'klaxon_horn': Klaxon, 'truck_airhorn': Truck, 'ship_foghorn': Foghorn}


# ---------------------------------------------------------------- voice timeline (HornVoice phases + envelope)

def timeline(hid):
    """Per tick: (phase, phaseStart, envelope) exactly as HornVoice writes HornClientState."""
    tm = TIMING[hid]
    seq = []
    if tm['mode'] == 'oneshot':
        seq = [('IDLE', 5), ('ONESHOT', tm['oneshot']), ('IDLE', 40)]
    else:
        seq = [('IDLE', 5), ('ATTACK', tm['start']), ('SUSTAIN', SUSTAIN_TICKS), ('RELEASE', tm['end']), ('IDLE', 40)]
    out, g = [], 0
    for phase, n in seq:
        start = g
        for i in range(n):
            out.append((phase, start, envelope(tm, phase, i)))
            g += 1
    return out


def envelope(tm, phase, t):
    ease_out = lambda x: 1 - (1 - clamp01(x)) ** 2
    ease_in = lambda x: clamp01(x) ** 2
    if phase == 'ATTACK':
        return ease_out(t / max(1, tm['start']))
    if phase == 'SUSTAIN':
        return 1.0
    if phase == 'RELEASE':
        return 1 - ease_in(t / max(1, tm['end']))
    if phase == 'ONESHOT':
        return t / 2 if t < 2 else 1 - ease_in((t - 2) / max(1, tm['oneshot'] - 2))
    return 0.0


def simulate(hid):
    """Samples at FPS: list of (time_ticks, phase, channels, pose). Same tick/frame order as HornAnimationCache."""
    tl = timeline(hid)
    anim = ANIMATORS[hid]()
    frames = []
    total = len(tl)
    for g in range(total):
        phase, start, env = tl[g]
        prev_env = tl[g - 1][2] if g > 0 else 0.0
        # tick: state read with partialTick = 1 (current envelope)
        anim.tick(Env(phase, start, env, (g + 1) * TICK))
        for f in range(FPS // 20):
            pt = f / (FPS // 20)
            e = Env(phase, start, prev_env + (env - prev_env) * pt, (g + pt) * TICK)
            pose = anim.pose(e, pt)
            frames.append((g + pt, phase, anim.channels(pose), pose))
    return frames


# ---------------------------------------------------------------- sheet

KEYS = {  # (label, tick) of the frames shown; ticks follow timeline(): IDLE 0-4, then the phases
    'bike_bell': [('rest', 0), ('ring t+1 (pressing)', 6), ('t+2 pressed -45', 7), ('t+3 strike, return', 8),
                  ('t+5 overshoot', 10), ('t+8 dome ring', 13), ('t+14', 19), ('settled', 70)],
    'klaxon_horn': [('rest', 0), ('attack t+3 spin-up', 8), ('attack end', 14), ('loop', 25), ('loop +5', 30),
                    ('release t+5', 50), ('release t+12', 57), ('idle', 70)],
    'truck_airhorn': [('rest', 0), ('attack t+2 L overshoot', 7), ('t+4 R overshoot', 9), ('t+6 both open', 11),
                      ('loop flutter', 30), ('release t+2 falling', 46), ('release t+4 bounce', 48), ('closed', 85)],
    'ship_foghorn': [('rest', 0), ('attack t+1 snap', 6), ('t+2 jolt', 7), ('attack t+10', 15),
                     ('loop wobble', 40), ('release t+2', 55), ('release t+10', 63), ('settled', 100)],
}
VIEW = {'bike_bell': '3/4 front-right', 'klaxon_horn': '3/4 front-right', 'truck_airhorn': 'side (east)',
        'ship_foghorn': 'side (east)'}
COLORS = [(240, 190, 90), (110, 200, 240), (200, 130, 230)]
PHASE_COL = {'IDLE': (44, 48, 56), 'ONESHOT': (70, 60, 40), 'ATTACK': (80, 58, 40), 'SUSTAIN': (45, 70, 52),
             'RELEASE': (45, 55, 82)}


def font(size, bold=False):
    try:
        return ImageFont.truetype('arialbd.ttf' if bold else 'arial.ttf', size)
    except OSError:
        return ImageFont.load_default()


def plot(frames, keys, width, height=300):
    img = Image.new('RGB', (width, height), (30, 34, 41))
    dr = ImageDraw.Draw(img)
    f = font(13)
    left, right, top, bottom = 60, 20, 30, 40
    t_max = frames[-1][0]
    names = list(frames[0][2])
    vals = np.array([[fr[2][n] for n in names] for fr in frames])
    lo, hi = min(vals.min(), -5), max(vals.max(), 5)
    X = lambda t: left + (width - left - right) * t / t_max
    Y = lambda v: top + (height - top - bottom) * (hi - v) / (hi - lo)
    # phase bands
    for i, fr in enumerate(frames[:-1]):
        dr.rectangle([X(fr[0]), top, X(frames[i + 1][0]) + 1, height - bottom], fill=PHASE_COL[fr[1]])
    prev = None
    for fr in frames:
        if fr[1] != prev:
            dr.text((X(fr[0]) + 3, height - bottom + 4), fr[1].lower(), fill=(200, 196, 180), font=f)
            prev = fr[1]
    dr.line([X(0), Y(0), X(t_max), Y(0)], fill=(110, 110, 110))
    for v in (lo, hi):
        dr.text((6, Y(v) - 7), f'{v:.0f}', fill=(170, 170, 170), font=f)
    for _, tk in keys:
        dr.line([X(tk), top, X(tk), height - bottom], fill=(150, 140, 100))
    for k, n in enumerate(names):
        pts = [(X(fr[0]), Y(fr[2][n])) for fr in frames]
        dr.line(pts, fill=COLORS[k], width=2)
        dr.text((left + 10 + k * 260, 8), n, fill=COLORS[k], font=f)
    dr.text((width - 210, height - 18), f'x: game ticks (sampled {FPS} fps)', fill=(170, 170, 170), font=f)
    return img


def sheet(hid):
    horn = HORNS[hid]()
    atlas, faces = resolve_faces(horn)
    sheets = [s.astype(np.float32) for s in atlas.sheets]
    is_t4 = hid == 'ship_foghorn'
    blocks = [((0, 0, 0), (16, 16, 16))] + ([((0, 0, -16), (16, 16, 0))] if is_t4 else [])
    lo, hi = model_bounds(horn)
    center = (lo + hi) / 2
    cam = VIEWS[VIEW[hid]]
    c, r, u = basis(cam)
    pts = np.array([[x, y, z] for x in (lo[0], hi[0]) for y in (lo[1], hi[1]) for z in (lo[2], hi[2])], float) - center
    ext = max(np.abs(pts @ r).max(), np.abs(pts @ u).max(), 7.0) * 1.15
    scale = CELL * 0.44 / ext

    frames = simulate(hid)
    by_tick = {round(fr[0] * 3): fr for fr in frames}
    cells = []
    for label, tk in KEYS[hid]:
        fr = by_tick[round(tk * 3)]
        ch = '  '.join(f'{v:.1f}' for v in fr[2].values())
        cells.append((f'{label}  [{fr[1].lower()}]', ch, render(horn, faces, sheets, fr[3], cam, center, scale, blocks)))
    cols = 4
    rows = math.ceil(len(cells) / cols)
    head, title_h = 40, 40
    width = cols * CELL
    curve = plot(frames, KEYS[hid], width)
    out = Image.new('RGB', (width, title_h + rows * (CELL + head) + curve.height), (30, 34, 41))
    dr = ImageDraw.Draw(out)
    dr.text((10, 9), f'{hid}  -  animation frame sheet ({VIEW[hid]}), offline, same constants and tick timeline as '
                     f'client/anim (seed 0).', fill=(225, 220, 205), font=font(18, True))
    f = font(13)
    for i, (label, ch, img) in enumerate(cells):
        x, y = (i % cols) * CELL, title_h + (i // cols) * (CELL + head)
        out.paste(img, (x, y + head))
        dr.text((x + 8, y + 4), label, fill=(214, 207, 190), font=f)
        dr.text((x + 8, y + 21), ch, fill=(150, 170, 190), font=f)
    out.paste(curve, (0, title_h + rows * (CELL + head)))
    OUT.mkdir(parents=True, exist_ok=True)
    p = OUT / f'{hid}_anim.png'
    out.save(p)
    print('saved', p)
    return frames


if __name__ == '__main__':
    for hid in sys.argv[1:] or list(ANIMATORS):
        sheet(hid)
