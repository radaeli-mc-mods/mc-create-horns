"""Offline motion check: frame sheets of each pilot horn's animation (attack / peak / loop / release).

Re-implements the Java animation primitives and animators of
src/main/java/com/radaeli/create_horns/client/anim/ (SpringDamper, HarmonicJitter, EnvelopeProgress and the four
*Animator classes) with the same constants and the same tick/partial-tick timeline, drives them with the client
voice's phase/envelope sequence (HornVoice.envelope) and renders the poses with render_preview's rasterizer.
Keep the TUNING blocks below in step with the Java constants.

Not in-game evidence: orthographic offline raster, seeds = 0 (the game desynchronises jitter per horn).

Usage: python blockbench/tools/render_anim.py [horn_id ...]
Output: docs/models/previews/<id>_anim.png

Video export (transparent frame sequences for the Remotion showcase, see SHOTS):
  python blockbench/tools/render_anim.py --scene                 rest | mid-animation composite over the title
  python blockbench/tools/render_anim.py --export [shot_id ...]   videos/public/anim/<shot>/NNNN.png + <shot>.json
"""
import json
import math
import shutil
import sys

import numpy as np
from PIL import Image, ImageDraw, ImageFont

from build_horns import HORNS
from horn_kit import PROJECT, SHEET, resolve_faces, model_bounds
from render_preview import CELL, OUT, VIEWS, Canvas, basis, emitters, norm, render, world_quads

TICK = 0.05
SUBSTEPS = 8
FPS = 60

# clip timings: registry/HornDefinitions.java
TIMING = {
    'diesel_train_horn': dict(mode='three', start=9, sustain=12, end=31),
    'steam_chime_whistle': dict(mode='three', start=14, sustain=12, end=45),
    'bike_bell': dict(mode='oneshot', oneshot=19),
    'bulb_horn': dict(mode='oneshot', oneshot=10),
    'scooter_beep': dict(mode='three', start=6, sustain=6, end=8),
    'klaxon_horn': dict(mode='three', start=10, end=17),
    'new_klaxon_horn': dict(mode='three', start=7, sustain=8, end=14),
    'truck_airhorn': dict(mode='three', start=9, end=21),
    'new_truck_airhorn': dict(mode='three', start=8, sustain=10, end=19),
    'ship_foghorn': dict(mode='three', start=16, sustain=24, end=39),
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


class BulbHorn(Animator):
    parts = ['horn', 'bulb']
    # TUNING: BulbHornAnimator
    SQ_W, SQ_Z, RET_W, RET_Z, HOLD = 55, 0.85, 22, 0.38, 3
    BULB_Y, BULB_XZ = -0.35, 0.20
    MOUTH_W, MOUTH_Z, MOUTH_PEAK, MOUTH_DELAY = 28, 0.35, 0.10, 1

    def __init__(self):
        super().__init__()
        self.squeeze = Spring(self.RET_W, self.RET_Z)
        self.mouth = Spring(self.MOUTH_W, self.MOUTH_Z)
        self.honk, self.squeezing = -1, False

    def on_phase(self, prev, to, e):
        if to in ('ONESHOT', 'ATTACK'):
            self.honk, self.squeezing = 0, True
            self.squeeze.tune(self.SQ_W, self.SQ_Z).set_target(1.0)

    def on_tick(self, e):
        if self.honk >= 0:
            if self.honk == self.MOUTH_DELAY:
                self.mouth.kick_to_peak(self.MOUTH_PEAK)
            if self.squeezing and self.honk >= self.HOLD:
                self.squeezing = False
                self.squeeze.tune(self.RET_W, self.RET_Z).set_target(0.0)
            self.honk += 1
        self.squeeze.tick()
        self.mouth.tick()

    def animate(self, e, pt, m):
        s = self.squeeze.value(pt)
        m['bulb']['scale'][1] = max(0.55, 1 + self.BULB_Y * s)
        m['bulb']['scale'][0] = m['bulb']['scale'][2] = max(0.85, 1 + self.BULB_XZ * s)
        mo = self.mouth.value(pt)
        m['horn']['scale'][0] = m['horn']['scale'][1] = 1 + mo
        m['horn']['scale'][2] = 1 + mo * 0.4

    def channels(self, pose):
        return {'bulb scale Y x100-100': (pose['bulb'][0][1][1] - 1) * 100,
                'bulb scale XZ x100-100': (pose['bulb'][0][1][0] - 1) * 100,
                'mouth scale x100-100': (pose['horn'][0][1][0] - 1) * 100}


class ScooterBeep(Animator):
    parts = ['disc', 'grille']
    # TUNING: ScooterBeepAnimator
    PUSH, HOLD, PUSH_W, PUSH_Z, STOP_W, STOP_Z = -0.4, -0.15, 60, 0.85, 55, 1.0
    HZ, BZ, BS = 38, 0.12, 0.03
    BUZZ = [(0.7, 38, 0), (0.3, 53, 1.2)]

    def __init__(self):
        super().__init__()
        self.push = Spring(self.STOP_W, self.STOP_Z)
        self.sounding, self.env = False, 0.0

    def on_phase(self, prev, to, e):
        now = e.sounding()
        if now and not self.sounding:
            self.push.tune(self.PUSH_W, self.PUSH_Z).set_target(self.HOLD)
            if to != 'SUSTAIN':
                self.push.kick_to_peak(self.PUSH - self.HOLD)
        elif not now and self.sounding:
            self.push.tune(self.STOP_W, self.STOP_Z).set_target(0)
        self.sounding = now

    def on_tick(self, e):
        self.env = e.envelope
        self.push.tick()

    def animate(self, e, pt, m):
        m['disc']['move'][2] = self.push.value(pt)
        a = e.envelope
        if a > 0.01:
            t = e.seconds
            m['grille']['move'][2] = self.BZ * a * jitter(self.BUZZ, t)
            s = 1 + self.BS * 0.5 * a * (1 + math.sin(2 * math.pi * self.HZ * t))
            m['grille']['scale'][0] = m['grille']['scale'][1] = s

    def channels(self, pose):
        return {'disc moveZ x10 (px)': pose['disc'][4][1][2] * 10, 'grille moveZ x10 (px)': pose['grille'][4][1][2] * 10,
                'grille scale x100-100': (pose['grille'][0][1][0] - 1) * 100}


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


class DieselTrain(Animator):
    parts = ['manifold'] + [f'chime_{i}' for i in range(1, 6)]
    # (X frequency, Y frequency, amplitude) from DieselTrainHornAnimator.
    tuning = ((6.4, 7.3, 1.15), (8.2, 9.4, 1), (10.3, 11.7, .9), (12.9, 14.1, .8), (15.8, 17.2, .7))

    def __init__(self):
        super().__init__()
        self.recoil = Spring(16, .65)

    def on_phase(self, prev, to, e):
        if e.sounding():
            self.recoil.tune(30, .42).set_target(.35)
            if to != 'SUSTAIN':
                self.recoil.kick_to_peak(1.5 - .35)
        else:
            self.recoil.tune(16, .65).set_target(0)

    def on_tick(self, e):
        self.recoil.tick()

    def animate(self, e, pt, m):
        m['manifold']['move'][2] = self.recoil.value(pt)
        for i, (fx, fy, amp) in enumerate(self.tuning):
            c = m[f'chime_{i+1}']
            k = e.envelope * amp
            x = k * jitter([(.7, fx, i*1.1), (.3, fx*1.63, i*.7)], e.seconds)
            y = k * jitter([(.7, fy, i*1.7+.5), (.3, fy*1.49, i*1.3)], e.seconds)
            c['rot'][:2] = [.85*x, .85*y]
            c['move'][:2] = [.12*y, .12*x]

    def channels(self, pose):
        return {'recoil Z (px)': pose['manifold'][-1][1][2], 'front 1 X (deg)': pose['chime_1'][1][2],
                'rear 4 X (deg)': pose['chime_4'][1][2]}


class SteamChime(Animator):
    parts = ['chimes', 'valve_arm', 'valve_spring']

    def __init__(self):
        super().__init__()
        self.valve = Spring(45, .55)
        self.valve.ceiling, self.valve.rest = 0, .25
        self.lift = Spring(28, .5)

    def on_phase(self, prev, to, e):
        if e.sounding():
            self.valve.tune(32, .62).set_target(-32)
            self.lift.set_target(-.25)
        else:
            self.valve.tune(45, .55).set_target(0)
            self.lift.set_target(0)

    def on_tick(self, e):
        self.valve.tick()
        self.lift.tick()

    def animate(self, e, pt, m):
        a, t = e.envelope, e.seconds
        angle = self.valve.value(pt) + 1.5*a*jitter([(.6, 13.5, 0), (.4, 19.2, 1.1)], t)
        m['valve_arm']['rot'][0] = angle
        m['valve_spring']['scale'][1] = max(.85, 1 - .35*angle/32)
        pipes = m['chimes']
        pipes['move'][2] = self.lift.value(pt)
        pipes['scale'][:2] = [1 + .015*a*(1 + math.sin(2*math.pi*11*t))] * 2
        pipes['rot'][:2] = [.7*a*jitter([(1, 8.7, .3)], t), .7*a*jitter([(1, 10.4, 2)], t)]

    def channels(self, pose):
        return {'arm X (deg)': pose['valve_arm'][1][2], 'spring Y (%)': (pose['valve_spring'][0][1][1]-1)*100,
                'lift Z x100 (px)': pose['chimes'][-1][1][2]*100}


ANIMATORS = {'bike_bell': BikeBell, 'bulb_horn': BulbHorn, 'scooter_beep': ScooterBeep, 'klaxon_horn': Klaxon, 'truck_airhorn': Truck, 'ship_foghorn': Foghorn,
             'diesel_train_horn': DieselTrain, 'steam_chime_whistle': SteamChime}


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


def simulate(hid, tl=None):
    """Samples at FPS: list of (time_ticks, phase, channels, pose). Same tick/frame order as HornAnimationCache."""
    tl = tl or timeline(hid)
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
    'diesel_train_horn': [('rest', 0), ('recoil', 6), ('settling', 8), ('attack end', 13),
                          ('loop', 30), ('release', 45), ('return', 50), ('idle', 90)],
    'steam_chime_whistle': [('rest', 0), ('pull', 6), ('overshoot', 7), ('lift', 10),
                            ('loop', 30), ('release', 50), ('return', 54), ('idle', 100)],
    'bike_bell': [('rest', 0), ('ring t+1 (pressing)', 6), ('t+2 pressed -45', 7), ('t+3 strike, return', 8),
                  ('t+5 overshoot', 10), ('t+8 dome ring', 13), ('t+14', 19), ('settled', 60)],
    'bulb_horn': [('rest', 0), ('honk t+1 squeezing', 6), ('t+2 mouth kick', 7), ('t+3 squeeze peak', 8),
                  ('t+5 release', 10), ('t+7 rebound', 12), ('t+10', 15), ('settled', 50)],
    'scooter_beep': [('rest', 0), ('attack t+1 push', 6), ('t+3', 8), ('attack end', 10), ('sustain buzz', 20),
                     ('sustain +5', 25), ('release t+2', 43), ('idle', 70)],
    'klaxon_horn': [('rest', 0), ('attack t+3 spin-up', 8), ('attack end', 14), ('loop', 25), ('loop +5', 30),
                    ('release t+5', 50), ('release t+12', 57), ('idle', 70)],
    'new_klaxon_horn': [('rest', 0), ('attack t+3 spin-up', 8), ('attack end', 11), ('loop', 25),
                        ('loop +1', 26), ('release t+5', 47), ('release t+12', 54), ('idle', 70)],
    'truck_airhorn': [('rest', 0), ('attack t+2 L overshoot', 7), ('t+4 R overshoot', 9), ('t+6 both open', 11),
                      ('loop flutter', 30), ('release t+2 falling', 46), ('release t+4 bounce', 48), ('closed', 85)],
    'new_truck_airhorn': [('rest', 0), ('attack t+2 L overshoot', 7), ('t+4 R overshoot', 9), ('t+6 both open', 11),
                          ('loop flutter', 30), ('release t+2 falling', 45), ('release t+4 bounce', 47), ('closed', 85)],
    'ship_foghorn': [('rest', 0), ('attack t+1 snap', 6), ('t+2 jolt', 7), ('attack t+10', 15),
                     ('loop wobble', 40), ('release t+2', 55), ('release t+10', 63), ('settled', 100)],
}
VIEW = {'bike_bell': '3/4 front-right', 'bulb_horn': '3/4 front-left', 'scooter_beep': 'side (east)', 'klaxon_horn': '3/4 front-right', 'truck_airhorn': 'side (east)',
        'ship_foghorn': 'side (east)', 'diesel_train_horn': 'side (east)', 'steam_chime_whistle': 'side (east)'}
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
    rig = hid.removeprefix('new_')
    # A preview can use current registry timings without changing legacy showcase exports.
    keys = KEYS.get(hid, KEYS[rig])
    view = 'side (east)' if hid == 'new_klaxon_horn' else VIEW[rig]
    horn = HORNS[hid]()
    atlas, faces = resolve_faces(horn)
    sheets = [s.astype(np.float32) for s in atlas.sheets]
    is_t4 = rig == 'ship_foghorn'
    blocks = [((0, 0, 0), (16, 16, 16))] + ([((0, 0, -16), (16, 16, 0))] if is_t4 else [])
    lo, hi = model_bounds(horn)
    center = (lo + hi) / 2
    cam = VIEWS[view]
    c, r, u = basis(cam)
    pts = np.array([[x, y, z] for x in (lo[0], hi[0]) for y in (lo[1], hi[1]) for z in (lo[2], hi[2])], float) - center
    ext = max(np.abs(pts @ r).max(), np.abs(pts @ u).max(), 7.0) * 1.15
    scale = CELL * 0.44 / ext

    frames = simulate(rig, timeline(hid if hid in TIMING else rig))
    by_tick = {round(fr[0] * 3): fr for fr in frames}
    cells = []
    for label, tk in keys:
        fr = by_tick[round(tk * 3)]
        ch = '  '.join(f'{v:.1f}' for v in fr[2].values())
        cells.append((f'{label}  [{fr[1].lower()}]', ch, render(horn, faces, sheets, fr[3], cam, center, scale, blocks)))
    cols = 4
    rows = math.ceil(len(cells) / cols)
    head, title_h = 40, 40
    width = cols * CELL
    curve = plot(frames, keys, width)
    out = Image.new('RGB', (width, title_h + rows * (CELL + head) + curve.height), (30, 34, 41))
    dr = ImageDraw.Draw(out)
    dr.text((10, 9), f'{hid}  -  animation frame sheet ({view}), offline, same constants and tick timeline as '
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


# ---------------------------------------------------------------- video export (Remotion showcase)
#
# Placement and angles come from blockbench/all_horns.bbmodel: the title is a reference image (plane) and each
# horn group carries the rotation picked there. The camera is a perspective camera on -Z whose axis is square to the
# title plane, so the title stays an undistorted rectangle (a sprite drops onto the flat 2D title by its placement
# fractions alone) while horns standing out of the plane keep the size and angle they had in the Blockbench view.
# CAMERA was fitted to a screenshot of that view (2026-12-16): the title registered into it, then the camera searched
# until the bulb mouth and the scooter cap landed on the same pixels. Re-fit it if the scene is re-framed.
# Frames: transparent, unfiltered, framed once over every frame so nothing jitters.

EXPORT_OUT = PROJECT / 'videos/public/anim'
SCENE = PROJECT / 'blockbench/all_horns.bbmodel'
TITLE = PROJECT / 'docs/gallery/horns_&_whistles.png'
PPU = 40          # screen px per model px in exported frames (a 16 px block = 640 px)
EXPORT_MARGIN = 8  # transparent border, screen px
# Camera position relative to the title centre, in model px: x/y offsets and distance in front of the plane.
CAMERA = dict(x=-9.0, y=20.25, distance=85.62)

SHOTS = {
    # Left of the title, beeps "beep-beep" forever: one steady-state period cut after warm-up cycles.
    # 60 ticks = 3 s keeps the 38/53 Hz buzz periodic, so the loop has no seam.
    'scooter_beep_title': dict(horn='scooter_beep', mode='loop', period=60, triggers=[0, 22], layer='behind'),
    # Slides out of the top-right corner behind the title (Remotion) and honks once.
    'bulb_horn_title': dict(horn='bulb_horn', mode='once', lead=10, triggers=[0], tail=40, layer='behind'),
    # Lands on top of the title and blasts until the reveal: side view (mouth to the right), orthographic, at the
    # 13 deg elevation of the fitted scene camera. Attack from frame 0 (= impact), held sustain, cut before release.
    'ship_foghorn_side': dict(horn='ship_foghorn', view=dict(yaw=90, pitch=13), mode='once', lead=0, triggers=[0],
                              sustain=60, tail=0, frames=156, layer='front'),
}


def euler(rx, ry, rz):
    """Blockbench rotation (degrees, Euler order ZYX: X applied first)."""
    from render_preview import axis_rot
    return axis_rot('z', rz) @ axis_rot('y', ry) @ axis_rot('x', rx)


def camera(yaw, pitch):
    """Orthographic view direction (towards the viewer), right and up. yaw 0 = from -Z (front), 90 = from +X."""
    y, p = math.radians(yaw), math.radians(pitch)
    return basis((math.sin(y) * math.cos(p), math.sin(p), -math.cos(y) * math.cos(p)))


def gui_shade(n):
    # media-kit "gui" face brightness: top 1, front (+-Z) 0.8, side (+-X) 0.62, bottom 0.5
    return n[0] ** 2 * 0.62 + n[2] ** 2 * 0.8 + n[1] ** 2 * (1.0 if n[1] > 0 else 0.5)


def load_scene():
    return json.loads(SCENE.read_text(encoding='utf-8'))


def scene_transform(hid, scene):
    """(R, t): build_horns model px -> scene, from the horn's top group in all_horns.bbmodel."""
    els = {e['uuid']: e for e in scene['elements']}
    groups = {g['uuid']: g for g in scene['groups']}
    top = next(n for n in scene['outliner'] if isinstance(n, dict) and groups[n['uuid']]['name'] == hid)
    cubes = []

    def walk(node):
        for c in node.get('children', []):
            if isinstance(c, str):
                if els[c].get('type', 'cube') == 'cube':
                    cubes.append(els[c])
            else:
                if any(abs(v) > 1e-6 for v in groups[c['uuid']].get('rotation', (0, 0, 0))):
                    raise SystemExit(f'{hid}: only the top group may be rotated in {SCENE.name}')
                walk(c)
    walk(top)
    boxes = [b for g, _ in HORNS[hid]().groups() for b in g.boxes]
    offsets = {tuple(np.round(np.subtract(e['from'], b.frm), 4)) for e, b in zip(cubes, boxes)}
    offsets |= {tuple(np.round(np.subtract(e['to'], b.to), 4)) for e, b in zip(cubes, boxes)}
    if len(cubes) != len(boxes) or len(offsets) != 1:
        raise SystemExit(f'{hid}: {SCENE.name} geometry no longer matches build_horns (re-sync the scene)')
    g = groups[top['uuid']]
    o, R = np.array(g['origin'], float), euler(*g['rotation'])
    return R, o + R @ (np.array(offsets.pop()) - o)


def title_rect(scene, ppu=PPU):
    """Title plane: screen px box (left, top, width, height) at ppu, and its centre in the scene."""
    ref = next(r for r in scene['reference_images'] if r['name'] == TITLE.name)
    if [round(v) % 360 for v in ref['plane_rotation']] != [0, 180, 0]:
        raise SystemExit('title plane must stay at rotation [0, 180, 0] (facing the camera)')
    w, h = (v * 16 / 128 for v in ref['size'])  # Blockbench scales the plane by block_size / 128
    c = np.array(ref['plane_position'], float)
    return np.array([(-c[0] - w / 2) * ppu, (-c[1] - h / 2) * ppu, w * ppu, h * ppu]), c


class Shot:
    def __init__(self, sid, scene=None, camera=None, ppu=PPU):
        scene = scene or load_scene()
        self.ppu = ppu
        self.sid, self.cfg = sid, SHOTS[sid]
        self.hid = self.cfg['horn']
        self.horn = HORNS[self.hid]()
        atlas, self.faces = resolve_faces(self.horn)
        self.sheets = [s.astype(np.float32) for s in atlas.sheets]
        view = self.cfg.get('view')
        if view:
            # free-standing shot: model centred, orthographic camera
            self.R = euler(*view.get('model_rot', (0, 0, 0)))
            lo, hi = model_bounds(self.horn)
            self.t = -self.R @ ((lo + hi) / 2)
            self.cam, self.right, self.up = globals()['camera'](view['yaw'], view['pitch'])
            self.title = self.eye = None
            return
        self.R, self.t = scene_transform(self.hid, scene)
        self.title, centre = title_rect(scene, ppu)
        cam = {**CAMERA, **(camera or {})}
        # perspective camera on -Z looking +Z (screen right = -X, up = +Y); the title plane maps at exactly ppu
        self.eye = centre + [cam['x'], cam['y'], -cam['distance']]
        self.dist = cam['distance']

    def world(self, p):
        return self.R @ np.asarray(p, float) + self.t

    def proj(self, p):
        if self.eye is None:
            q = self.world(p)
            return np.array([q @ self.right * self.ppu, -(q @ self.up) * self.ppu, q @ self.cam * self.ppu])
        q = self.world(p) - self.eye
        k = self.ppu * self.dist / q[2]
        return np.array([-q[0] * k - self.eye[0] * self.ppu, -q[1] * k - self.eye[1] * self.ppu, -q[2] * self.ppu])

    def quads(self, pose):
        """(world normal, projected corners, sheet, uv, facing camera) per face."""
        for n, P, si, uv in world_quads(self.horn, self.faces, pose):
            W = np.array([self.world(c) for c in P])
            n = self.R @ n
            facing = n @ self.cam > 1e-6 if self.eye is None else n @ (self.eye - W.mean(0)) > 1e-6
            yield n, np.array([self.proj(c) for c in P]), si, uv, facing

    def beep(self):
        tm = TIMING[self.hid]
        if tm['mode'] == 'oneshot':
            return tm, [('ONESHOT', tm['oneshot'])]
        return tm, [('ATTACK', tm['start']), ('SUSTAIN', self.cfg.get('sustain', tm['sustain'])),
                    ('RELEASE', tm['end'])]

    def timeline(self):
        c = self.cfg
        tm, seq = self.beep()
        length = sum(n for _, n in seq)
        if c['mode'] == 'loop':
            cycles = 4
            trig = [k * c['period'] + t for k in range(cycles) for t in c['triggers']]
            total, keep = cycles * c['period'], (cycles - 1) * c['period']
        else:
            trig = [c['lead'] + t for t in c['triggers']]
            total, keep = c['lead'] + max(c['triggers']) + length + c['tail'], 0
        out = [('IDLE', 0, 0.0)] * total
        for t in trig:
            g = t
            for phase, n in seq:
                for i in range(n):
                    if g + i < total:
                        out[g + i] = (phase, g, envelope(tm, phase, i))
                g += n
        trig_frames = [(t - keep) * (FPS // 20) for t in trig if t >= keep]
        return out, keep * (FPS // 20), trig_frames

    def poses(self):
        tl, skip, trig = self.timeline()
        poses = [fr[3] for fr in simulate(self.hid, tl)][skip:]
        return poses[:self.cfg.get('frames', len(poses))], trig

    def frame_bounds(self, poses):
        lo, hi = np.full(2, np.inf), np.full(2, -np.inf)
        for pose in poses:
            for _, P, _, _, _ in self.quads(pose):
                lo, hi = np.minimum(lo, P[:, :2].min(0)), np.maximum(hi, P[:, :2].max(0))
        lo = np.floor(lo) - EXPORT_MARGIN
        return lo, (np.ceil(hi) + EXPORT_MARGIN - lo).astype(int)

    def render(self, pose, origin, size):
        cv = ExportCanvas(*size)
        for n, P, si, uv, facing in self.quads(pose):
            if not facing:
                continue
            u0, v0, u1, v1 = [c * SHEET / 16 for c in uv]
            base = [(u0, v0), (u1, v0), (u1, v1), (u0, v1)]
            pts = [(P[i][0] - origin[0], P[i][1] - origin[1], P[i][2], *base[i]) for i in range(4)]
            lit = gui_shade(norm(n))
            cv.tri(pts[0], pts[1], pts[2], self.sheets[si], lit)
            cv.tri(pts[0], pts[2], pts[3], self.sheets[si], lit)
        return cv.rgba()

    def placement(self, origin, size):
        """Sprite box as fractions of the title box: x, y (top-left), w, h."""
        L, T, W, H = self.title
        return dict(x=round((origin[0] - L) / W, 5), y=round((origin[1] - T) / H, 5),
                    w=round(size[0] / W, 5), h=round(size[1] / H, 5))

    def anchors(self, poses, origin):
        """Frame px of the root block centre, the base (centre of the lowest rest geometry) and the emitters."""
        to_px = lambda p: [round(float(v), 2) for v in (self.proj(p)[:2] - origin)]
        rb = self.horn.groups()[0][0].boxes[0]
        root = (np.array(rb.frm) + np.array(rb.to)) / 2
        corners = np.array([(x, y, z) for g, _ in self.horn.groups() for b in g.boxes
                            for x in (b.frm[0], b.to[0]) for y in (b.frm[1], b.to[1]) for z in (b.frm[2], b.to[2])], float)
        wy = np.array([self.world(c)[1] for c in corners])
        base = corners[wy <= wy.min() + 1e-6].mean(0)
        return {'root': to_px(root), 'base': to_px(base),
                'emitters': [[to_px(e) for e in emitters(self.horn, pose)] for pose in poses]}


class ExportCanvas(Canvas):
    def __init__(self, w, h):
        self.W, self.H = w, h
        self.px = np.zeros((h, w, 3), np.float32)
        self.depth = np.full((h, w), -np.inf)

    def rgba(self):
        alpha = np.isfinite(self.depth).astype(np.uint8) * 255
        return Image.fromarray(np.dstack([np.clip(self.px, 0, 255).astype(np.uint8), alpha]), 'RGBA')


def export(sid):
    shot = Shot(sid)
    poses, trig = shot.poses()
    origin, size = shot.frame_bounds(poses)
    out = EXPORT_OUT / sid
    if out.exists():
        shutil.rmtree(out)
    out.mkdir(parents=True)
    content = None
    for i, pose in enumerate(poses):
        img = shot.render(pose, origin, size)
        img.save(out / f'{i:04d}.png', optimize=True)
        b = img.getbbox()
        content = b if content is None else (min(content[0], b[0]), min(content[1], b[1]),
                                             max(content[2], b[2]), max(content[3], b[3]))
    c = shot.cfg
    meta = dict(id=sid, horn=shot.hid, fps=FPS, frames=len(poses), width=int(size[0]), height=int(size[1]), ppu=PPU,
                loop=c['mode'] == 'loop', triggerFrames=trig, layer=c['layer'],
                placement=shot.placement(origin, size) if shot.title is not None else None,
                content=list(content), anchors=shot.anchors(poses, origin),
                note='Generated by blockbench/tools/render_anim.py --export from blockbench/all_horns.bbmodel. '
                     'placement = sprite box in fractions of the title box (scene shots only); content = '
                     'opaque px box over all frames; triggerFrames = sound start.')
    (EXPORT_OUT / f'{sid}.json').write_text(json.dumps(meta, indent=1), encoding='utf-8')
    print(f'exported {sid}: {len(poses)} frames {size[0]}x{size[1]} -> {out}')


def scene_preview(width=1400):
    """The title with every shot placed: rest pose | mid-animation pose."""
    scene = load_scene()
    title = Image.open(TITLE).convert('RGBA')
    title = title.resize((width, round(title.height * width / title.width)), Image.LANCZOS)
    shots = [Shot(sid, scene) for sid in SHOTS if 'view' not in SHOTS[sid]]
    k = width / shots[0].title[2]
    prepared = []
    for sh in shots:
        poses, trig = sh.poses()
        origin, size = sh.frame_bounds(poses)
        pl = sh.placement(origin, size)
        mid = poses[trig[0] + (FPS // 20) * 3]
        sprites = [sh.render(p, origin, size).resize((round(size[0] * k), round(size[1] * k)), Image.NEAREST)
                   for p in ({}, mid)]
        prepared.append((sh.cfg['layer'], pl, sprites))
    boxes = [(pl['x'], pl['y'], pl['x'] + pl['w'], pl['y'] + pl['h']) for _, pl, _ in prepared] + [(0, 0, 1, 1)]
    lo = np.array([min(b[0] for b in boxes), min(b[1] for b in boxes)])
    hi = np.array([max(b[2] for b in boxes), max(b[3] for b in boxes)])
    pad = 30
    org = -lo * [title.width, title.height] + pad
    cw, ch = (np.ceil((hi - lo) * [title.width, title.height]) + 2 * pad).astype(int)
    out = Image.new('RGB', (cw * 2, ch + 30), (30, 34, 41))
    dr = ImageDraw.Draw(out)
    for j, label in enumerate(('rest', 'mid-animation (trigger + 3 ticks)')):
        bg = Image.new('RGBA', (cw, ch), (52, 58, 70, 255))
        for front in (False, True):
            if front:
                bg.alpha_composite(title, tuple(np.round(org).astype(int)))
            for layer, pl, sprites in prepared:
                if (layer == 'front') == front:
                    pos = np.round(org + [pl['x'] * title.width, pl['y'] * title.height]).astype(int)
                    bg.alpha_composite(sprites[j], tuple(pos))
        out.paste(bg.convert('RGB'), (j * cw, 30))
        dr.text((j * cw + 8, 7), label, fill=(225, 220, 205), font=font(15, True))
    OUT.mkdir(parents=True, exist_ok=True)
    p = OUT / 'title_scene.png'
    out.save(p)
    print('saved', p)


if __name__ == '__main__':
    args = sys.argv[1:]
    if args and args[0] == '--export':
        for sid in args[1:] or list(SHOTS):
            export(sid)
    elif args and args[0] == '--scene':
        scene_preview()
    else:
        for hid in args or list(ANIMATORS):
            sheet(hid)
