"""Builds the 4 pilot horns (models, textures, .bbmodel). Run: python blockbench/tools/build_horns.py

All coordinates in block pixels, facing=north (mouth -> -Z). T1-T3 mount on the SOUTH face (z=16).
ship_foghorn uses the BACK block as origin; the front block occupies z -16..0 in that space.
"""
import json
import sys

from horn_kit import Box, Group, Horn, Locator, build, centered_display, octo, ring, tube, PROJECT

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


# ============================================================== T1 bike_bell
def bike_bell():
    dome = Group('dome', (8, 8, 13), 'dome', 'bell', boxes=[
        Box('dome_rim', (5, 5, 12), (11, 11, 13), 'chrome', axis='z', faces={'north': 'flat'}),
        Box('dome_shell', (5.5, 5.5, 11), (10.5, 10.5, 12), 'chrome', axis='z', faces={'north': 'dome'}),
        Box('dome_crown', (6, 6, 10), (10, 10, 11), 'chrome', axis='z', faces={'north': 'dome'}),
        Box('dome_cap', (7, 7, 9), (9, 9, 10), 'chrome', axis='z', faces={'north': 'dome'}),
        Box('dome_bolt', (7.5, 7.5, 8), (8.5, 8.5, 9), 'brass'),
    ], locators=[Locator('emitter_dome', (8, 8, 8), (0, 0, -1), 'front of the dome (sparkle / ring arcs)')],
        motion='radial micro-oscillation: scale X/Y around pivot + tiny X/Y wobble',
        motion_range='scale 1.00..1.04 (X,Y), wobble +-1.5 deg about X and Y')
    lever = Group('lever', (8, 8, 13.5), 'lever', 'actuator', boxes=[
        Box('lever_hub', (6.5, 6.5, 13), (9.5, 9.5, 14), 'andesite', axis='z', faces={'north': 'rivets'}),
        Box('lever_arm', (9.5, 7.5, 13), (12.5, 8.5, 14), 'iron', axis='x'),
        Box('lever_paddle', (12.5, 7, 12.5), (13.5, 10, 14.5), 'brass'),
    ], motion='rotation about Z (axis through the stem)',
        motion_range='0 deg rest -> -45 deg pressed (paddle swings down), spring return')
    body = Group('body', (8, 8, 15), 'block', 'body', boxes=[
        Box('stem', (7, 7, 13), (9, 9, 15), 'iron', axis='z'),
        Box('collar', (6.5, 6.5, 14), (9.5, 9.5, 15), 'andesite', axis='z'),
    ], children=[dome, lever])
    root = Group('root', (8, 8, 16), 'block', 'root', boxes=[
        Box('mount_plate', (5.5, 5.5, 15), (10.5, 10.5, 16), 'andesite', faces={'north': 'rivets'}),
    ], children=[body])
    h = Horn('bike_bell', root, {}, particle_mat='chrome')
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
def klaxon_horn():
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
    blade = dict(mat='copper', axis=None)
    rotor = Group('rotor', (8, 8, 12), 'rotor', 'actuator', boxes=[
        Box('rotor_hub', (7, 7, 11), (9, 9, 13), 'iron', axis='z', faces={'north': 'rivets'}),
        Box('rotor_blade_x', (5, 7.5, 11.5), (11, 8.5, 12.5), **blade),
        Box('rotor_blade_y', (7.5, 5, 11.5), (8.5, 11, 12.5), **blade),
        Box('rotor_blade_d1', (5, 7.5, 11.5), (11, 8.5, 12.5), rot=('z', 45, (8, 8, 12)), **blade),
        Box('rotor_blade_d2', (7.5, 5, 11.5), (8.5, 11, 12.5), rot=('z', 45, (8, 8, 12)), **blade),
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
        Box('mount_plate', (5, 2, 15), (11, 14, 16), 'andesite', faces={'north': 'rivets'}),
        Box('mount_strap', (3.5, 7, 13.5), (12.5, 9, 14.5), 'brass', faces={'north': 'flat'}),
    ], children=[body])
    h = Horn('klaxon_horn', root, {}, particle_mat='brass')
    h.display = centered_display(h, BLOCKY_DISPLAY)
    return h


# ============================================================== T3 truck_airhorn
def _air_horn(side, cx, z_mouth):
    """Chrome trumpet along Z ending in the distributor at z=12; mouth (6x6) front face at z_mouth."""
    cy = 10
    zm = z_mouth
    boxes = [
        tube(f'{side}_tube', cx, cy, zm + 5, 12, 2, 'chrome'),
        tube(f'{side}_band', cx, cy, zm + 6, zm + 7, 3, 'brass', faces={'north': 'flat', 'south': 'flat'}),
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


def truck_airhorn():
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
        Box('mount_plate', (1, 4, 15), (15, 13, 16), 'andesite', faces={'north': 'rivets'}),
    ], children=[body])
    h = Horn('truck_airhorn', root, {}, particle_mat='chrome')
    h.display = centered_display(h, BLOCKY_DISPLAY)
    return h


# ============================================================== T4 ship_foghorn
def ship_foghorn():
    F = -16  # front block offset (front-space z -> back-space z)

    def fz(b):  # shift a box authored in front-block space into back-block space
        b.frm = (b.frm[0], b.frm[1], b.frm[2] + F)
        b.to = (b.to[0], b.to[1], b.to[2] + F)
        if b.rot:
            b.rot = (b.rot[0], b.rot[1], (b.rot[2][0], b.rot[2][1], b.rot[2][2] + F))
        return b

    cy = 9
    bell_boxes = [
        tube('bell_neck', 8, cy, 13, 16, 6, 'iron'),
        tube('bell_band', 8, cy, 13.5, 14.5, 7, 'brass', faces={'north': 'flat', 'south': 'flat'}),
        tube('bell_flare_8', 8, cy, 10, 13, 8, 'copper'),
        tube('bell_flare_10', 8, cy, 7, 10, 10, 'copper'),
        tube('bell_flare_12', 8, cy, 4, 7, 12, 'copper', faces={'north': 'hole'}),
        *ring('bell_rim', 8, cy, 2, 4, 14, 'brass'),
    ]
    for i, x in enumerate((4, 7.5, 11)):
        bell_boxes.append(Box(f'grille_v{i}', (x, 2, 1), (x + 1, 16, 2), 'iron', axis='y',
                              faces={'north': 'grillebar'}))
    for i, y in enumerate((5, 8.5, 12)):
        bell_boxes.append(Box(f'grille_h{i}', (1, y, 0), (15, y + 1, 1), 'iron', axis='x'))
    bell = Group('bell', (8, cy, 0), 'bell', 'bell', boxes=[fz(b) for b in bell_boxes],
                 locators=[Locator('emitter_mouth', (8, cy, -16), (0, 0, -1),
                                   'mouth centre, front face of the front block (condensation ring / shock wave)')],
                 motion='heavy slow vibration: rotation about X/Y + recoil translation +Z (pivot = neck joint, block seam)',
                 motion_range='recoil +0.5 px on attack; wobble +-0.6 deg at 4-6 Hz; scale 1.00..1.02')
    piston = Group('piston', (15, 10, 5), 'piston', 'actuator', boxes=[
        Box('piston_rod', (14.5, 9.5, 0), (15.5, 10.5, 6), 'chrome', axis='z'),
        Box('piston_head', (14, 9, -1), (16, 11, 0), 'brass', faces={'north': 'rivets'}),
    ], motion='translation along +Z (recoil into the cylinder)',
        motion_range='0 rest -> +2 px recoiled (snap), return with damped spring')
    front_static = Group('cradle', (8, 0, -8), 'block_front', 'body', file_offset=(0, 0, 16), boxes=[fz(b) for b in [
        Box('cradle_base', (2, 0, 3), (14, 1, 15), 'iron', faces={'up': 'rivets'}),
        Box('cradle_saddle_12', (4, 1, 4), (12, 3, 7), 'iron'),
        Box('cradle_saddle_10', (5, 1, 7), (11, 4, 10), 'iron'),
        Box('cradle_saddle_8', (6, 1, 10), (10, 5, 13), 'iron'),
        Box('cradle_post', (7, 1, 13), (9, 6, 15), 'iron', axis='y'),
    ]])
    body = Group('body', (8, cy, 8), 'block_back', 'body', boxes=[
        *octo('chamber', 8, cy, 3, 14, 12, 'iron', cut=4, side='rivet_row'),
        *octo('rib_front', 8, cy, 4, 5, 14, 'brass', cut=6),
        *octo('rib_mid', 8, cy, 8, 9, 14, 'iron', cut=6, side='rivet_row'),
        *octo('rib_back', 8, cy, 12, 13, 14, 'brass', cut=6),
        *octo('diaphragm_cover', 8, cy, 14, 15, 10, 'brass', cut=4, back='rivets'),
        tube('diaphragm_boss', 8, cy, 15, 16, 4, 'copper', faces={'south': 'rivets'}),
        Box('cover_rib_up', (7.5, 11, 15), (8.5, 14, 16), 'brass'),
        Box('cover_rib_down', (7.5, 4, 15), (8.5, 7, 16), 'brass'),
        Box('cover_rib_w', (3, 8.5, 15), (6, 9.5, 16), 'brass'),
        Box('cover_rib_e', (10, 8.5, 15), (13, 9.5, 16), 'brass'),
        tube('chamber_flange', 8, cy, 1, 3, 8, 'brass', faces={'north': 'rivets'}),
        tube('chamber_neck', 8, cy, 0, 1, 6, 'iron'),
        Box('piston_cylinder', (14, 8.5, 5), (16, 11.5, 12), 'copper', axis='z', faces={'north': 'flat'}),
        Box('piston_mount', (13, 9, 6), (14, 11, 11), 'iron'),
        Box('exhaust_port', (0, 10, 8), (2, 12, 10), 'copper', axis='x', faces={'west': 'mouth'}),
    ], children=[bell, piston],
        locators=[Locator('emitter_exhaust', (0, 11, 9), (-1, 0, 0), 'side exhaust port (release puff, west side)')])
    root = Group('root', (8, 0, 8), 'block_back', 'root', boxes=[
        Box('plinth', (2, 0, 2), (14, 2, 15), 'iron', faces={'north': 'rivets', 'east': 'rivets', 'west': 'rivets'}),
        Box('plinth_saddle', (4, 2, 4), (12, 3, 14), 'iron'),
    ], children=[body, front_static])
    h = Horn('ship_foghorn', root, {}, particle_mat='copper')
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


HORNS = {f.__name__: f for f in (bike_bell, klaxon_horn, truck_airhorn, ship_foghorn)}

if __name__ == '__main__':
    ids = sys.argv[1:] or list(HORNS)
    for hid in ids:
        horn = HORNS[hid]()
        atlas, faces, written = build(horn)
        print(f'{hid}: {len(atlas.sheets)} sheet(s), {sum(len(g.boxes) for g, _ in horn.groups())} cubes')
        for p in written:
            print('   ', p.relative_to(PROJECT))
