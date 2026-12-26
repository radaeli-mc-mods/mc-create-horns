"""Writes docs/models/<id>.md (rig contract) from the same horn descriptions used for the models.

Run: python blockbench/tools/build_docs.py
"""
import numpy as np

from build_horns import HORNS, TWO_BLOCK_HORNS
from horn_kit import PROJECT, model_bounds

OUT = PROJECT / 'docs/models'

FACING_T13 = """\
## Facing and mounting convention

- Everything is modeled for **`facing=north`**: the horn mouth points to **-Z (north)**.
- Tiers 1-3 are **mounted on the SOUTH face of their block space** (the mounting plate sits at z = 15..16).
  The horn therefore points away from the block it was placed against, which matches
  "the horn points out of the face it was placed on" (`facing` = clicked face direction).
- Coordinates are Minecraft block-model pixels (0..16 per block, 1 px = 1/16 block), block space of the horn.
- Blockstate rotations for the static model (`block.json`), same as vanilla north-facing models such as the observer:

| facing | blockstate rotation |
| :-- | :-- |
| north | none |
| east | `y: 90` |
| south | `y: 180` |
| west | `y: 270` |
| up | `x: 270` |
| down | `x: 90` |
"""

FACING_T4 = """\
## Facing and multiblock convention

- Modeled for **`horizontal_facing=north`**: the mouth points to **-Z (north)**.
- Two blocks in line with the facing: **`part=back`** (diaphragm chamber, origin block) and **`part=front`**
  (bell / mouth) at `back.relative(facing)`, i.e. one block toward the mouth.
- The horn **stands on the floor** of its block spaces (plinth / cradle at y = 0). It is not wall-mounted.
- **Rig space = BACK block space.** The front block occupies **z = -16..0** in that space.
  `block_back.json` is in back-block space (0..16); `block_front.json` is exported in **its own** block space
  (0..16, i.e. rig z + 16). Partials (`bell.json`, `piston.json`) are in **back-block space**, so render them
  from the back block's block entity / Visual (the assembly reaches z = {min_z:g} at rest).
  The block entity render bounding box must therefore cover both blocks.
- Blockstate rotations (both parts): north none, east `y: 90`, south `y: 180`, west `y: 270`.
"""

RENDER_NOTES = """\
## Notes for the Java renderer

- `block.json` (or `block_back.json` / `block_front.json`) holds **only static parts** and is baked. Moving parts
  are separate partial models whose geometry is already **in block space at the rest pose**: draw them with the
  identity transform at rest, and animate by transforming **around the documented pivot**
  (`translate(pivot) * motion * translate(-pivot)`, pivot in px / 16).
- Order: apply the block's facing rotation **outermost** around the block centre (8, 8, 8)
  (`center -> rotate facing -> uncenter`, as Create does), then the part motion around its pivot in model space.
- Rotations are right-handed (JOML / Flywheel `rotateXDegrees` etc.). The signs in this doc follow that convention
  and were checked on the offline preview poses.
- Children inherit their parent's motion (compose parent transform first). See the hierarchy column.
- Partials must always be drawn (also when idle), since the baked model does not contain them.
- All textures are opaque: solid render type. Texture sheets are 32x32 with UVs in 0..16
  (`texture_size` [32, 32]); 1 texel = 1 model pixel everywhere, no mixed resolutions.
"""

QA = """\
## Preview (offline QA)

![{id} preview](previews/{id}.png)

`previews/{id}.png` is rendered by `blockbench/tools/render_preview.py`. It is an **offline QA rasterizer**
(orthographic, no perspective, simple Minecraft-like face shading) that reads the same cubes, UVs and textures
as the exported models and applies the pivots/rotations documented here. It is **not in-game evidence**: verify
in the client once the renderer exists. Cyan dots are the emitter points. The "item GUI" cell applies
`display.gui` from `item.json` inside a 16 px slot outline.

## Rebuilding

Sources: `blockbench/{id}.bbmodel` (Generic Model format so it can carry locators; groups = parts with pivots).
The `.bbmodel`, the Java models, the textures, this doc and the preview are generated from
`blockbench/tools/build_horns.py` (+ `horn_kit.py`). Edit the Python description, then run:

```
python blockbench/tools/build_horns.py
python blockbench/tools/build_docs.py
python blockbench/tools/render_preview.py
```

If you hand-edit in Blockbench instead, re-export each group to its own JSON keeping block-space coordinates and
keep the pivots in this table in sync.
"""

INTENT = {
    'bike_bell': dict(
        title='Bike Bell (`bike_bell`) - Tier 1', size='~9 x 6 x 8 px (dome 6 x 6 x 5 incl. bolt)',
        summary='A single chrome wall sits above the rim. The dark collar '
                'separates the stationary mount from the rotating thumb lever.',
        intent=[
            ('Lever "rotates 45 deg with snap and spring return"', '`lever`: rotate about Z to **-45 deg** '
             '(paddle swings down) in ~2 ticks, then `SpringDamper` back to 0 (light overshoot ~+6 deg).'),
            ('Dome "radial micro-oscillation with subtle metallic glint"', '`dome`: scale X/Y 1.00..1.04 around '
             '(8, 8, 13) with a decaying `HarmonicJitter` (~12-18 Hz), plus +-1.5 deg wobble about X/Y. '
             'Glint = particle at `emitter_dome` (no emissive texture).'),
            ('One-shot audio', 'Both motions are triggered per ring; no loop state.'),
        ],
        collision=[
            ('collision', '(5, 5, 8) -> (14, 11, 16)', 'one box'),
            ('outline: plate', '(5.5, 5.5, 15) -> (10.5, 10.5, 16)', 'mount'),
            ('outline: hub', '(6.5, 6.5, 13) -> (9.5, 9.5, 15)', 'includes collar'),
            ('outline: rim', '(5, 5, 12) -> (11, 11, 13)', 'lip'),
            ('outline: shell', '(5.5, 5.5, 10) -> (10.5, 10.5, 12)', 'chrome wall'),
            ('outline: cap', '(7, 7, 9) -> (9, 9, 10)', 'chrome cap'),
            ('outline: bolt', '(7.5, 7.5, 8) -> (8.5, 8.5, 9)', 'brass bolt'),
            ('outline: arm', '(9.5, 7.5, 13) -> (12.5, 8.5, 14)', 'rest pose'),
            ('outline: paddle', '(12.5, 7, 12.5) -> (13.5, 10, 14.5)', 'rest pose'),
        ],
    ),
    'klaxon_horn': dict(
        title='Classic Klaxon (`klaxon_horn`) - Tier 2', size='9 x 12 x 14 px',
        summary='Four copper blades span 6.5 px inside a 2.5 px window. '
                'The hub and bars reach the rear plate at Z 13.5. One reflection runs along the brass cone and another crosses the drum.',
        intent=[
            ('Rotor accelerates on attack', '`rotor`: angular speed ramps 0 -> max (~720 deg/s) with '
             '`EnvelopeProgress` during `start`.'),
            ('Max spin in loop with cone oscillation and sound arcs', '`rotor` at max speed; `cone`: scale Z '
             '1.00..1.06 and X/Y 1.00..1.03 pulse (~8-10 Hz) + +-1 deg wobble; arcs spawn at `emitter_mouth`.'),
            ('Decelerates synced with the pitch drop of `end.ogg`', '`rotor` speed follows the `end` envelope down to '
             '0 (keep accumulated angle; do not snap back). Cone pulse fades with it.'),
        ],
        collision=[
            ('collision', '(3, 2, 2) -> (13, 14, 16)', 'one box'),
            ('outline', 'rest pose', 'open mouth, flare, collar, motor envelope, strap, terminal and wall plate'),
        ],
    ),
    'truck_airhorn': dict(
        title='Twin Air Horn (`truck_airhorn`) - Tier 3', size='14 x 13 x 16 px',
        summary='Two chrome trumpets enter fixed brass sockets on the iron distributor. Each tube extends '
                '0.25 px into the casting at rest. The staggered hinged weather caps have a short upper reflection '
                'and a dark lower edge. The right cap follows the left by two ticks.',
        intent=[
            ('Caps open to 75 deg (overshoot 88 deg) with a compressed-air jet', '`cap_left` / `cap_right`: rotate '
             'about X to **+75 deg** via `SpringDamper` (peak ~+88 deg). Stagger the right cap 1-2 ticks. '
             'Jets at `emitter_left` / `emitter_right`.'),
            ('Caps tremble in the flow during the loop', 'caps: `HarmonicJitter` +-4 deg around +75; '
             '`horn_left` / `horn_right`: jitter (+-0.15 px, +-0.6 deg), different frequencies per horn.'),
            ('Caps fall with physical bounce when released', 'caps: drop to 0 with an underdamped spring that '
             'clamps at 0 (bounce = reflect velocity x 0.35 on hitting 0, 2-3 bounces).'),
        ],
        collision=[('collision', '(1, 7, 0) -> (15, 14, 12)', 'horns'),
                   ('collision', '(1, 2, 12) -> (15, 15, 16)', 'distributor'),
                   ('selection', 'HornOutlines.TRUCK_AIRHORN', 'separate capped trumpets at rest')],
    ),
    'ship_foghorn': dict(
        title='Freighter Foghorn (`ship_foghorn`) - Tier 4', size='16 x 16 x 30 px (2 blocks)',
        summary='Back block: dark iron chamber with two brass bands, painted centre hoop, brass diaphragm cover '
                'with raised copper boss and painted radial ribs, side pneumatic piston (copper cylinder, chrome rod) '
                'on the east side and copper exhaust port on the west side. Front block: flared copper bell with '
                'three recessed iron bars inside a brass rim. The neck extends 1 px into the fixed socket at rest. '
                'A single saddle supports the bell above a continuous two-block iron plinth. The rod travels through '
                'a slot in the front band. HornOutlines has separate outlines for the bell, saddle, '
                'chamber and actuator, including the piston head in the front block.',
        intent=[
            ('Piston recoils 2 px with a structural jolt', '`piston`: translate **+Z 2 px** in 1-2 ticks, hold during '
             'the loop, damped spring back on release. Jolt: `bell` translate +Z 0.5 px with a fast spring.'),
            ('Fires a condensation ring / shock wave', 'ring particle at `emitter_mouth` on attack (direction -Z).'),
            ('Heavy, slow vibration during the loop', '`bell`: `HarmonicJitter` +-0.6 deg about X and Y at 4-6 Hz, '
             'scale 1.00..1.02. Camera shake (<= 10 blocks) is handled elsewhere.'),
            ('Lateral exhaust puff on release', 'puff at `emitter_exhaust` (direction -X, west side of the back block).'),
        ],
        collision=[('back collision', '(0, 0, 0) -> (16, 16, 16)', 'full block'),
                   ('front collision', '(1, 0, 0) -> (15, 16, 16)', 'local to the front block'),
                   ('selection', 'HornOutlines.SHIP_FOGHORN_FRONT / _BACK', 'rotated unions in local coordinates')],
    ),
    'bulb_horn': dict(
        title='Bulb Horn (`bulb_horn`) - Tier 1', size='~6 x 8 x 14 px (trumpet + rubber bulb)',
        summary='Copper flare between a brass collar and rim that share one reflection, rigid ferrule and a matte rubber bulb. '
                'The recessed spigot keeps the neck connected throughout the rebound.',
        intent=[
            ('Aggressive squash & stretch on the bulb (-35% Y, +20% X/Z)', '`bulb`: spring squeeze to scale (1.20, 0.65, 1.20) '
             'around (8, 9, 12.5) on honk, then underdamped elastic return to (1, 1, 1).'),
            ('Mouth dilation (+10%)', '`horn`: scale X/Y 1.00..1.10 around throat (8, 9, 8) slightly lagged behind the squeeze.'),
            ('Discrete puff of particles', 'small air/poof puff at `emitter_mouth` on honk.'),
        ],
        collision=[('Selection and collision', 'Union of rest-pose cubes in item.json',
                    'Includes the recessed mouth, narrow support and stepped bulb.')],
    ),
    'scooter_beep': dict(
        title='Scooter Beep (`scooter_beep`) - Tier 1', size='~6 x 9 x 9 px (disc 6 x 6 x 3 px)',
        summary='A recessed two-slot grille and a continuous chrome highlight. '
                'The internal coil seat overlaps the disc by 0.5 px at rest.',
        intent=[
            ('Initial forward push (0.4 px)', '`disc`: crisp spring push -0.4 px along Z on attack.'),
            ('Continuous ultra-high-frequency vibration on the grille', '`grille`: high-frequency buzz (~38 Hz) '
             'along Z (+-0.12 px) and subtle radial scale pulse while sounding.'),
            ('Dry stop', 'both `disc` and `grille` snap back crisply with heavy damping on release.'),
        ],
        collision=[
            ('collision', '(5, 3, 7) -> (11, 12, 16)', 'one box'),
            ('outline', 'rest mesh', 'disc, recessed grille, cap, coil, nut, L-stem and plate'),
        ],
    ),
    'car_dual_horn': dict(
        title='Dual Snail Horn (`car_dual_horn`) - Tier 2', size='~15 x 9 x 12 px',
        summary='Stepped iron scrolls, painted inner hubs and two recessed copper mouths. '
                'A fixed axle seats both arms.',
        intent=[
            ('2 deg opening on the Y-bracket at attack', '`shell_low` rotates +2 deg about Y and `shell_high` rotates '
             '-2 deg about Y around their Y-fork pivots on attack.'),
            ('Out-of-phase vibration between low and high shells', '`shell_low`: slow, wide wobble (~6-8 Hz, +-1.2 deg); '
             '`shell_high`: fast, fine wobble (~14-17 Hz, +-0.7 deg), out of phase.'),
        ],
        collision=[
            ('collision', '(0, 3, 4) -> (15, 12, 16)', 'one box'),
            ('outline', 'rest mesh', 'open rims, necks, scrolls, brass hubs, arms, stem, relay and plate'),
        ],
    ),
    'brass_bugle': dict(
        title='Coiled Brass Bugle (`brass_bugle`) - Tier 2', size='8.5 x 14 x 15 px',
        summary='The top copper ferrule is painted into the brass loop, leaving the rotary cross handle proud. '
                'One reflection runs along the brass bell from throat to lip and lights the floor of the mouth. The lower ferrule stays raised.',
        intent=[
            ('Valve opens 35 deg', '`valve`: rotates +35 deg about X on attack, holds with fine tremor in loop, '
             'snaps closed quickly on release.'),
            ('Expansion wave (+3%) travels along the loop to the mouth', '`loop` pulses +3% scale first on attack; '
             '`bell` receives a lagged +4.5% wave ~2 ticks later, followed by continuous pulsation in loop.'),
        ],
        collision=[('collision', '(4, 0, 1) -> (13, 14, 16)', 'one box'),
                   ('selection', 'HornOutlines.BRASS_BUGLE', 'open loop and recessed mouth at rest')],
    ),
    'diesel_train_horn': dict(
        title='5-Chime Train Horn (`diesel_train_horn`) - Tier 3', size='~14 x 14 x 16 px',
        summary='Three forward bells and two rear bells on an iron manifold. The rear flares incorporate '
                'their ferrules. Both risers extend 0.25 px into the manifold. Brass lips with one bright streak per side surround five '
                'recessed mouths.',
        intent=[
            ('Solid structural recoil (1.5 px) of the assembly', '`manifold`: kicks +1.5 px along +Z on attack '
             '(carrying all 5 child chimes), settling with a heavy damped spring.'),
            ('Bidirectional air blast', 'compressed-air jets from `emitter_1..3` (-Z) and `emitter_4..5` (+Z).'),
            ('Each of the 5 chimes vibrates at its own frequency/phase proportional to length', '`chime_1` (longest) '
             'vibrates lowest/slowest through `chime_5` (shortest) highest/fastest.'),
        ],
        collision=[('collision', '(1, 0, 0) -> (15, 14, 16)', 'one box'),
                   ('outline', 'rest pose', 'five open rims, flares, tubes, risers, manifold, bracket, inlet and plate')],
    ),
    'steam_chime_whistle': dict(
        title='Multi-Tone Steam Whistle (`steam_chime_whistle`) - Tier 3', size='~11 x 8 x 16 px',
        summary='Three brass pipes with copper caps and slit mouths. Recessed seats and the centre rod '
                'extend 0.5 px into the bowl to keep contact during pressure lift.',
        intent=[
            ('Valve arm pulls under tension', '`valve_arm` rotates -32 deg about X under steam tension with shudder; '
             '`valve_spring` stretches along Y in sync.'),
            ('Dense steam columns from the 3 labium slits', 'steam jets emit from `emitter_chime_1..3` matching train/vehicle motion.'),
            ('Final relief puff on close', 'steam relief puff at `emitter_relief` as the valve snaps shut.'),
        ],
        collision=[('collision', '(4, 4, 0) -> (15, 12, 16)', 'one box'),
                   ('outline', 'rest pose', 'staggered pipes, caps, rod, bowl, chest, flange, valve arm and spring')],
    ),
    'airship_tyfon': dict(
        title='Airship Tyfon (`airship_tyfon`) - Tier 4', size='16 x 16 x 32 px (2 blocks)',
        summary='Twin brass resonators, each with one long reflection, sit on short andesite saddles. A copper band and a copper throat frame the brass. A sliding '
                'iron neck enters a fixed socket on the pressure tank. The outline follows the two mouths and the '
                'instruments at rest. The saddles reach Y 6.25 '
                'at local Z 6..8. Each 3 px neck engages its socket by 0.75 px at rest. Recoil is staggered '
                'by two ticks. The second condensation ring starts on attack tick 4.',
        intent=[
            ('Manometer needle jumps to the red zone and trembles', '`needle`: sweeps -175 deg (clockwise into crimson '
             'danger zone, overshoot -190) on attack and trembles +-8 deg during loop.'),
            ('Alternating condensation rings from the two mouths', 'rings alternate between `emitter_left` and `emitter_right`; '
             '`bell_left` and `bell_right` recoil and breathe out of phase.'),
            ('Fine lateral bleed jet on pressure drop', '`valve` pops -1.2 px along -X and emits a fine steam jet at `emitter_bleed` on release.'),
        ],
        collision=[('part=back (back space)', '(0, 0, 0) -> (16, 16, 16)', 'full block'),
                   ('part=front (its own space)', '(0, 0, 0) -> (16, 14, 16)', 'twin resonators + cradle')],
    ),
    'submarine_klaxon': dict(
        title='Submarine Klaxon (`submarine_klaxon`) - Tier 4', size='14 x 15 x 16 px',
        summary='Forward iron grille tied to a brass bezel, three hinged louvers and a rotating crimson beacon '
                'under a full-width cap. The outline follows the grille, closed louvers and beacon cage. '
                'The grille spans X 2..14, Y 2..11, Z 0..1. Four ties reach Z 3. The 10 x 2 x 1 px blades pivot '
                'at Z 3.5 and pulse between 12 and 50 degrees at 1.25 Hz, with spring overshoot. Even the full '
                'sweep stays behind Z 1.43. The beacon cap measures 6 x 1 x 6 px.',
        intent=[
            ('Beacon lights up (fullbright) and rotates continuously', '`lamp`: spins continuously around Y (~420 deg/s) '
             'and switches to fullbright light override while active.'),
            ('Front louvers open and close synced to the rhythmic dive pulse', '`louver_top/mid/bot` swing +50 deg open '
             'about X on each rhythmic dive pulse and snap shut on release.'),
            ('Underwater muffled audio + bubble bursts', 'when waterlogged, plays `_muffled` to listeners above water '
             'and expels bursts of underwater bubbles from `emitter_mouth` on each louver opening.'),
        ],
        collision=[('collision', '(1, 1, 1) -> (15, 16, 16)', 'one box'),
                   ('outline', 'rest pose', 'flange, casing, ribs, closed louvers, grille with ties and beacon cage')],
    ),
    'jericho_siren': dict(
        title='Jericho Siren (`jericho_siren`) - Tier 4', size='~16 x 28 x 18 px (the propeller reaches out of the block)',
        summary='Two pitched blades with brass tips drive a copper impeller through one shaft. Four corner posts '
                'leave the 3 px window behind the brass ring open on every side.',
        intent=[
            ('Propeller spins up with the wind and coasts', '`propeller`: turns about Z as fast as the siren sounds, up to 256 RPM, '
             'and in Expressive in proportion to the redstone signal. It stops with the sound on a half turn. Set to Speed, '
             'it turns freely with the wind instead, sounding or not. The rest slope of 22.5 deg is baked into the '
             'geometry, so the animator starts at 0.'),
            ('Air thrown out of the side windows', 'fans of air alternate between `emitter_west` and `emitter_east`, '
             'growing with the spin.'),
        ],
        collision=[('collision', '(4, 4, 5) -> (12, 12, 16)', 'drum, the blades do not collide'),
                   ('collision', '(5.5, 5.5, 0) -> (10.5, 10.5, 5)', 'hub'),
                   ('outline', '-', 'plate, neck, drum, ring, nose and hub, never the blades. Drawn without the hub, which turns')],
    ),
    'ocean_liner_whistle': dict(
        title='Ocean Liner Whistle (`ocean_liner_whistle`) - Tier 3', size='16 x 11 x 16 px',
        summary='Three brass bells of different heights stand on one dark manifold, each over its own bowl. The centre '
                'bell is 6 px wide and the outer ones 3 px.',
        intent=[
            ('Valve lever pulled while steam flows', '`lever`: rotates to -20 deg about X with a slight tremor, then '
             'springs back against the closed stop.'),
            ('Bells tremble under steam', '`bell_*`: each lifts 0.25 px off its seat, trembles and swells around the foot '
             'of its rod at its own pace, slower the larger it is. It follows the envelope and, in Expressive, the '
             'pressure, and drops back with a small bounce.'),
            ('Steam from the three gaps', 'jets alternate between the four emitters and leave the bells visible.'),
        ],
        collision=[('collision', '(4, 4, 15) -> (12, 12, 16)', 'deck flange'),
                   ('collision', '(5, 5, 0) -> (11, 11, 15)', 'centre whistle'),
                   ('collision', '(0, 6.5, 3) -> (3, 9.5, 14)', 'middle whistle'),
                   ('collision', '(13, 6.5, 5) -> (16, 9.5, 14)', 'high whistle'),
                   ('collision', '(3, 7, 12) -> (13, 9, 14)', 'manifold'),
                   ('outline', 'rest pose', 'equal to the item mesh')],
    ),
    'british_whistle': dict(
        title='British Twin Whistle (`british_whistle`) - Tier 3', size='14 x 8 x 16 px',
        summary='A 6 px low bell and a 4 px high bell share one copper plate, 3 px apart, each with its own bowl and '
                'crown nut.',
        intent=[
            ('Valve lever pulled while steam flows', '`lever`: rotates to +24 deg about X with a slight tremor, then '
             'springs back against the closed stop.'),
            ('Bells tremble under steam', '`bell_*`: each lifts 0.25 px off its seat, trembles and swells around the foot '
             'of its rod at its own pace, slower the larger it is. It follows the envelope and, in Expressive, the '
             'pressure, and drops back with a small bounce.'),
            ('Steam from both gaps', 'jets alternate between the front and back of each gap.'),
        ],
        collision=[('collision', '(1, 4, 14) -> (15, 12, 16)', 'plate and chest'),
                   ('collision', '(2, 5, 0) -> (8, 11, 14)', 'low whistle'),
                   ('collision', '(11, 6, 3) -> (15, 10, 14)', 'high whistle'),
                   ('outline', 'rest pose', 'equal to the item mesh')],
    ),
}


def fmt(v):
    return '(' + ', '.join(f'{x:g}' for x in v) + ')'


def doc(hid):
    horn = HORNS[hid]()
    info = INTENT[hid]
    lo, hi = model_bounds(horn)
    L = [f'# {info["title"]} - model rig', '',
         f'{info["summary"]}', '',
         f'- Overall size: {info["size"]}; bounds in rig space {fmt(lo)} -> {fmt(hi)} px.',
         f'- Textures: `textures/block/{hid}/atlas*.png` (32x32, Create-style palette: brass, copper, andesite, '
         'dark iron, chrome).', '']
    mounting = FACING_T4.format(min_z=lo[2]) if hid in TWO_BLOCK_HORNS else FACING_T13
    if hid == 'submarine_klaxon':
        mounting = mounting.replace('Tiers 1-3 are', 'The submarine klaxon is').replace('z = 15..16', 'z = 14..16')
    L += [mounting, '']
    L += ['## Files', '', '| File | Content |', '| :-- | :-- |']
    files = {}
    for g, _ in horn.groups():
        files.setdefault(g.file, []).append(g.name)
    for f, gs in files.items():
        kind = 'static, baked' if f.startswith('block') else 'moving part (partial)'
        L.append(f'| `models/block/{hid}/{f}.json` | {kind}: groups {", ".join(f"`{g}`" for g in gs)} |')
    L += [f'| `models/block/{hid}/item.json` | full assembly at rest + display transforms |',
          f'| `models/item/{hid}.json` | parent `create_horns:block/{hid}/item` |', '']

    L += ['## Parts (hierarchy root -> body -> bell(s) -> actuator(s))', '',
          '| Part | Role | File | Parent | Pivot (px, rig space) | Main motion axis | Suggested range |',
          '| :-- | :-- | :-- | :-- | :-- | :-- | :-- |']
    for g, p in horn.groups():
        moving = not g.file.startswith('block')
        L.append(f'| `{g.name}` | {g.role} | `{g.file}.json` | {f"`{p.name}`" if p else "-"} | {fmt(g.pivot)} | '
                 f'{g.motion if moving else "static"} | {g.motion_range if moving else "-"} |')
    L += ['']
    emitter_note = ('The particle renderer rotates the rest positions with the block facing only.'
                    if hid in ('car_dual_horn', 'klaxon_horn', 'brass_bugle', 'truck_airhorn',
                               'diesel_train_horn', 'steam_chime_whistle',
                               'airship_tyfon', 'submarine_klaxon', 'jericho_siren',
                               'ocean_liner_whistle', 'british_whistle')
                    else 'They move with their parent part (apply its transform).')
    L += ['## Emitter points', '', 'Locators in the `.bbmodel`; positions in rig space at rest. ' + emitter_note, '',
          '| Name | Parent part | Position (px) | Direction | Use |', '| :-- | :-- | :-- | :-- | :-- |']
    for g, _ in horn.groups():
        for loc in g.locators:
            L.append(f'| `{loc.name}` | `{g.name}` | {fmt(loc.pos)} | {fmt(loc.direction)} | {loc.note} |')
    L += ['']
    L += ['## Collision / selection box suggestions (facing north, px)', '', '| Shape | Box | Note |',
          '| :-- | :-- | :-- |']
    for a, b, c in info['collision']:
        L.append(f'| {a} | {b} | {c} |')
    L += ['', 'Rotate these with the same facing rotation as the model.', '']
    L += ['## Animation intent (base doc section 4) mapped to parts', '', '| Base doc | Parts and motion |',
          '| :-- | :-- |']
    for a, b in info['intent']:
        L.append(f'| {a} | {b} |')
    L += ['', RENDER_NOTES, QA.format(id=hid)]
    if hid == 'bike_bell':
        L += ['## Item display (handheld)', '',
              'The inventory icon uses the floor orientation. Hand transforms are neutral in the JSON. '
              'BikeBellPose anchors the plate to the carrying palm and guides the other hand to the paddle. '
              'BikeBellCycle schedules a four-tick reach and a two-tick pull before the first strike. '
              'Holding use repeats the pull every nine ticks by default, with both arms raised.', '']
    elif hid == 'bulb_horn':
        L += ['## Item display (handheld)', '',
              'Both hands use `grip.json` for the clamp, ferrule and spigot. The wall bracket appears only '
              'on the mounted assembly and inventory model. BulbHornPose anchors the rubber in the palm.', '']
    (OUT / f'{hid}.md').write_text('\n'.join(L).rstrip() + '\n', encoding='utf8')
    print('wrote', OUT / f'{hid}.md')


if __name__ == '__main__':
    OUT.mkdir(parents=True, exist_ok=True)
    for hid in HORNS:
        doc(hid)
