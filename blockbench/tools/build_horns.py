"""Builds every horn (models, textures, .bbmodel). Run: python blockbench/tools/build_horns.py

All coordinates in block pixels, facing=north (mouth -> -Z). T1-T3 and submarine_klaxon mount on the SOUTH face (z=16).
Two-block Tier 4 horns (ship_foghorn, airship_tyfon) use the BACK block as origin; the front block occupies z -16..0.
"""
import json
import sys

from horn_kit import Box, Group, Horn, Locator, build, centered_display, face_size, octo, ring, tone_face, tube, PROJECT

GUI = [30, 225, 0]
BLOCKY_DISPLAY = {
    'gui': (GUI, None, [0, 0, 0], 14.5),
    'ground': ([0, 0, 0], 0.25, [0, 3, 0], None),
    'fixed': ([0, 0, 0], None, [0, 0, 0], 15.0),
    'head': ([0, 180, 0], None, [0, 10, 0], 14.0),
    'thirdperson_righthand': ([75, 45, 0], 0.375, [0, 2.5, 0], None),
    'thirdperson_lefthand': ([75, 45, 0], 0.375, [0, 2.5, 0], None),
    'firstperson_righthand': ([0, 45, 0], 0.4, [0, 0, 0], None),
    'firstperson_lefthand': ([0, 45, 0], 0.4, [0, 0, 0], None),
}

UPRIGHT_GUI = {'gui': ([120, 0, 135], None, [0, 0, 0], 14.5)}

# Whistles stand up in the inventory, on the ground and in the hand, as they do on a deck or boiler.
UPRIGHT_DISPLAY = {
    **UPRIGHT_GUI,
    'ground': ([90, 0, 0], 0.25, [0, 3, 0], None),
    'fixed': ([0, 0, 0], None, [0, 0, 0], 15.0),
    'head': ([90, 0, 0], None, [0, 10, 0], 14.0),
    'thirdperson_righthand': ([165, 0, 45], 0.375, [0, 2.5, 0], None),
    'thirdperson_lefthand': ([165, 0, 45], 0.375, [0, 2.5, 0], None),
    'firstperson_righthand': ([90, 0, 45], 0.4, [0, 0, 0], None),
    'firstperson_lefthand': ([90, 0, 45], 0.4, [0, 0, 0], None),
}


# ============================================================== T1 bike_bell
def bike_bell():
    # One uninterrupted 2 px wall between the lip and the cap.
    sides = ('up', 'down', 'east', 'west')
    dome = Group('dome', (8, 8, 13), 'dome', 'bell', boxes=[
        tube('dome_rim', 8, 8, 12, 13, 6, 'chrome',
             faces={**dict.fromkeys(sides, 'bell_rim'), 'north': 'bell_edge'}),
        tube('dome_shell', 8, 8, 10, 12, 5, 'chrome',
             faces={**dict.fromkeys(sides, 'bell_shell'), 'north': 'dome'}, skip=('south',)),
        tube('dome_cap', 8, 8, 9, 10, 2, 'chrome', faces={'north': 'dome'}, skip=('south',)),
        tube('dome_bolt', 8, 8, 8, 9, 1, 'brass', skip=('south',)),
    ], locators=[Locator('emitter_dome', (8, 8, 8), (0, 0, -1), 'spark at the brass bolt')],
        motion='radial pulse and wobble', motion_range='scale X/Y 1.00..1.04, wobble about X/Y +-1.5 deg')
    lever = Group('lever', (8, 8, 13.5), 'lever', 'actuator', boxes=[
        tube('lever_hub', 8, 8, 13, 14, 3, 'andesite'),
        Box('lever_arm', (9.5, 7.5, 13), (12.5, 8.5, 14), 'iron', axis='x', skip=('east', 'west')),
        Box('lever_paddle', (12.5, 7, 12.5), (13.5, 10, 14.5), 'brass'),
    ], motion='rotation about Z', motion_range='0 deg rest -> -45 deg pressed, spring return')
    # The 2 px axle stays inside the 3 px hub even at 45 degrees (sqrt(2) < 1.5).
    body = Group('body', (8, 8, 15), 'block', 'body', boxes=[
        tube('collar', 8, 8, 14, 15, 3, 'andesite', faces=dict.fromkeys(sides, 'bell_contact'), skip=('south',)),
    ], children=[dome, lever])
    root = Group('root', (8, 8, 16), 'block', 'root', boxes=[
        tube('mount_plate', 8, 8, 15, 16, 5, 'andesite', faces={'north': 'rivets'}),
    ], children=[body])
    h = _bike_bell_display(Horn('bike_bell', root, {}, particle_mat='chrome'))
    # GUI rotation composed with the floor mounting. BikeBellPose owns the hand transforms.
    h.display.update(centered_display(h, {'gui': ([120, 0, 135], None, [0, 0, 0], 13.0)}))
    for view in ('firstperson', 'thirdperson'):
        for hand in ('right', 'left'):
            h.display[f'{view}_{hand}hand'] = {'rotation': [0, 0, 0], 'translation': [0, 0, 0], 'scale': [1, 1, 1]}
    return h


def _bike_bell_display(h):
    h.display = centered_display(h, {
        'gui': (GUI, None, [0, 0, 0], 13.0),
        'ground': ([0, 0, 0], 0.5, [0, 3, 0], None),
        'fixed': ([0, 0, 0], None, [0, 0, 0], 13.0),
        'head': ([0, 180, 0], 1.0, [0, 12, 0], None),
        'thirdperson_righthand': ([10, 135, 0], 0.7, [0, 3, 1], None),
        'thirdperson_lefthand': ([10, 135, 0], 0.7, [0, 3, 1], None),
        'firstperson_righthand': ([10, 135, 0], 1.0, [1, 3, 0], None),
        'firstperson_lefthand': ([10, 135, 0], 1.0, [1, 3, 0], None),
    })
    return h


# ============================================================== T2 klaxon_horn
def _klaxon_horn_rig():
    cone = Group('cone', (8, 8, 10), 'cone', 'bell', boxes=[
        tube('cone_throat', 8, 8, 7, 10, 2, 'brass'),
        tube('cone_collar', 8, 8, 8, 9, 3, 'copper', faces={'north': 'flat', 'south': 'flat'}),
        tube('cone_flare_3', 8, 8, 6, 7, 3, 'brass'),
        tube('cone_flare_4', 8, 8, 5, 6, 4, 'brass'),
        tube('cone_flare_6', 8, 8, 4, 5, 6, 'brass', faces={'north': 'hole'}),
        *ring('cone_mouth', 8, 8, 2, 4, 8, 'brass'),
    ], locators=[Locator('emitter_mouth', (8, 8, 2), (0, 0, -1), 'horn mouth (sound arcs)')],
        motion='scale pulse along Z + slight wobble about X/Y (pivot = throat on the drum)',
        motion_range='scale Z 1.00..1.06, X/Y 1.00..1.03; wobble +-1 deg')
    rotor = Group('rotor', (8, 8, 12), 'rotor', 'actuator', boxes=[
        Box('rotor_hub', (7, 7, 11), (9, 9, 13), 'iron', axis='z', faces={'north': 'rivets'}),
    ], motion='continuous rotation about Z',
        motion_range='0 -> ~720 deg/s at full loop; spin-up on attack, spin-down synced to end.ogg pitch drop')
    bars = [Box(f'cage_bar_{i}', (x - .5, y - .5, 11), (x + .5, y + .5, 13), 'brass', axis='z')
            for i, (x, y) in enumerate([(5, 5), (11, 5), (5, 11), (11, 11)])]
    body = Group('body', (8, 8, 15), 'block', 'body', boxes=[
        *octo('drum_rear', 8, 8, 13, 15, 8, 'iron', side='vent'),
        *octo('drum_front', 8, 8, 10, 11, 8, 'brass', front='vent'),
        *bars,
        Box('terminal_box', (6.5, 12, 12.5), (9.5, 13, 14.5), 'copper'),
        Box('terminal_post', (7.5, 13, 13), (8.5, 14, 14), 'brass'),
    ], children=[rotor, cone])
    root = Group('root', (8, 8, 16), 'block', 'root', boxes=[
        Box('mount_plate', (5, 2, 15), (11, 14, 16), 'andesite', faces={'north': 'rivets', 'south': 'rivets'}),
        Box('mount_strap', (3.5, 7, 13.5), (12.5, 9, 14.5), 'brass', faces={'north': 'flat'}),
    ], children=[body])
    h = Horn('klaxon_horn', root, {}, particle_mat='brass')
    h.display = centered_display(h, BLOCKY_DISPLAY)
    return h


# Lit edge, shaded edge and highlight of each outer side. Light comes from the upper front, on +X.
# The game dims east and west to 60%, so both keep the full highlight to stay visible on a wall.
_BRASS_SIDES = {'up': (3.6, 3.0, 5.0), 'east': (3.5, 2.1, 5.0), 'west': (3.4, 2.0, 5.0), 'down': (2.7, 2.1, 4.0)}


# Painted details that the shared finish leaves alone.
_BRASS_KEEP = {'hole', 'gauge', 'klaxon_vents', 'klaxon_shadow'}


def _streak(s, half, lit, shaded, peak):
    """Tone at distance s from the lit edge of a side: a short ramp, one core texel, a soft shoulder."""
    n = round(2 * half)
    if n == 1:
        return lit
    i, core = int(s), round((n - 1) * 0.28)
    base = lit + (shaded - lit) * i / (n - 1)
    if i == core:
        return peak
    # Two or three texels only have room for one shoulder.
    if i == core + 1 or (i == core - 1 and n > 4):
        return base + 0.5 * (peak - base)
    return base


def _brass_bell(boxes, cx, cy, mouth, size=None, rim='_mouth_', contact=None, sides=_BRASS_SIDES):
    """One reflection from throat to lip along a horn, with a bright spot inside the lower lip.

    size: (half width, half height) of the whole section. By default each box is a centred square.
    rim: marks the four bars of an open rim. contact: Z of a face whose first row sits in shadow.
    sides: tones of each outer side, see _BRASS_SIDES.
    """
    for b in boxes:
        if b.mat != 'brass':
            continue
        side = b.name.rsplit('_', 1)[1] if rim in b.name else None
        half = max(abs(b.frm[0] - cx), abs(b.to[0] - cx), abs(b.frm[1] - cy), abs(b.to[1] - cy))
        hx, hy = size or (half, half)
        inner = {'top': 'down', 'bottom': 'up', 'bot': 'up', 'east': 'west', 'e': 'west',
                 'west': 'east', 'w': 'east'}.get(side)

        def outer(d):
            lit, shaded, peak = sides[d]

            def tone(x, y, z):
                # Only the row at the opening reaches the brightest stop.
                top = peak if abs(z - mouth) < 1 else min(peak, 4.6)
                across = (cx + hx - x, hx) if d in ('up', 'down') else (cy + hy - y, hy)
                shadow = 0.9 if contact is not None and abs(z - contact) < 1 else 0
                return _streak(*across, lit, shaded, top) - shadow
            return tone

        def lip(x, y, z):
            if y > cy + hy - 1:
                return _streak(cx + hx - x, hx, 3.6, 3.2, 5.0 if z == mouth else 4.2)
            return 3.4 - 0.9 * (cy + hy - y) / (2 * hy)

        def bore(x, y, z):
            fall = (cy + hy - y) / (2 * hy)
            if inner == 'up':
                return _streak(cx + hx - 1 - x, hx - 1, 3.4, 2.6, 5.0)
            return {'down': 1.8, 'west': 2.4 - 0.5 * fall, 'east': 2.9 - 0.7 * fall}[inner]

        for d in ('north', 'south', 'east', 'west', 'up', 'down'):
            if d in b.skip or (b.faces or {}).get(d) in _BRASS_KEEP:
                continue
            tone_face(b, d, bore if d == inner else lip if d in ('north', 'south') else outer(d))


def _brass_pipe(b):
    """Two-texel pipe: the lit half follows the light around the bends, the other half stays quiet."""
    axis = 'xyz'.index(b.axis)
    lit_edge = (b.to[0], b.to[1], b.frm[2])

    def tone(d):
        normal = 'xyz'.index({'e': 'x', 'w': 'x', 'u': 'y', 'd': 'y', 'n': 'z', 's': 'z'}[d[0]])
        across = 3 - axis - normal
        shade = {'up': 0.2, 'north': 0.1, 'east': 0, 'west': -0.2, 'south': -0.4, 'down': -0.6}[d]

        def at(x, y, z):
            pos = (x, y, z)
            if normal == axis:
                return 3.1 + shade
            return (4.4 if abs(pos[across] - lit_edge[across]) < 1 else 2.9) + shade
        return at

    for d in ('north', 'south', 'east', 'west', 'up', 'down'):
        if d not in b.skip:
            tone_face(b, d, tone(d))


def klaxon_horn():
    h = _klaxon_horn_rig()
    groups = {g.name: g for g, _ in h.groups()}
    boxes = {b.name: b for g in groups.values() for b in g.boxes}

    # Leave the outer shell in place. Seat the bars and hub on the recessed rear plate.
    for part in ('mid', 'top', 'bot'):
        rear = boxes['drum_rear_' + part]
        rear.frm = (*rear.frm[:2], 13.5)
        rear.crop_uv = True
        rear.faces['north'] = 'klaxon_shadow'
        front = boxes['drum_front_' + part]
        front.faces['north'] = 'klaxon_vents' if part == 'mid' else 'klaxon_' + part
        front.faces['south'] = 'klaxon_shadow'
    # Centre the strap on the thinner shell, away from its front plane.
    strap = boxes['mount_strap']
    strap.frm, strap.to = (3.5, 7, 13.75), (12.5, 9, 14.75)
    hub = boxes['rotor_hub']
    for b in [hub, *(boxes[f'cage_bar_{i}'] for i in range(4))]:
        b.to = (*b.to[:2], 13.5)
        b.crop_uv = True
    hub.faces = {side: 'klaxon_shadow' for side in ('east', 'west', 'up', 'down')}
    hub.skip = ('north', 'south')
    rotor = groups['rotor']
    for suffix, tip, root, lo, hi in (
            ('w', 'west', 'east', (4.75, 7.5), (7, 8.5)),
            ('e', 'east', 'west', (9, 7.5), (11.25, 8.5)),
            ('s', 'down', 'up', (7.5, 4.75), (8.5, 7)),
            ('n', 'up', 'down', (7.5, 9), (8.5, 11.25))):
        rotor.boxes.append(Box('rotor_blade_' + suffix, (*lo, 11.75), (*hi, 12.75),
                               'copper', faces={tip: 'klaxon_tip'}, skip=(root,), crop_uv=True))

    # The drum and the bell each carry one reflection. Leave the recessed 6x6 throat dark.
    _brass_bell([boxes['drum_front_' + part] for part in ('mid', 'top', 'bot')], 8, 8, mouth=10, size=(4, 4))
    _brass_bell(groups['cone'].boxes, 8, 8, mouth=2)
    return h


# ============================================================== T3 truck_airhorn
def _air_horn(side, cx, z_mouth):
    """Chrome trumpet along Z ending in the distributor at z=12; mouth (6x6) front face at z_mouth."""
    cy = 10
    zm = z_mouth
    boxes = [
        tube(f'{side}_tube', cx, cy, zm + 5, 12, 2, 'chrome'),
        tube(f'{side}_flare_3', cx, cy, zm + 3, zm + 5, 3, 'chrome'),
        tube(f'{side}_flare_4', cx, cy, zm + 2, zm + 3, 4, 'chrome', faces={'north': 'hole'}),
        *ring(f'{side}_mouth', cx, cy, zm, zm + 2, 6, 'chrome'),
        Box(f'{side}_hinge_lug', (cx - 1, 13, zm - 1), (cx + 1, 14, zm + 1), 'iron'),
    ]
    cap = Group(f'cap_{side}', (cx, 13.5, zm - 0.5), f'cap_{side}', 'actuator', boxes=[
        Box(f'cap_{side}_plate', (cx - 3, 7, zm - 1), (cx + 3, 13, zm), 'chrome', faces={'north': 'dome'}),
        Box(f'cap_{side}_knuckle_l', (cx - 3, 13, zm - 1), (cx - 1, 14, zm), 'brass', axis='x'),
        Box(f'cap_{side}_knuckle_r', (cx + 1, 13, zm - 1), (cx + 3, 14, zm), 'brass', axis='x'),
    ], motion='rotation about X through the hinge (positive = cap swings out and up)',
        motion_range='0 deg closed -> +75 deg open (overshoot +88 deg), flutter +-4 deg in loop, bounce on close')
    horn = Group(f'horn_{side}', (cx, cy, 12), f'horn_{side}', 'bell', boxes=boxes, children=[cap],
                 locators=[Locator(f'emitter_{side}', (cx, cy, zm), (0, 0, -1), f'{side} horn mouth (air jet)')],
                 motion='jitter: translation X/Y and tiny rotation about X/Y (pivot = tube root)',
                 motion_range='translate +-0.15 px, rotate +-0.6 deg; left = lower/slower, right = higher/faster')
    return horn


def _truck_airhorn_rig():
    left = _air_horn('left', 4, 1)
    right = _air_horn('right', 12, 4)
    body = Group('body', (8, 9, 13.5), 'block', 'body', boxes=[
        Box('distributor', (2, 6, 12), (14, 12, 15), 'iron', faces={'north': 'rivets', 'up': 'rivet_row'}),
        Box('valve_body', (6, 12, 12.5), (10, 14, 14.5), 'brass', faces={'north': 'rivets'}),
        Box('valve_cap', (7, 14, 13), (9, 15, 14), 'copper'),
        Box('inlet_pipe', (7, 3, 12.5), (9, 6, 14.5), 'copper', axis='y'),
        Box('inlet_flange', (6, 2, 12), (10, 3, 15), 'copper'),
    ], children=[left, right])
    root = Group('root', (8, 8, 16), 'block', 'root', boxes=[
        Box('mount_plate', (1, 4, 15), (15, 13, 16), 'andesite', faces={'north': 'rivets', 'south': 'rivets'}),
    ], children=[body])
    h = Horn('truck_airhorn', root, {}, particle_mat='chrome')
    h.display = centered_display(h, BLOCKY_DISPLAY | UPRIGHT_GUI)
    return h


def _chrome_trumpet(boxes, prefix):
    # One highlight at the lip. The throat, steps and rim share a continuous falloff.
    for b in boxes:
        if not b.name.startswith(prefix):
            continue
        part = b.name[len(prefix):]
        if part.startswith('mouth_'):
            side = part[6:]
            edge = {'top': 'klaxon_top', 'bottom': 'klaxon_bot'}.get(side, 'klaxon_side')
            b.faces = dict(north=edge, south=edge, east=edge, west=edge, up='klaxon_crown', down='klaxon_bot')
            b.faces[{'top': 'down', 'bottom': 'up', 'east': 'west', 'west': 'east'}[side]] = 'klaxon_inner'
        elif part in ('throat', 'tube', 'flare', 'flare_3', 'flare_4', 'collar'):
            front = 'hole' if part in ('flare', 'flare_4') else 'klaxon_side'
            b.faces = dict(north=front, south='klaxon_side', east='klaxon_side', west='klaxon_side',
                           up='klaxon_crown', down='klaxon_bot')


def truck_airhorn():
    h = _truck_airhorn_rig()
    groups = {g.name: g for g, _ in h.groups()}
    for side, cx in (('left', 4), ('right', 12)):
        horn = groups['horn_' + side]
        boxes = {b.name: b for b in horn.boxes}
        # Fixed socket on the casting. The moving pipe stays seated through recoil.
        groups['body'].boxes.append(tube(side + '_socket', cx, 10, 11, 12, 3, 'brass',
                                          skip=('south',)))
        _brass_bell(groups['body'].boxes[-1:], cx, 10, mouth=11)
        pipe = boxes[side + '_tube']
        pipe.to = (cx + 1, 11, 12.25)
        pipe.crop_uv = True
        _chrome_trumpet(horn.boxes, side + '_')
        plate = groups['cap_' + side].boxes[0]
        plate.faces = dict(north='truck_cap', south='klaxon_side', east='klaxon_side', west='klaxon_side',
                           up='klaxon_top', down='klaxon_bot')
        knuckles = groups['cap_' + side].boxes[1:]
        _brass_bell(knuckles, cx, 13.5, mouth=knuckles[0].frm[2], size=(3, 0.5))
    return h


# ============================================================== T4 ship_foghorn
def _foghorn_front(b):  # shift a box authored in front-block space into back-block space
    b.frm = (b.frm[0], b.frm[1], b.frm[2] - 16)
    b.to = (b.to[0], b.to[1], b.to[2] - 16)
    if b.rot:
        b.rot = (b.rot[0], b.rot[1], (b.rot[2][0], b.rot[2][1], b.rot[2][2] - 16))
    return b


def ship_foghorn():
    cy = 9
    # Leave a 2 px channel for the chrome rod where the front band meets the cylinder.
    front_band = octo('rib_front', 8, cy, 4, 5, 14, 'brass', cut=4)
    front_band[0].to = (14, 14, 5)
    front_band[0].skip = ('east',)  # The chamber wall is visible through the slot.
    front_band.extend([
        Box('rib_lower', (14, 4, 4), (15, 9, 5), 'brass', skip=('west',)),
        Box('rib_upper', (14, 11, 4), (15, 14, 5), 'brass', skip=('west',)),
    ])
    bell_boxes = [
        # Slide 1 px into the wider fixed socket, even across the release jolt.
        tube('bell_neck', 8, cy, 13, 17, 6, 'iron', skip=('south',)),
        tube('bell_band', 8, cy, 13.5, 14.5, 7, 'brass', faces={'north': 'flat', 'south': 'flat'}),
        tube('bell_flare_8', 8, cy, 10, 13, 8, 'copper', seed=8, faces={'south': 'soft'}),
        tube('bell_flare_10', 8, cy, 7, 10, 10, 'copper', seed=10, faces={'south': 'soft'}),
        tube('bell_flare_12', 8, cy, 4, 7, 12, 'copper', seed=12, faces={'north': 'hole', 'south': 'soft'}),
        *ring('bell_rim', 8, cy, 2, 4, 14, 'brass'),
    ]
    for i, x in enumerate((4, 7.5, 11)):
        bell_boxes.append(Box(f'grille_v{i}', (x, 3, 2.5), (x + 1, 15, 3.5), 'iron', axis='y',
                              faces={'north': 'grillebar'}, skip=('up', 'down')))
    bell = Group('bell', (8, cy, 0), 'bell', 'bell', boxes=[_foghorn_front(b) for b in bell_boxes],
                 locators=[Locator('emitter_mouth', (8, cy, -16), (0, 0, -1),
                                   '2 px ahead of the rim, front face of the front block (condensation ring / shock wave)')],
                 motion='heavy slow vibration: rotation about X/Y + recoil translation +Z (pivot = neck joint, block seam)',
                 motion_range='recoil +0.5 px on attack; wobble +-0.6 deg at 4-6 Hz; scale 1.00..1.02')
    piston = Group('piston', (15, 10, 5), 'piston', 'actuator', boxes=[
        Box('piston_rod', (14.5, 9.5, 0), (15.5, 10.5, 6), 'chrome', axis='z',
            faces={'east': 'foghorn_rod', 'up': 'foghorn_glint', 'down': 'foghorn_shade'}),
        Box('piston_head', (14, 9, -1), (16, 11, 0), 'brass', faces={'north': 'rivets'}),
    ], motion='translation along +Z (recoil into the cylinder)',
        motion_range='0 rest -> +2 px recoiled (snap), return with damped spring')
    front_static = Group('cradle', (8, 0, -8), 'block_front', 'body', file_offset=(0, 0, 16), boxes=[_foghorn_front(b) for b in [
        Box('cradle_base', (2, 0, 5), (14, 2, 16), 'iron', skip=('south',)),
        # Keep the saddle below the 10 px flare throughout recoil and wobble.
        Box('cradle_saddle', (4, 1.625, 8), (12, 3.625, 10), 'iron', skip=('down',)),
    ]])
    body = Group('body', (8, cy, 8), 'block_back', 'body', boxes=[
        *octo('chamber', 8, cy, 3, 14, 12, 'iron', cut=4, side='foghorn_shell'),
        *front_band,
        *octo('rib_back', 8, cy, 12, 13, 14, 'brass', cut=4),
        *octo('diaphragm_cover', 8, cy, 14, 15, 10, 'brass', cut=4, back='foghorn_cover'),
        tube('diaphragm_boss', 8, cy, 15, 16, 4, 'copper', faces={'south': 'rivets'}),
        tube('chamber_flange', 8, cy, 1, 3, 8, 'brass', faces={'north': 'rivets'}),
        tube('chamber_neck', 8, cy, 0, 1, 7, 'iron'),
        Box('piston_cylinder', (14, 8.5, 5), (16, 11.5, 12), 'copper', axis='z', faces={'north': 'foghorn_inlet'}),
        Box('exhaust_port', (0, 10, 9.5), (2, 12, 11.5), 'copper', axis='x', faces={'west': 'mouth'}),
    ], children=[bell, piston],
        locators=[Locator('emitter_exhaust', (0, 11, 10.5), (-1, 0, 0), 'side exhaust port (release puff, west side)')])
    root = Group('root', (8, 0, 8), 'block_back', 'root', boxes=[
        Box('plinth', (2, 0, 0), (14, 2, 15), 'iron', skip=('north',)),
        Box('plinth_saddle', (4, 2, 3), (12, 3, 14), 'iron', skip=('up', 'down')),
    ], children=[body, front_static])
    for plate in (root.boxes[0], front_static.boxes[0]):
        plate.faces = {'up': 'foghorn_plate', 'east': 'foghorn_edge', 'west': 'foghorn_edge'}
    return _foghorn_display(Horn('ship_foghorn', root, {}, particle_mat='copper'))


def _foghorn_display(h):
    h.display = centered_display(h, {
        'gui': (GUI, None, [0, 0, 0], 15.0),
        'ground': ([0, 0, 0], 0.18, [0, 3, 0], None),
        'fixed': ([0, 90, 0], None, [0, 0, 0], 15.0),
        'head': ([0, 180, 0], None, [0, 10, 0], 15.0),
        'thirdperson_righthand': ([75, 45, 0], 0.25, [0, 2.5, 0], None),
        'thirdperson_lefthand': ([75, 45, 0], 0.25, [0, 2.5, 0], None),
        'firstperson_righthand': ([0, 45, 0], 0.25, [0, 0, 0], None),
        'firstperson_lefthand': ([0, 45, 0], 0.25, [0, 0, 0], None),
    })
    return h


# ============================================================== T1 bulb_horn
def _bulb_horn_rig():
    cy = 9
    bulb = Group('bulb', (8, cy, 12.5), 'bulb', 'actuator', boxes=[
        tube('bulb_ring', 8, cy, 10, 11, 3, 'brass', faces={'north': 'flat', 'south': 'flat'}),
        tube('bulb_neck', 8, cy, 11, 12, 4, 'rubber', faces={'north': 'soft', 'south': 'soft'}),
        tube('bulb_body', 8, cy, 12, 14, 5, 'rubber', faces={'north': 'dome', 'south': 'dome'}),
        tube('bulb_rear', 8, cy, 14, 15, 3, 'rubber', faces={'south': 'dome'}),
    ], motion='aggressive squash & stretch (scale Y/X/Z around bulb centre)',
        motion_range='squeeze scale Y 0.65, X/Z 1.20 -> damped elastic spring return')
    horn = Group('horn', (8, cy, 8), 'horn', 'bell', boxes=[
        tube('horn_throat', 8, cy, 6, 8, 2, 'copper'),
        tube('horn_collar', 8, cy, 5, 6, 3, 'brass', faces={'north': 'flat', 'south': 'flat'}),
        tube('horn_flare', 8, cy, 4, 5, 4, 'copper', faces={'north': 'hole'}),
        *ring('horn_mouth', 8, cy, 2, 4, 6, 'brass'),
    ], locators=[Locator('emitter_mouth', (8, cy, 2), (0, 0, -1), 'horn mouth (discrete air puff)')],
        motion='mouth dilation: scale X/Y around throat + slight Z pulse',
        motion_range='scale X/Y 1.00..1.10 on honk peak, elastic decay')
    body = Group('body', (8, cy, 12), 'block', 'body', boxes=[
        Box('bracket_arm', (7, 5, 8), (9, 6, 15), 'iron', axis='z'),
        Box('bracket_post', (7, 6, 8.5), (9, 8, 9.5), 'iron', axis='y'),
        Box('throat_clamp', (6.5, 7.5, 8), (9.5, 10.5, 10), 'andesite', axis='z', faces={'north': 'rivets'}),
    ], children=[horn, bulb])
    root = Group('root', (8, 6, 16), 'block', 'root', boxes=[
        Box('mount_plate', (6, 4, 15), (10, 8, 16), 'andesite', faces={'north': 'rivets'}),
    ], children=[body])
    h = Horn('bulb_horn', root, {}, particle_mat='brass')
    h.display = centered_display(h, {
        'gui': (GUI, None, [0, 0, 0], 13.5),
        'ground': ([0, 0, 0], 0.45, [0, 3, 0], None),
        'fixed': ([0, 0, 0], None, [0, 0, 0], 13.5),
        'head': ([0, 180, 0], 0.9, [0, 12, 0], None),
        'thirdperson_righthand': ([10, 135, 0], 0.65, [0, 3, 1], None),
        'thirdperson_lefthand': ([10, 135, 0], 0.65, [0, 3, 1], None),
        'firstperson_righthand': ([10, 135, 0], 0.9, [1, 3, 0], None),
        'firstperson_lefthand': ([10, 135, 0], 0.9, [1, 3, 0], None),
    })
    return h


def bulb_horn():
    h = _bulb_horn_rig()
    groups = {g.name: g for g, _ in h.groups()}
    parts = {b.name: b for g in groups.values() for b in g.boxes}
    for name in ('horn_throat', 'horn_flare'):
        part = parts[name]
        part.faces = {**(part.faces or {}), 'east': 'bulb_copper', 'west': 'bulb_copper',
                      'up': 'bulb_copper', 'down': 'bulb_copper'}
    # One reflection crosses the collar, the copper flare and the assembled lip.
    _brass_bell(groups['horn'].boxes, 8, 9, mouth=2)
    _brass_bell([parts['bulb_ring']], 8, 9, mouth=10)
    parts['bulb_body'].faces.update(east='bulb_shoulder', west='bulb_shoulder')
    # Keep the ferrule rigid. Its recessed spigot bridges the rubber's rebound.
    ferrule = parts['bulb_ring']
    groups['bulb'].boxes.remove(ferrule)
    groups['body'].boxes.extend([ferrule, tube('spigot', 8, 9, 10.5, 11.5, 2, 'brass')])
    return h


# ============================================================== T1 scooter_beep
def _scooter_beep_rig():
    cy = 9
    grille = Group('grille', (8, cy, 8.5), 'grille', 'actuator', boxes=[
        Box('grille_face', (6, cy - 2, 8), (10, cy + 2, 9), 'iron', faces={'north': 'vent'}),
        Box('grille_cap', (7, cy - 1, 7), (9, cy + 1, 8), 'brass', faces={'north': 'dome'}),
    ], locators=[Locator('emitter_grille', (8, cy, 7), (0, 0, -1), 'front grille centre (high-freq buzz arcs)')],
        motion='ultra-high-frequency vibration along Z + X/Y micro-buzz, dry stop',
        motion_range='move Z +-0.12 px, scale X/Y 1.00..1.03 at ~38 Hz; dry snap to 0 on release')
    disc = Group('disc', (8, cy, 11), 'disc', 'bell', boxes=[
        *octo('disc_shell', 8, cy, 9, 11, 6, 'iron', cut=2, front='hole'),
        Box('bezel_top', (6, cy + 2, 8), (10, cy + 3, 9), 'chrome', axis='z', faces={'north': 'flat'}),
        Box('bezel_bot', (6, cy - 3, 8), (10, cy - 2, 9), 'chrome', axis='z', faces={'north': 'flat'}),
        Box('bezel_w', (5, cy - 2, 8), (6, cy + 2, 9), 'chrome', axis='z', faces={'north': 'flat'}, skip=('up', 'down')),
        Box('bezel_e', (10, cy - 2, 8), (11, cy + 2, 9), 'chrome', axis='z', faces={'north': 'flat'}, skip=('up', 'down')),
    ], children=[grille],
        motion='crisp forward push along -Z on attack',
        motion_range='move -Z 0.4 px on attack, holds slightly forward in loop, snaps back dry on release')
    body = Group('body', (8, 7, 13), 'block', 'body', boxes=[
        Box('stem_h', (7, 4, 12), (9, 6, 15), 'iron', axis='z'),
        Box('stem_v', (7, 6, 12), (9, 10, 14), 'iron', axis='y'),
        tube('coil_cup', 8, cy, 11, 13, 4, 'copper'),
        Box('coil_nut', (7.5, cy - 0.5, 14), (8.5, cy + 0.5, 15), 'brass'),
    ], children=[disc])
    root = Group('root', (8, 5, 16), 'block', 'root', boxes=[
        Box('mount_plate', (6, 3, 15), (10, 7, 16), 'andesite', faces={'north': 'rivets'}),
    ], children=[body])
    h = Horn('scooter_beep', root, {}, particle_mat='chrome')
    h.display = centered_display(h, BLOCKY_DISPLAY)
    return h


def scooter_beep():
    h = _scooter_beep_rig()
    boxes = {b.name: b for group, _ in h.groups() for b in group.boxes}
    # Keep the coil seated inside the disc through its 0.4 px attack.
    body = next(g for g, _ in h.groups() if g.name == 'body')
    body.boxes.append(tube('coil_seat', 8, 9, 10.5, 11.5, 3, 'iron', skip=('north', 'south')))
    # Recess the vibrating face beyond its 0.12 px stroke. Keep the cap at the emitter.
    boxes['grille_face'].frm = (6, 7, 8.1875)
    boxes['grille_face'].to = (10, 11, 9.1875)
    boxes['grille_face'].skip = ('south', 'east', 'west', 'up', 'down')
    boxes['grille_face'].faces = {'north': 'scooter_slots'}
    boxes['grille_cap'].to = (9, 10, 9)
    boxes['grille_cap'].skip = ('south',)
    for side in ('top', 'bot', 'w', 'e'):
        rim = boxes['bezel_' + side]
        rim.faces = {'north': 'scooter_' + side}
        rim.axis = None
        # The stepped corners are exposed. Shade the inner lip against the grille.
        rim.skip = ()
        inner = {'top': 'down', 'bot': 'up', 'w': 'east', 'e': 'west'}
        rim.faces[inner[side]] = 'scooter_inner'
    return h


# ============================================================== T2 car_dual_horn
def _car_dual_horn_rig():
    shell_low = Group('shell_low', (7, 6, 13), 'shell_low', 'bell', boxes=[
        Box('y_arm_low', (3, 5, 12), (7, 7, 13), 'iron', axis='x'),
        Box('low_drum', (1, 7, 8), (6, 12, 13), 'iron', faces={'west': 'rivets', 'east': 'rivets'}),
        Box('low_cap_w', (0, 8, 9), (1, 11, 12), 'brass', faces={'west': 'dome'}),
        Box('low_cap_e', (6, 8, 9), (7, 11, 12), 'copper'),
        Box('low_neck', (1.5, 5, 6), (5.5, 9, 8), 'iron', axis='z', faces={'north': 'hole'}),
        *ring('low_mouth', 3.5, 7, 4, 6, 5, 'copper'),
    ], locators=[Locator('emitter_low', (3.5, 7, 4), (0, 0, -1), 'low-tone snail mouth')],
        motion='Y-bracket outward splay (+2 deg about Y) + wide slow vibration',
        motion_range='rotY +2 deg on attack; slow wide wobble +-1.2 deg at ~6-8 Hz')
    shell_high = Group('shell_high', (9, 6, 13), 'shell_high', 'bell', boxes=[
        Box('y_arm_high', (9, 5, 12), (13, 7, 13), 'iron', axis='x'),
        Box('high_drum', (10, 7, 9), (14, 11, 13), 'iron', faces={'east': 'rivets', 'west': 'rivets'}),
        Box('high_cap_e', (14, 8, 10), (15, 10, 12), 'brass', faces={'east': 'dome'}),
        Box('high_cap_w', (9, 8, 10), (10, 10, 12), 'copper'),
        Box('high_neck', (10.5, 6, 7), (13.5, 9, 9), 'iron', axis='z', faces={'north': 'hole'}),
        *ring('high_mouth', 12, 7.5, 5, 7, 4, 'copper'),
    ], locators=[Locator('emitter_high', (12, 7.5, 5), (0, 0, -1), 'high-tone snail mouth')],
        motion='Y-bracket outward splay (-2 deg about Y) + fast fine out-of-phase vibration',
        motion_range='rotY -2 deg on attack; fast fine wobble +-0.7 deg at ~14-17 Hz')
    body = Group('body', (8, 6, 14), 'block', 'body', boxes=[
        Box('y_stem', (7, 5, 13), (9, 7, 15), 'iron', axis='z'),
        Box('relay_box', (6.5, 7, 13), (9.5, 9, 15), 'copper', faces={'north': 'rivets'}),
        Box('relay_post', (7.5, 9, 13.5), (8.5, 10, 14.5), 'brass'),
    ], children=[shell_low, shell_high])
    root = Group('root', (8, 6, 16), 'block', 'root', boxes=[
        Box('mount_plate', (5, 3, 15), (11, 9, 16), 'andesite', faces={'north': 'rivets', 'south': 'rivets'}),
    ], children=[body])
    h = Horn('car_dual_horn', root, {}, particle_mat='copper')
    h.display = centered_display(h, BLOCKY_DISPLAY)
    return h


def car_dual_horn():
    h = _car_dual_horn_rig()
    groups = {g.name: g for g, _ in h.groups()}
    boxes = {b.name: b for g in groups.values() for b in g.boxes}
    # Seat both forks on a common axle. Its ends remain buried as the shells splay.
    boxes['y_stem'].frm = (7, 5, 11)
    groups['body'].boxes.append(Box('fork_axle', (6, 5.5, 11.5), (10, 6.5, 12.5), 'iron',
                                     skip=('east', 'west')))
    for tone, inside, outside in [('low', 'east', 'west'), ('high', 'west', 'east')]:
        shell = groups['shell_' + tone]
        arm = boxes['y_arm_' + tone]
        arm.frm = (arm.frm[0], 5, 11)
        arm.axis = None
        # Replace the inner copper cap with a painted hub. Step the back of the
        # scroll once, keeping the original neck, pivot, brass boss and outlet.
        shell.boxes.remove(boxes[tone + '_cap_' + inside[0]])
        drum = boxes[tone + '_drum']
        x, y, z = drum.frm
        end_x, top, back = drum.to
        drum.to = (end_x, top - 1, back)
        drum.faces = {inside: 'snail_hub', outside: 'snail_scroll',
                      'north': 'snail_front', 'up': 'snail_back'}
        shell.boxes.append(Box(tone + '_crown', (x, top - 1, z), (end_x, top, back - 1), 'iron',
                               faces={inside: 'snail_crown', outside: 'snail_crown',
                                      'north': 'snail_crown', 'up': 'snail_top'}, skip=('down',)))
        neck = boxes[tone + '_neck']
        neck.axis = None
        neck.faces.update({side: 'snail_neck' for side in ('east', 'west', 'up', 'down')})
        for side, inner in [('top', 'down'), ('bottom', 'up'), ('west', 'east'), ('east', 'west')]:
            bar = boxes[tone + '_mouth_' + side]
            bar.axis = None
            bar.faces = {'north': 'snail_rim_' + side, inner: 'snail_inner'}
            for face in ('up', 'down', 'west', 'east'):
                if face != inner and face not in bar.skip:
                    bar.faces[face] = 'snail_edge_' + side
    return h


# ============================================================== T2 brass_bugle
def _brass_bugle_rig():
    bell = Group('bell', (8, 10, 6), 'bell', 'bell', boxes=[
        tube('bell_throat', 8, 10, 5, 6, 3, 'brass'),
        tube('bell_collar', 8, 10, 4, 5, 4, 'copper', faces={'north': 'flat', 'south': 'flat'}),
        tube('bell_flare', 8, 10, 3, 4, 6, 'brass', faces={'north': 'hole'}),
        *ring('bell_mouth', 8, 10, 1, 3, 8, 'brass'),
    ], locators=[Locator('emitter_mouth', (8, 10, 1), (0, 0, -1), 'wide brass bugle mouth')],
        motion='delayed expansion wave arriving from loop (+3% scale) + loop pulse',
        motion_range='scale X/Y/Z 1.00..1.045 lagged ~2 ticks behind loop, continuous pulse in sustain')
    loop = Group('loop', (8, 8, 12), 'loop', 'bell', boxes=[
        Box('loop_rear_bend', (7, 5, 11), (9, 11, 13), 'brass', axis='y'),
        Box('loop_bottom', (7, 3, 6), (9, 5, 13), 'brass', axis='z'),
        Box('loop_band_bot', (6.5, 2.5, 8.5), (9.5, 5.5, 9.5), 'copper', axis='z', faces={'north': 'flat', 'south': 'flat'}),
        Box('loop_front_bend', (7, 5, 6), (9, 9, 8), 'brass', axis='y'),
        Box('loop_upper_pipe', (7, 9, 6), (9, 11, 11), 'brass', axis='z'),
        Box('valve_boss', (9, 9, 11), (10, 11, 13), 'copper'),
    ], children=[bell],
        motion='expansion wave (+3% scale) starting from valve through the coil',
        motion_range='scale 1.00..1.03 on attack wave + subtle harmonic pulse in loop')
    valve = Group('valve', (10.5, 10, 12), 'valve', 'actuator', boxes=[
        Box('valve_shaft', (10, 9.5, 11.5), (12, 10.5, 12.5), 'iron', axis='x'),
        Box('valve_lever', (11, 9.5, 9.5), (12, 10.5, 11.5), 'brass', axis='z'),
        Box('valve_handle_top', (11, 10.5, 8.5), (12, 11.5, 9.5), 'copper'),
        Box('valve_handle_bot', (11, 8.5, 8.5), (12, 9.5, 9.5), 'copper'),
        Box('valve_handle_h', (10.5, 9.5, 8.5), (12.5, 10.5, 9.5), 'copper'),
    ], motion='rotation about X (side rotary valve opens +35 deg)',
        motion_range='0 deg closed -> +35 deg open on attack, trembles in loop, fast snap close on release')
    body = Group('body', (8, 8, 14), 'block', 'body', boxes=[
        Box('mount_clamp', (6.5, 6.5, 13), (9.5, 9.5, 15), 'iron', axis='z', faces={'north': 'rivets'}),
        Box('inlet_pipe', (7, 1, 13), (9, 6, 15), 'copper', axis='y'),
        Box('inlet_flange', (6, 0, 12.5), (10, 1, 15.5), 'copper'),
    ], children=[loop, valve])
    root = Group('root', (8, 8, 16), 'block', 'root', boxes=[
        Box('mount_plate', (5, 3, 15), (11, 13, 16), 'andesite', faces={'north': 'rivets', 'south': 'rivets'}),
    ], children=[body])
    h = Horn('brass_bugle', root, {}, particle_mat='brass')
    h.display = centered_display(h, BLOCKY_DISPLAY)
    return h


def brass_bugle():
    h = _brass_bugle_rig()
    groups = {g.name: g for g, _ in h.groups()}
    _chrome_trumpet(groups['bell'].boxes, 'bell_')
    _brass_bell(groups['bell'].boxes, 8, 10, mouth=1)
    loop = groups['loop']
    for b in loop.boxes:
        if b.name == 'loop_upper_pipe':
            # The painted ferrule takes one texel at the centre of the 5 px run.
            b.faces = dict(east='bugle_pipe', west='bugle_pipe', up='bugle_top', down='bugle_bottom',
                           north='klaxon_side', south='klaxon_side')
        elif b.name in ('loop_front_bend', 'loop_rear_bend', 'loop_bottom'):
            _brass_pipe(b)
    return h


# ============================================================== T3 diesel_train_horn
def _k5la_chime(idx, cx, cy, z_root, z_mouth, facing_north=True):
    """One Nathan K5LA chime bell pointing north (-Z) or south (+Z)."""
    name = f'chime_{idx}'
    if facing_north:
        zm = z_mouth
        boxes = [
            tube(f'{name}_tube', cx, cy, zm + 3, z_root - 1, 2, 'iron'),
            tube(f'{name}_band', cx, cy, z_root - 1, z_root, 3, 'brass', faces={'north': 'flat', 'south': 'flat'}),
            tube(f'{name}_flare', cx, cy, zm + 2, zm + 3, 3, 'iron', faces={'north': 'hole'}),
            *ring(f'{name}_mouth', cx, cy, zm, zm + 2, 4, 'brass', face_dir='north'),
        ]
        loc = Locator(f'emitter_{idx}', (cx, cy, zm), (0, 0, -1), f'front chime {idx} mouth (forward blast)')
    else:
        zm = z_mouth
        z_band0 = zm - 4
        boxes = [
            Box(f'{name}_riser', (cx - 1, 9, z_band0 - 1), (cx + 1, cy - 1, z_band0), 'iron', axis='y'),
            tube(f'{name}_tube', cx, cy, z_band0 - 1, z_band0, 2, 'iron'),
            tube(f'{name}_band', cx, cy, z_band0, zm - 3, 3, 'brass', faces={'north': 'flat', 'south': 'flat'}),
            tube(f'{name}_flare', cx, cy, zm - 3, zm - 2, 3, 'iron', faces={'south': 'hole'}),
            *ring(f'{name}_mouth', cx, cy, zm - 2, zm, 4, 'brass', face_dir='south'),
        ]
        loc = Locator(f'emitter_{idx}', (cx, cy, zm), (0, 0, 1), f'rear chime {idx} mouth (backward blast)')
    return Group(name, (cx, cy, z_root), name, 'bell', boxes=boxes, locators=[loc],
                 motion='individual resonance jitter proportional to bell length (rotX/Y + micro move)',
                 motion_range='rot +-0.8 deg, move +-0.12 px; chime 1 slowest -> chime 5 fastest')


def _diesel_train_horn_rig():
    c1 = _k5la_chime(1, 3, 8, 8, 0, facing_north=True)
    c2 = _k5la_chime(2, 8, 8, 8, 1, facing_north=True)
    c3 = _k5la_chime(3, 13, 8, 8, 3, facing_north=True)
    c4 = _k5la_chime(4, 5, 12, 10, 14, facing_north=False)
    c5 = _k5la_chime(5, 11, 12, 10, 13, facing_north=False)
    manifold = Group('manifold', (8, 7.5, 10), 'manifold', 'body', boxes=[
        Box('manifold_flange', (5, 5, 9), (11, 6, 11), 'brass'),
        Box('manifold_bar', (1, 6, 8), (15, 9, 11), 'iron',
            faces={'north': 'rivets', 'south': 'rivets', 'up': 'rivet_row'}),
    ], children=[c1, c2, c3, c4, c5],
        motion='solid structural recoil along +Z on attack (carries all 5 chimes)',
        motion_range='move +Z 1.5 px on attack, settles with heavy damped spring')
    body = Group('body', (8, 4, 12), 'block', 'body', boxes=[
        Box('mount_bracket', (4, 2, 8), (12, 5, 15), 'iron', faces={'up': 'rivets', 'east': 'rivets', 'west': 'rivets'}),
        Box('air_pipe', (7, 0, 10), (9, 2, 14), 'copper', axis='z'),
    ], children=[manifold])
    root = Group('root', (8, 4, 16), 'block', 'root', boxes=[
        Box('mount_plate', (2, 1, 15), (14, 6, 16), 'andesite', faces={'north': 'rivets', 'south': 'rivets'}),
    ], children=[body])
    h = Horn('diesel_train_horn', root, {}, particle_mat='iron')
    h.display = centered_display(h, BLOCKY_DISPLAY)
    return h


def diesel_train_horn():
    h = _diesel_train_horn_rig()
    groups = {g.name: g for g, _ in h.groups()}
    for i in range(1, 6):
        name = f'chime_{i}'
        bells = groups[name].boxes
        parts = {b.name.removeprefix(name + '_'): b for b in bells}
        band, flare = parts['band'], parts['flare']
        if i > 3:
            # Both rear ferrules already have the same section as the flare.
            flare.frm = band.frm
            bells.remove(band)
            # Keep both vibrating risers seated. The short elbow also clears
            # the manifold's front face at Z=8 to avoid coplanar surfaces.
            riser = parts['riser']
            riser.frm = (riser.frm[0], 8.75, max(riser.frm[2], 8.125))
            riser.crop_uv = True
            if i == 5:
                parts['tube'].frm = (*parts['tube'].frm[:2], 8.125)
                parts['tube'].crop_uv = True
        else:
            band.mat = 'iron'
            band.faces = dict(north='klaxon_side', south='klaxon_side', up='klaxon_crown',
                              down='klaxon_bot', east='klaxon_side', west='klaxon_side')
        _chrome_trumpet(bells, name + '_')
        if i > 3:
            flare.faces['south'], flare.faces['north'] = 'hole', 'klaxon_side'
        cx, cy, _ = groups[name].pivot
        _brass_bell(bells, cx, cy, mouth=groups[name].locators[0].pos[2])
    bar = next(b for b in groups['manifold'].boxes if b.name == 'manifold_bar')
    bar.faces = dict(north='klaxon_side', south='klaxon_side', up='klaxon_crown')
    return h


# ============================================================== T3 steam_chime_whistle
def _steam_chime_whistle_rig():
    chimes = Group('chimes', (8, 8, 10), 'chimes', 'bell', boxes=[
        # Pipe 1 (tallest/deepest, top-center)
        tube('pipe_low_slit', 8, 9.5, 8, 10, 3, 'copper', faces={'up': 'slit', 'east': 'slit', 'west': 'slit'}),
        tube('pipe_low_body', 8, 9.5, 1, 8, 3, 'brass'),
        tube('pipe_low_cap', 8, 9.5, 0, 1, 4, 'copper', faces={'north': 'dome'}),
        # Pipe 2 (medium, bottom-left)
        tube('pipe_mid_slit', 6, 6.5, 8, 10, 3, 'copper', faces={'down': 'slit', 'west': 'slit'}),
        tube('pipe_mid_body', 6, 6.5, 3, 8, 3, 'brass'),
        tube('pipe_mid_cap', 6, 6.5, 2, 3, 4, 'copper', faces={'north': 'dome'}),
        # Pipe 3 (shortest/high, bottom-right)
        tube('pipe_high_slit', 10, 6.5, 8, 10, 3, 'copper', faces={'down': 'slit', 'east': 'slit'}),
        tube('pipe_high_body', 10, 6.5, 5, 8, 3, 'brass'),
        tube('pipe_high_cap', 10, 6.5, 4, 5, 4, 'copper', faces={'north': 'dome'}),
        # Central brass tie-column
        Box('center_rod', (7.5, 6, 5), (8.5, 8, 10), 'iron', axis='z'),
    ], locators=[
        Locator('emitter_chime_1', (8, 11, 9), (0, 0.35, -0.94), 'top chamber labium slit (dense steam column)'),
        Locator('emitter_chime_2', (4.5, 6.5, 9), (-0.35, -0.2, -0.91), 'left chamber labium slit (dense steam column)'),
        Locator('emitter_chime_3', (11.5, 6.5, 9), (0.35, -0.2, -0.91), 'right chamber labium slit (dense steam column)'),
    ], motion='steam resonance vibration: micro scale pulse + axial pressure lift (-Z)',
        motion_range='move -Z 0.25 px under steam pressure, scale X/Y 1.00..1.03, wobble +-0.7 deg')
    valve_arm = Group('valve_arm', (13.5, 8, 13), 'valve_arm', 'actuator', boxes=[
        Box('valve_pivot', (13, 7, 12), (14, 9, 14), 'iron'),
        Box('valve_lever', (13, 8, 8), (14, 9, 12), 'brass', axis='z'),
        Box('valve_knob', (13, 7, 7), (15, 9, 8), 'copper'),
    ], motion='rotation about X under tension (lever pulls down/back)',
        motion_range='0 deg closed -> -32 deg pulled under steam tension, shudders +-1.5 deg, snaps back on release')
    valve_spring = Group('valve_spring', (13.5, 11, 11.5), 'valve_spring', 'actuator', boxes=[
        Box('spring_coil', (13, 9, 11), (14, 11, 12), 'chrome', axis='y',
            faces={'east': 'coil', 'west': 'coil', 'north': 'coil', 'south': 'coil'}),
    ], motion='scale Y stretching as the valve arm pulls down',
        motion_range='scale Y 1.00..1.35 synced to valve_arm angle')
    body = Group('body', (8, 8, 13), 'block', 'body', boxes=[
        *octo('steam_chest', 8, 8, 12, 15, 6, 'iron', cut=2, side='rivet_row'),
        *octo('steam_bowl', 8, 8, 10, 12, 8, 'brass', cut=2, front='flat'),
        Box('valve_chest', (11, 6, 12), (13, 10, 15), 'copper', faces={'east': 'rivets'}),
        Box('spring_anchor', (11, 11, 11), (14, 12, 12), 'iron'),
    ], children=[chimes, valve_arm, valve_spring],
        locators=[Locator('emitter_relief', (13, 8, 13.5), (1, 0, 0), 'side valve chest (final relief steam puff)')])
    root = Group('root', (8, 8, 16), 'block', 'root', boxes=[
        Box('base_flange', (4, 4, 15), (12, 12, 16), 'copper', faces={'north': 'rivets'}),
    ], children=[body])
    h = Horn('steam_chime_whistle', root, {}, particle_mat='brass')
    h.display = centered_display(h, BLOCKY_DISPLAY | UPRIGHT_GUI)
    return h


def steam_chime_whistle():
    h = _steam_chime_whistle_rig()
    groups = {g.name: g for g, _ in h.groups()}
    pipes = groups['chimes'].boxes
    for b in list(pipes):
        if b.name.endswith('_slit'):
            # Inset the moving seat to clear the coplanar bottom of the bowl at Y=5.
            # Leave the 3x2 labium and its texels untouched.
            x, y, _ = b.frm
            pipes.append(Box(b.name.replace('_slit', '_seat'), (x+.125, y+.125, 10),
                             (x+2.875, y+2.875, 10.5), 'copper', crop_uv=True,
                             faces={d: 'klaxon_inner' for d in ('up', 'down', 'east', 'west')},
                             skip=('north', 'south')))
        elif b.name == 'center_rod':
            b.to = (*b.to[:2], 10.5)
            b.crop_uv = True
        elif b.name.endswith('_body'):
            # The copper cap shades the first row of its pipe.
            cap = b.frm[2]
            _brass_bell([b], (b.frm[0] + b.to[0]) / 2, (b.frm[1] + b.to[1]) / 2, mouth=cap, contact=cap)
    _brass_bell([b for b in groups['body'].boxes if b.name.startswith('steam_bowl')], 8, 8, mouth=10, size=(4, 4))
    knob = next(b for b in groups['valve_arm'].boxes if b.name == 'valve_knob')
    knob.faces = dict(down='klaxon_inner')
    return h


# ============================================================== T4 airship_tyfon
def _airship_tyfon_rig():
    cy = 9

    def _tyfon_bell(side, cx):
        sides = dict(up='klaxon_top', down='klaxon_bot', west='klaxon_side', east='klaxon_side')
        boxes = [
            # A narrower sliding neck stays inside the fixed 4 px socket on the return stroke.
            tube(f'{side}_neck', cx, cy, -3, 0.75, 3, 'iron', faces=sides, crop_uv=True),
            tube(f'{side}_band', cx, cy, -4, -3, 5, 'copper', faces={'north': 'flat', 'south': 'flat'}),
            tube(f'{side}_flare_5', cx, cy, -7, -4, 5, 'brass'),
            tube(f'{side}_flare_6', cx, cy, -11, -7, 6, 'brass'),
            tube(f'{side}_flare_7', cx, cy, -14, -11, 7, 'copper', faces={'north': 'hole'}),
            *ring(f'{side}_rim', cx, cy, -16, -14, 7, 'brass'),
        ]
        _brass_bell(boxes, cx, cy, mouth=-16, rim='_rim_')
        return Group(f'bell_{side}', (cx, cy, 0), f'bell_{side}', 'bell', boxes=boxes,
                     locators=[Locator(f'emitter_{side}', (cx, cy, -16), (0, 0, -1),
                                       f'{side} giant resonator mouth (alternating condensation rings)')],
                     motion='heavy alternating acoustic recoil + slow resonance breathing',
                     motion_range='recoil +0.4 px Z on attack, scale X/Y 1.00..1.025 out-of-phase between bells')

    bell_left = _tyfon_bell('left', 4)
    bell_right = _tyfon_bell('right', 12)
    needle = Group('needle', (15.5, cy, 8), 'needle', 'actuator', boxes=[
        Box('needle_hub', (15, cy - 0.5, 7.5), (16, cy + 0.5, 8.5), 'iron', rot=('x', -45, (15.5, cy, 8))),
        Box('needle_hand', (15, cy - 2.5, 7.5), (16, cy - 0.5, 8.5), 'crimson', rot=('x', -45, (15.5, cy, 8))),
    ], motion='rotation about X across the east manometer dial (negative = clockwise into red zone)',
        motion_range='0 deg rest (bottom-left) -> -175 deg red zone (overshoot -190), trembles +-8 deg in loop')
    valve = Group('valve', (1, cy, 8), 'valve', 'actuator', boxes=[
        Box('bleed_cap', (0, cy - 1, 7), (1, cy + 1, 9), 'copper', faces={'west': 'rivets'}),
    ], motion='translation along -X (side pressure-relief pop on release)',
        motion_range='0 rest -> -1.2 px outward on pressure drop, damped spring return')
    front_static = Group('cradle', (8, 0, -8), 'block_front', 'body', file_offset=(0, 0, 16), boxes=[
        Box('cradle_base', (1, 0, -14), (15, 2, -1), 'iron', faces={'north': 'rivets'}),
        Box('cradle_saddle_l', (2, 2, -10), (6, 6.25, -8), 'andesite', crop_uv=True),
        Box('cradle_saddle_r', (10, 2, -10), (14, 6.25, -8), 'andesite', crop_uv=True),
        Box('cradle_bridge', (6, 2, -10), (10, 4, -8), 'brass'),
    ])
    body = Group('body', (8, cy, 8), 'block_back', 'body', boxes=[
        Box('manifold_tank', (2, 4, 2), (14, 13, 14), 'copper',
            faces={'up': 'rivet_row', 'east': 'rivet_row', 'west': 'rivet_row'}),
        Box('band_front', (1.5, 3.5, 3), (14.5, 13.5, 4), 'brass'),
        Box('band_rear', (1.5, 3.5, 12), (14.5, 13.5, 13), 'brass'),
        Box('top_dome', (5, 13, 5), (11, 15, 11), 'brass', faces={'up': 'dome'}),
        Box('top_finial', (7, 15, 7), (9, 16, 9), 'copper'),
        Box('rear_plate', (4, 6, 14), (12, 12, 15), 'brass', faces={'south': 'rivets'}),
        Box('rear_boss', (6, 7, 15), (10, 11, 16), 'iron', faces={'south': 'rivets'}),
        Box('gauge_case', (14, cy - 3, 5), (15, cy + 3, 11), 'brass', faces={'east': 'gauge'}),
        Box('bleed_boss', (1, cy - 2, 6), (2, cy + 2, 10), 'brass', faces={'west': 'mouth'}),
        tube('neck_l', 4, cy, 0, 2, 4, 'iron'),
        tube('neck_r', 12, cy, 0, 2, 4, 'iron'),
    ], children=[bell_left, bell_right, needle, valve],
        locators=[Locator('emitter_bleed', (0, cy, 8), (-1, 0, 0), 'west bleed valve (fine jet on pressure drop)')])
    root = Group('root', (8, 0, 8), 'block_back', 'root', boxes=[
        Box('plinth_base', (1, 0, 1), (15, 2, 15), 'iron',
            faces={'north': 'rivets', 'south': 'rivets', 'east': 'rivets', 'west': 'rivets'}),
        Box('plinth_legs', (3, 2, 4), (13, 4, 12), 'andesite', faces={'east': 'rivets', 'west': 'rivets'}),
    ], children=[body, front_static])
    h = Horn('airship_tyfon', root, {}, particle_mat='brass')
    h.display = centered_display(h, {
        'gui': (GUI, None, [0, 0, 0], 15.0),
        'ground': ([0, 0, 0], 0.18, [0, 3, 0], None),
        'fixed': ([0, 90, 0], None, [0, 0, 0], 15.0),
        'head': ([0, 180, 0], None, [0, 10, 0], 15.0),
        'thirdperson_righthand': ([75, 45, 0], 0.25, [0, 2.5, 0], None),
        'thirdperson_lefthand': ([75, 45, 0], 0.25, [0, 2.5, 0], None),
        'firstperson_righthand': ([0, 45, 0], 0.25, [0, 0, 0], None),
        'firstperson_lefthand': ([0, 45, 0], 0.25, [0, 0, 0], None),
    })
    return h


# ============================================================== T4 submarine_klaxon
def _submarine_klaxon_rig():
    lamp = Group('lamp', (8, 13.5, 9), 'lamp', 'actuator', boxes=[
        Box('lamp_core', (6.5, 12, 7.5), (9.5, 15, 10.5), 'crimson',
            faces={d: 'beacon' for d in ('north', 'south', 'east', 'west', 'up', 'down')}),
        Box('lamp_reflector', (6, 12.5, 8.5), (10, 14.5, 9.5), 'brass'),
    ], motion='continuous Y rotation + fullbright emissive when sounding',
        motion_range='rotY 420 deg/s while active (decelerates on release); fullbright light override when active')
    louver_top = Group('louver_top', (8, 9.5, 3.5), 'louver_top', 'actuator', boxes=[
        Box('louver_top_blade', (3, 7.5, 3), (13, 9.5, 4), 'andesite', faces={'north': 'louver'}),
    ], motion='rotation about X (top hinge; positive swings louver open)',
        motion_range='0 deg closed -> +50 deg open synced to rhythmic dive pulse')
    louver_mid = Group('louver_mid', (8, 7.5, 3.5), 'louver_mid', 'actuator', boxes=[
        Box('louver_mid_blade', (3, 5.5, 3), (13, 7.5, 4), 'andesite', faces={'north': 'louver'}),
    ], motion='rotation about X (top hinge; positive swings louver open)',
        motion_range='0 deg closed -> +50 deg open synced to rhythmic dive pulse')
    louver_bot = Group('louver_bot', (8, 5.5, 3.5), 'louver_bot', 'actuator', boxes=[
        Box('louver_bot_blade', (3, 3.5, 3), (13, 5.5, 4), 'andesite', faces={'north': 'louver'}),
    ], motion='rotation about X (top hinge; positive swings louver open)',
        motion_range='0 deg closed -> +50 deg open synced to rhythmic dive pulse')
    cage = [
        Box('cage_post_w', (2, 2, 1), (3, 11, 2), 'iron', axis='y'),
        Box('cage_post_e', (13, 2, 1), (14, 11, 2), 'iron', axis='y'),
        Box('cage_bar_top', (3, 10, 1), (13, 11, 2), 'iron', axis='x'),
        Box('cage_bar_bot', (3, 2, 1), (13, 3, 2), 'iron', axis='x'),
        Box('cage_tie_tl', (2, 10, 2), (3, 11, 3), 'iron'),
        Box('cage_tie_tr', (13, 10, 2), (14, 11, 3), 'iron'),
        Box('cage_tie_bl', (2, 2, 2), (3, 3, 3), 'iron'),
        Box('cage_tie_br', (13, 2, 2), (14, 3, 3), 'iron'),
        Box('cage_guard_1', (5.5, 3, 1), (6.5, 10, 2), 'iron', axis='y', faces={'north': 'grillebar'}),
        Box('cage_guard_2', (9.5, 3, 1), (10.5, 10, 2), 'iron', axis='y', faces={'north': 'grillebar'}),
    ]
    beacon_cage = [
        Box('beacon_base', (5, 11, 6), (11, 12, 12), 'brass', faces={'up': 'rivets'}),
        Box('beacon_cap', (6, 15, 7), (10, 16, 11), 'iron', faces={'up': 'dome'}),
        Box('beacon_post_nw', (5, 12, 6), (6, 15, 7), 'brass', axis='y'),
        Box('beacon_post_ne', (10, 12, 6), (11, 15, 7), 'brass', axis='y'),
        Box('beacon_post_sw', (5, 12, 11), (6, 15, 12), 'brass', axis='y'),
        Box('beacon_post_se', (10, 12, 11), (11, 15, 12), 'brass', axis='y'),
    ]
    body = Group('body', (8, 6.5, 9), 'block', 'body', boxes=[
        Box('casing', (2, 2, 5), (14, 11, 14), 'iron',
            faces={'east': 'rivet_row', 'west': 'rivet_row', 'up': 'rivets', 'down': 'rivets'},
            skip=('north',)),
        Box('rib_front', (1.5, 1.5, 5), (14.5, 11.5, 6), 'copper'),
        Box('rib_rear', (1.5, 1.5, 12), (14.5, 11.5, 13), 'copper'),
        Box('speaker_back', (3, 3, 4), (13, 10, 5), 'interior', faces={'north': 'hole'}),
        Box('frame_top', (2, 10, 3), (14, 11, 5), 'brass'),
        Box('frame_bot', (2, 2, 3), (14, 3, 5), 'brass'),
        Box('frame_w', (2, 3, 3), (3, 10, 5), 'brass', skip=('up', 'down')),
        Box('frame_e', (13, 3, 3), (14, 10, 5), 'brass', skip=('up', 'down')),
        *cage,
        *beacon_cage,
    ], children=[lamp, louver_top, louver_mid, louver_bot],
        locators=[Locator('emitter_mouth', (8, 6.5, 1), (0, 0, -1),
                          'front louvered mouth (dive sound pulse / underwater bubble bursts)')])
    root = Group('root', (8, 6.5, 16), 'block', 'root', boxes=[
        Box('mount_flange', (1, 1, 14), (15, 12, 16), 'iron',
            faces={'north': 'rivets', 'south': 'rivets', 'east': 'rivets', 'west': 'rivets', 'up': 'rivets'}),
    ], children=[body])
    h = Horn('submarine_klaxon', root, {}, particle_mat='iron')
    h.display = centered_display(h, BLOCKY_DISPLAY)
    return h


def airship_tyfon():
    horn = _airship_tyfon_rig()
    for group in (horn.root, next(g for g, _ in horn.groups() if g.name == 'body')):
        for b in group.boxes:
            if b.name.startswith('plinth_'):
                b.faces = {'south': 'rivets'} if b.name == 'plinth_base' else {}
            elif b.name.startswith('band_') or b.name == 'gauge_case':
                centre = [(lo + hi) / 2 for lo, hi in zip(b.frm, b.to)]
                size = [(hi - lo) / 2 for lo, hi in zip(b.frm, b.to)]
                _brass_bell([b], *centre[:2], mouth=b.frm[2], size=size[:2])
    return horn


def submarine_klaxon():
    horn = _submarine_klaxon_rig()
    for b in horn.root.children[0].boxes:
        if b.name.startswith('cage_'):
            # Advance the grille and lengthen its four ties back to the stationary bezel.
            b.frm = (*b.frm[:2], b.frm[2] - 1)
            if not b.name.startswith('cage_tie_'):
                b.to = (*b.to[:2], b.to[2] - 1)
            b.axis = None
            b.faces = {'north': 'klaxon_side'}
        elif b.name == 'beacon_cap':
            b.frm, b.to = (5, 15, 6), (11, 16, 12)
        elif b.name == 'casing':
            b.faces = {'east': 'klaxon_side', 'west': 'klaxon_side'}
        elif b.name.startswith('frame_'):
            _brass_bell([b], 8, 6.5, mouth=3, size=(6, 4.5), rim='frame_')
        elif b.name.startswith('rib_'):
            b.faces = dict(up='klaxon_top', down='klaxon_bot', west='klaxon_side', east='klaxon_side',
                           north='klaxon_side')
        elif b.name == 'speaker_back':
            b.faces = {'north': 'klaxon_shadow'}
    horn.display = centered_display(horn, BLOCKY_DISPLAY)
    return horn


# ============================================================== T3 jericho_siren
# The ring stays behind the propeller, so its reflection is duller than a bell's.
_RING_SIDES = {d: (3.0, 2.2, 3.7) for d in ('up', 'down', 'east', 'west')}


def _satin(b, *skip):
    """Quiet vertical falloff shared by the plain metal parts."""
    b.faces = {**dict(up='klaxon_top', down='klaxon_bot', east='klaxon_side', west='klaxon_side',
                      north='klaxon_side', south='klaxon_side'), **(b.faces or {})}
    b.skip = (*b.skip, *skip)
    return b


def jericho_siren():
    # The whole shaft turns as one piece. Its rest angle is baked here, so the animator starts from zero.
    rest = ('z', 22.5, (8, 8, 2))
    # The propeller reaches half a block out of its own. Its texels are as large as it is, two pixels each.
    spin = [
        tube('spinner_nut', 8, 8, -2, 0, 4, 'copper', skip=('south',), texel=2),
        tube('hub', 8, 8, 0, 4, 8, 'iron', texel=2),
        tube('shaft', 8, 8, 4, 11, 2, 'copper', skip=('north', 'south')),
    ]
    for side, s in (('up', 1), ('down', -1)):
        def blade(name, x0, y0, z0, x1, y1, z1, mat, **kw):
            (xa, xb), (ya, yb) = sorted((8 + s * x0, 8 + s * x1)), sorted((8 + s * y0, 8 + s * y1))
            return Box(f'blade_{side}_{name}', (xa, ya, z0), (xb, yb, z1), mat, texel=2, **kw)
        root, tip = ('down', 'up') if s > 0 else ('up', 'down')
        # Two overlapping strips, one step apart in depth, read as a pitched blade.
        spin += [
            blade('face', -2, 4, 0, 4, 12, 2, 'andesite', skip=(root, tip)),
            blade('back', -4, 4, 2, 0, 12, 4, 'andesite', skip=(root,)),
            blade('tip', -2, 12, 0, 4, 14, 2, 'brass', skip=(root,)),
        ]
    for name, lo, hi, root in (('w', (4.75, 7.5), (7, 8.5), 'east'), ('e', (9, 7.5), (11.25, 8.5), 'west'),
                               ('s', (7.5, 4.75), (8.5, 7), 'up'), ('n', (7.5, 9), (8.5, 11.25), 'down')):
        spin.append(Box('impeller_' + name, (*lo, 8.75), (*hi, 10.25), 'copper', skip=(root,), crop_uv=True))
    for b in spin:
        b.rot = rest
        b.axis = None
        if b.mat == 'brass':
            b.faces = dict.fromkeys(('north', 'south', 'east', 'west', 'up', 'down'), 'klaxon_top')
        elif b.mat == 'andesite':
            # The strip nearest the front catches the light. The rear strip stays one step darker.
            front = b.name.endswith('face')
            w, h = face_size(b, 'north')
            lead = [3.9, 3.3, 3.0] if front else [2.6, 2.4]
            row = lead if 'up' in b.name else lead[::-1]
            b.faces = dict(north=tuple(tuple(row) for _ in range(int(h))),
                           south=tuple(tuple(2.7 for _ in range(int(w))) for _ in range(int(h))),
                           east='klaxon_side', west='klaxon_side', up='klaxon_top', down='klaxon_bot')
        else:
            _satin(b)
    propeller = Group('propeller', (8, 8, 2), 'propeller', 'actuator', boxes=spin,
                      motion='continuous rotation about Z',
                      motion_range='0 -> 256 RPM, with the pitch of the clip (times the pressure in Expressive) or, set to Speed, with the wind')

    rear = octo('drum_rear', 8, 8, 11, 13, 8, 'iron')
    ring_ = octo('drum_ring', 8, 8, 7, 8, 8, 'brass')
    nose = octo('nose', 8, 8, 5, 7, 6, 'iron')
    for b in rear:
        _satin(b).faces['north'] = 'klaxon_shadow'
    for b in ring_:
        b.faces = {'south': 'klaxon_shadow'}
    for b in nose:
        _satin(b, 'south')
    _brass_bell(ring_, 8, 8, mouth=99, size=(4, 4), sides=_RING_SIDES)
    bars = [_satin(tube(f'cage_bar_{i}', x, y, 8, 11, 1, 'iron', skip=('north', 'south')))
            for i, (x, y) in enumerate([(5, 5), (11, 5), (5, 11), (11, 11)])]
    body = Group('body', (8, 8, 10), 'block', 'body', boxes=[
        _satin(tube('neck', 8, 8, 13, 15, 6, 'iron'), 'north', 'south'), *rear, *bars, *ring_, *nose,
    ], children=[propeller], locators=[
        Locator('emitter_west', (4, 8, 9.5), (-1, 0, 0), 'west window (air thrown out by the impeller)'),
        Locator('emitter_east', (12, 8, 9.5), (1, 0, 0), 'east window (air thrown out by the impeller)')])
    root = Group('root', (8, 8, 16), 'block', 'root', boxes=[
        Box('mount_plate', (5, 4, 15), (11, 12, 16), 'andesite', faces={'north': 'rivets', 'south': 'rivets'}),
    ], children=[body])
    h = Horn('jericho_siren', root, {}, particle_mat='iron')
    h.display = centered_display(h, BLOCKY_DISPLAY)
    return h


# ============================================================== T3 upright whistles
# Drawn lying down like every other horn: the bells point north and stand up when placed on a floor.
# Standing up, all four sides are walls, so none of them is painted as an underside.
_UPRIGHT_SIDES = {'up': (3.5, 3.0, 4.7), 'down': (3.4, 2.9, 4.7), 'east': (3.5, 2.9, 5.0), 'west': (3.4, 2.8, 5.0)}


def _open_bowl(boxes, cx, r):
    """Dark well inside a one texel lip, painted across the split top of a bowl."""
    def well(x, y, z):
        dx, dy = abs(x - cx), abs(y - 8)
        inside = max(dx, dy) < r - 1 and dx + dy < 2 * r - 2
        return 0.0 if inside else 3.9 - 0.12 * (y - 8 + r)
    for b in boxes:
        tone_face(b, 'north', well)


def _whistle(name, cx, r, bowl, gap, top, bowl_mat='brass', crown=None, nut=False, tremble=0.7):
    """The fixed cup and the moving bell of a whistle. Heights are measured up from the mount.

    The bell hangs over the open bowl on a rod across the steam gap. It trembles as one piece, around the point where
    the rod enters the bowl. The rod goes half a pixel deeper than that, so it keeps contact when steam lifts the bell.
    r: half width. bowl: height of the bowl. gap: heights of the gap. top: height of the bell's shoulder.
    tremble: peak angle in degrees, the same as in UprightWhistleAnimator. Short bells swing further, so all tips move alike.
    """
    z = lambda height: 16 - height
    section = (lambda part, z0, z1, mat: [tube(f'{name}_{part}', cx, 8, z0, z1, 3, mat)]) if r == 1.5 else \
              (lambda part, z0, z1, mat: octo(f'{name}_{part}', cx, 8, z0, z1, 2 * r, mat))
    cup = section('bowl', z(gap[0]), z(bowl), bowl_mat)
    bell = section('bell', z(top), z(gap[1]), 'brass')
    for b in bell:
        b.faces = {'south': 'klaxon_shadow'}
    if crown:
        bell.append(tube(f'{name}_crown', cx, 8, z(top + 1), z(top), crown, 'brass', skip=('south',)))
    _brass_bell(bell, cx, 8, mouth=z(gap[1]), size=(r, r), sides=_UPRIGHT_SIDES)
    if crown:
        _brass_bell(bell[-1:], cx, 8, mouth=99, sides=_UPRIGHT_SIDES)
    if bowl_mat == 'brass':
        _brass_bell(cup, cx, 8, mouth=99, size=(r, r), sides=_UPRIGHT_SIDES)
    else:
        for b in cup:
            _satin(b)
    _open_bowl(cup, cx, r)
    width = 1 if r == 1.5 else 2
    rod = _satin(tube(f'{name}_rod', cx, 8, z(gap[1]), z(gap[0]), width, 'iron', skip=('north', 'south')))
    # Inset to clear the coplanar sides of a bowl as wide as its rod.
    seat = tube(f'{name}_seat', cx, 8, z(gap[0]), z(gap[0]) + 0.5, width - 0.25, 'iron', crop_uv=True,
                faces=dict.fromkeys(('up', 'down', 'east', 'west'), 'klaxon_inner'), skip=('north', 'south'))
    parts = [rod, seat, *bell]
    if nut:
        parts.append(_satin(tube(f'{name}_nut', cx, 8, z(top + 2), z(top + 1), 2, 'copper'), 'south'))
    return cup, Group(f'bell_{name}', (cx, 8, z(gap[0])), f'bell_{name}', 'bell', boxes=parts,
                      motion='steam resonance: tremble about X and Y, swell and axial lift (-Z)',
                      motion_range=f'0.25 px of lift, tremble +-{tremble:g} deg, scale X/Y 1.00..1.03')


def ocean_liner_whistle():
    whistles = [_whistle('mid', 1.5, 1.5, bowl=4, gap=(5, 7), top=12, bowl_mat='copper', crown=1, tremble=1),
                _whistle('low', 8, 3, bowl=4, gap=(5, 7), top=15, bowl_mat='copper', crown=4, tremble=0.75),
                _whistle('high', 14.5, 1.5, bowl=4, gap=(5, 7), top=10, bowl_mat='copper', crown=1, tremble=1.3)]
    lever = Group('lever', (8, 5.5, 13), 'lever', 'actuator', boxes=[
        _satin(Box('lever_arm', (7.5, 2, 12.5), (8.5, 6, 13.5), 'brass', skip=('up', 'down'))),
        _satin(Box('lever_grip', (7, 1, 12), (9, 2, 14), 'copper')),
    ], motion='rotation about X (grip pulled toward the deck)',
        motion_range='0 deg closed -> -20 deg while sounding, spring return')
    body = Group('body', (8, 8, 13), 'block', 'body', boxes=[
        tube('steam_chest', 8, 8, 12, 15, 4, 'copper', faces=dict.fromkeys(('up', 'down', 'east', 'west'), 'rivets')),
        _satin(Box('manifold', (0.5, 7, 12), (15.5, 9, 14), 'iron', crop_uv=True)),
        *(b for cup, _ in whistles for b in cup),
    ], children=[lever, *(bell for _, bell in whistles)], locators=[
        Locator('emitter_low_front', (8, 5, 10), (0, -0.9, -0.44), 'front of the low whistle gap (steam)'),
        Locator('emitter_low_back', (8, 11, 10), (0, 0.9, -0.44), 'back of the low whistle gap (steam)'),
        Locator('emitter_mid', (0, 8, 10), (-0.9, 0, -0.44), 'outer side of the mid whistle gap (steam)'),
        Locator('emitter_high', (16, 8, 10), (0.9, 0, -0.44), 'outer side of the high whistle gap (steam)')])
    root = Group('root', (8, 8, 16), 'block', 'root', boxes=[
        _satin(tube('deck_flange', 8, 8, 15, 16, 8, 'iron', faces={'north': 'foghorn_plate'})),
    ], children=[body])
    h = Horn('ocean_liner_whistle', root, {}, particle_mat='brass')
    h.display = centered_display(h, UPRIGHT_DISPLAY)
    return h


def british_whistle():
    lever = Group('lever', (9.5, 8, 14), 'lever', 'actuator', boxes=[
        _satin(Box('lever_arm', (9, 7.5, 11), (10, 8.5, 14.5), 'iron', skip=('north', 'south'), crop_uv=True)),
        _satin(Box('lever_grip', (9, 7, 10), (10, 9, 11), 'copper')),
    ], motion='rotation about X (grip pulled back along the boiler)',
        motion_range='0 deg closed -> 24 deg while sounding, spring return')
    low_cup, low = _whistle('low', 5, 3, bowl=4, gap=(5, 7), top=14, crown=4, nut=True, tremble=0.8)
    high_cup, high = _whistle('high', 13, 2, bowl=3, gap=(4, 6), top=11, crown=2, nut=True, tremble=1.1)
    feet = [tube('low_foot', 5, 8, 12, 14, 4, 'brass', skip=('north', 'south')),
            tube('high_foot', 13, 8, 13, 14, 2, 'brass', skip=('north', 'south'))]
    for b, cx in zip(feet, (5, 13)):
        _brass_bell([b], cx, 8, mouth=99, contact=12 if cx == 5 else 13, sides=_UPRIGHT_SIDES)
    body = Group('body', (8, 8, 14), 'block', 'body', boxes=[
        _satin(Box('steam_chest', (2, 6, 14), (14, 10, 15), 'iron')), *feet, *low_cup, *high_cup,
    ], children=[lever, low, high], locators=[
        Locator('emitter_low_front', (5, 5, 10), (0, -0.9, -0.44), 'front of the low whistle gap (steam)'),
        Locator('emitter_low_back', (5, 11, 10), (0, 0.9, -0.44), 'back of the low whistle gap (steam)'),
        Locator('emitter_high_front', (13, 6, 11), (0, -0.9, -0.44), 'front of the high whistle gap (steam)'),
        Locator('emitter_high_back', (13, 10, 11), (0, 0.9, -0.44), 'back of the high whistle gap (steam)')])
    root = Group('root', (8, 8, 16), 'block', 'root', boxes=[
        _satin(Box('mount_plate', (1, 4, 15), (15, 12, 16), 'copper', faces={'north': 'rivets'})),
    ], children=[body])
    h = Horn('british_whistle', root, {}, particle_mat='brass')
    h.display = centered_display(h, UPRIGHT_DISPLAY)
    return h


HORNS = {f.__name__: f for f in (
    bike_bell, bulb_horn, scooter_beep,
    klaxon_horn, car_dual_horn, brass_bugle,
    truck_airhorn, diesel_train_horn, steam_chime_whistle,
    ship_foghorn, airship_tyfon, submarine_klaxon,
    jericho_siren, ocean_liner_whistle, british_whistle,
)}
TWO_BLOCK_HORNS = {'ship_foghorn', 'airship_tyfon'}
HANDHELD_HORNS = {'bike_bell', 'bulb_horn'}
# Meant to stand on a deck, cab roof or boiler. The previews show them placed with facing=up.
UPRIGHT_HORNS = {'ocean_liner_whistle', 'british_whistle'}

if __name__ == '__main__':
    ids = sys.argv[1:] or list(HORNS)
    for hid in ids:
        horn = HORNS[hid]()
        atlas, faces, written = build(horn)
        print(f'{hid}: {len(atlas.sheets)} sheet(s), {sum(len(g.boxes) for g, _ in horn.groups())} cubes')
        for p in written:
            print('   ', p.relative_to(PROJECT))
