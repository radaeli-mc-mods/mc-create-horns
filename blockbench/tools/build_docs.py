"""Writes docs/models/<id>.md (rig contract) from the same horn descriptions used for the models.

Run: python blockbench/tools/build_docs.py
"""
import numpy as np

from build_horns import HORNS, TWO_BLOCK_HORNS, HANDHELD_HORNS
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
        summary='Chrome dome on an andesite wall bracket, with a thumb lever (brass paddle) on the east side. '
                'Also a handheld item: `item.json` has tuned display transforms for hand, GUI, ground and frame.',
        intent=[
            ('Lever "rotates 45 deg with snap and spring return"', '`lever`: rotate about Z to **-45 deg** '
             '(paddle swings down) in ~2 ticks, then `SpringDamper` back to 0 (light overshoot ~+6 deg).'),
            ('Dome "radial micro-oscillation with subtle metallic glint"', '`dome`: scale X/Y 1.00..1.04 around '
             '(8, 8, 13) with a decaying `HarmonicJitter` (~12-18 Hz), plus +-1.5 deg wobble about X/Y. '
             'Glint = particle at `emitter_dome` (no emissive texture).'),
            ('One-shot audio', 'Both motions are triggered per ring; no loop state.'),
        ],
        collision=[('shape (facing north)', '(5, 5, 8) -> (14, 11, 16)', 'covers dome, lever and bracket')],
    ),
    'klaxon_horn': dict(
        title='Classic Klaxon (`klaxon_horn`) - Tier 2', size='9 x 12 x 14 px',
        summary='Vintage brass cone with a hollow square mouth, rear motor drum (dark iron with side vents, brass '
                'vented front plate) whose **open cage** shows the copper rotor between the plates. Andesite wall '
                'plate and brass strap.',
        intent=[
            ('Rotor accelerates on attack', '`rotor`: angular speed ramps 0 -> max (~720 deg/s) with '
             '`EnvelopeProgress` during `start`.'),
            ('Max spin in loop with cone oscillation and sound arcs', '`rotor` at max speed; `cone`: scale Z '
             '1.00..1.06 and X/Y 1.00..1.03 pulse (~8-10 Hz) + +-1 deg wobble; arcs spawn at `emitter_mouth`.'),
            ('Decelerates synced with the pitch drop of `end.ogg`', '`rotor` speed follows the `end` envelope down to '
             '0 (keep accumulated angle; do not snap back). Cone pulse fades with it.'),
        ],
        collision=[('shape (facing north)', '(3, 2, 2) -> (13, 14, 16)', 'one box is enough')],
    ),
    'truck_airhorn': dict(
        title='Twin Air Horn (`truck_airhorn`) - Tier 3', size='14 x 13 x 16 px',
        summary='Two parallel chrome trumpets (left = long/low, right = short/high) on a cast-iron distributor '
                'with a brass solenoid valve on top and a copper air inlet below. Each mouth has a chrome weather '
                'cap hinged on its top edge (brass knuckles on an iron lug).',
        intent=[
            ('Caps open to 75 deg (overshoot 88 deg) with a compressed-air jet', '`cap_left` / `cap_right`: rotate '
             'about X to **+75 deg** via `SpringDamper` (peak ~+88 deg). Stagger the right cap 1-2 ticks. '
             'Jets at `emitter_left` / `emitter_right`.'),
            ('Caps tremble in the flow during the loop', 'caps: `HarmonicJitter` +-4 deg around +75; '
             '`horn_left` / `horn_right`: jitter (+-0.15 px, +-0.6 deg), different frequencies per horn.'),
            ('Caps fall with physical bounce when released', 'caps: drop to 0 with an underdamped spring that '
             'clamps at 0 (bounce = reflect velocity x 0.35 on hitting 0, 2-3 bounces).'),
        ],
        collision=[('shape (facing north)', '(1, 2, 0) -> (15, 15, 16)', 'or split: horns (1,7,0)->(15,14,12) + '
                    'distributor (1,2,12)->(15,15,16)')],
    ),
    'ship_foghorn': dict(
        title='Freighter Foghorn (`ship_foghorn`) - Tier 4', size='16 x 16 x 32 px (2 blocks)',
        summary='Back block: dark iron riveted diaphragm chamber with brass/iron ribs, brass diaphragm cover with '
                'copper boss and radial ribs at the rear, side pneumatic piston (copper cylinder, chrome rod) on the '
                'east side, copper exhaust port on the west side, iron plinth. Front block: big copper flared bell '
                'with brass hollow rim and a heavy iron grille, resting on an iron cradle.',
        intent=[
            ('Piston recoils 2 px with a structural jolt', '`piston`: translate **+Z 2 px** in 1-2 ticks, hold during '
             'the loop, damped spring back on release. Jolt: `bell` translate +Z 0.5 px with a fast spring.'),
            ('Fires a condensation ring / shock wave', 'ring particle at `emitter_mouth` on attack (direction -Z).'),
            ('Heavy, slow vibration during the loop', '`bell`: `HarmonicJitter` +-0.6 deg about X and Y at 4-6 Hz, '
             'scale 1.00..1.02. Camera shake (<= 10 blocks) is handled elsewhere.'),
            ('Lateral exhaust puff on release', 'puff at `emitter_exhaust` (direction -X, west side of the back block).'),
        ],
        collision=[('part=back (back space)', '(0, 0, 0) -> (16, 16, 16)', 'full block'),
                   ('part=front (its own space)', '(1, 0, 0) -> (15, 16, 16)', 'bell + cradle; or full block')],
    ),
    'bulb_horn': dict(
        title='Bulb Horn (`bulb_horn`) - Tier 1', size='~6 x 8 x 14 px (trumpet + rubber bulb)',
        summary='Short copper/brass flared trumpet on an andesite clamp bracket with a matte dark rubber squeeze bulb '
                'at the rear. Also a handheld item: `item.json` has tuned display transforms for hand, GUI, ground and frame.',
        intent=[
            ('Aggressive squash & stretch on the bulb (-35% Y, +20% X/Z)', '`bulb`: spring squeeze to scale (1.20, 0.65, 1.20) '
             'around (8, 9, 12.5) on honk, then underdamped elastic return to (1, 1, 1).'),
            ('Mouth dilation (+10%)', '`horn`: scale X/Y 1.00..1.10 around throat (8, 9, 8) slightly lagged behind the squeeze.'),
            ('Discrete puff of particles', 'small air/poof puff at `emitter_mouth` on honk.'),
        ],
        collision=[('shape (facing north)', '(5, 4, 2) -> (11, 12, 16)', 'covers trumpet, bulb and clamp')],
    ),
    'scooter_beep': dict(
        title='Scooter Beep (`scooter_beep`) - Tier 1', size='~6 x 9 x 9 px (disc 6 x 6 x 3 px)',
        summary='Compact octagonal iron/chrome horn disc with slotted front grille and brass centre cap, mounted on '
                'an L-shaped iron stem with a rear copper coil housing and andesite plate.',
        intent=[
            ('Initial forward push (0.4 px)', '`disc`: crisp spring push -0.4 px along Z on attack.'),
            ('Continuous ultra-high-frequency vibration on the grille', '`grille`: high-frequency buzz (~38 Hz) '
             'along Z (+-0.12 px) and subtle radial scale pulse while sounding.'),
            ('Dry stop', 'both `disc` and `grille` snap back crisply with heavy damping on release.'),
        ],
        collision=[('shape (facing north)', '(5, 3, 7) -> (11, 12, 16)', 'disc, grille and L-stem')],
    ),
    'car_dual_horn': dict(
        title='Dual Snail Horn (`car_dual_horn`) - Tier 2', size='~15 x 9 x 12 px',
        summary='Asymmetric pair of coiled dark-iron & copper snail-shell horns (left larger/low, right smaller/high) '
                'mounted on a Y-shaped iron bracket with a copper relay housing and andesite wall plate.',
        intent=[
            ('2 deg opening on the Y-bracket at attack', '`shell_low` rotates +2 deg about Y and `shell_high` rotates '
             '-2 deg about Y around their Y-fork pivots on attack.'),
            ('Out-of-phase vibration between low and high shells', '`shell_low`: slow, wide wobble (~6-8 Hz, +-1.2 deg); '
             '`shell_high`: fast, fine wobble (~14-17 Hz, +-0.7 deg), out of phase.'),
        ],
        collision=[('shape (facing north)', '(0, 3, 4) -> (15, 12, 16)', 'asymmetric snail pair + Y-bracket')],
    ),
    'brass_bugle': dict(
        title='Coiled Brass Bugle (`brass_bugle`) - Tier 2', size='~9 x 14 x 15 px',
        summary='Coiled brass coaching bugle loop with copper ferrules, wide flared brass mouth, copper lower fluid '
                'inlet and a side rotary copper valve handle on an andesite wall plate.',
        intent=[
            ('Valve opens 35 deg', '`valve`: rotates +35 deg about X on attack, holds with fine tremor in loop, '
             'snaps closed quickly on release.'),
            ('Expansion wave (+3%) travels along the loop to the mouth', '`loop` pulses +3% scale first on attack; '
             '`bell` receives a lagged +4.5% wave ~2 ticks later, followed by continuous pulsation in loop.'),
        ],
        collision=[('shape (facing north)', '(4, 0, 1) -> (13, 14, 16)', 'bugle loop, wide mouth and side valve')],
    ),
    'diesel_train_horn': dict(
        title='5-Chime Train Horn (`diesel_train_horn`) - Tier 3', size='~14 x 14 x 16 px',
        summary='Nathan K5LA-inspired 5-chime locomotive horn: 3 staggered forward-facing iron/brass chimes and '
                '2 staggered rear-facing upper chimes mounted on a riveted cast-iron manifold over an iron rail bracket.',
        intent=[
            ('Solid structural recoil (1.5 px) of the assembly', '`manifold`: kicks +1.5 px along +Z on attack '
             '(carrying all 5 child chimes), settling with a heavy damped spring.'),
            ('Bidirectional air blast', 'compressed-air jets from `emitter_1..3` (-Z) and `emitter_4..5` (+Z).'),
            ('Each of the 5 chimes vibrates at its own frequency/phase proportional to length', '`chime_1` (longest) '
             'vibrates lowest/slowest through `chime_5` (shortest) highest/fastest.'),
        ],
        collision=[('shape (facing north)', '(1, 0, 0) -> (15, 14, 16)', '5-chime manifold assembly')],
    ),
    'steam_chime_whistle': dict(
        title='Multi-Tone Steam Whistle (`steam_chime_whistle`) - Tier 3', size='~11 x 8 x 16 px',
        summary='Ornate copper & brass trefoil 3-chamber acoustic whistle on a riveted steam chest, with an external '
                'side brass valve pull-arm and chrome return spring.',
        intent=[
            ('Valve arm pulls under tension', '`valve_arm` rotates -32 deg about X under steam tension with shudder; '
             '`valve_spring` stretches along Y in sync.'),
            ('Dense steam columns from the 3 labium slits', 'steam jets emit from `emitter_chime_1..3` matching train/vehicle motion.'),
            ('Final relief puff on close', 'steam relief puff at `emitter_relief` as the valve snaps shut.'),
        ],
        collision=[('shape (facing north)', '(4, 4, 0) -> (15, 12, 16)', '3-chamber pipes + side valve arm')],
    ),
    'airship_tyfon': dict(
        title='Airship Tyfon (`airship_tyfon`) - Tier 4', size='16 x 16 x 32 px (2 blocks)',
        summary='Monumental twin-resonator steampunk dirigible Tyfon. Back block: riveted copper pressure tank with '
                'brass bands, industrial iron/andesite pedestal, east-side brass manometer with animated pointer needle, '
                'and west-side pressure bleed valve. Front block: two giant flared brass/copper resonators on a cradle.',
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
        title='Submarine Klaxon (`submarine_klaxon`) - Tier 4', size='14 x 15 x 15 px',
        summary='Watertight riveted dark-iron naval klaxon box with copper compression ribs, brass bezel, protective '
                'front metal cage, 3 moving horizontal front louvers, and a top caged rotating emissive crimson beacon.',
        intent=[
            ('Beacon lights up (fullbright) and rotates continuously', '`lamp`: spins continuously around Y (~420 deg/s) '
             'and switches to fullbright light override while active.'),
            ('Front louvers open and close synced to the rhythmic dive pulse', '`louver_top/mid/bot` swing +50 deg open '
             'about X on each rhythmic dive pulse and snap shut on release.'),
            ('Underwater muffled audio + bubble bursts', 'when waterlogged, plays `_muffled` to listeners above water '
             'and expels bursts of underwater bubbles from `emitter_mouth` on each louver opening.'),
        ],
        collision=[('shape (facing north)', '(1, 1, 1) -> (15, 16, 16)', 'watertight casing, cage and top beacon')],
    ),
}


INTENT['new_brass_bugle'] = dict(
    INTENT['brass_bugle'],
    title='NEW Coiled Brass Bugle (`new_brass_bugle`) - Tier 2', size='8.5 x 14 x 15 px',
    summary='The top copper ferrule is painted into the brass loop, leaving the rotary cross handle proud. '
            'One reflection runs along the brass bell from throat to lip and lights the floor of the mouth. The lower ferrule stays raised.',
    collision=[('collision', '(4, 0, 1) -> (13, 14, 16)', 'original solid volume'),
               ('selection', 'BrassBuglePreviewBlock.OUTLINE', 'open loop and recessed mouth at rest')],
)

INTENT['new_truck_airhorn'] = dict(
    INTENT['truck_airhorn'],
    title='NEW Dual Truck Air Horn (`new_truck_airhorn`) - Tier 3',
    summary='Two chrome trumpets enter fixed brass sockets on the iron distributor. Each tube extends '
            '0.25 px into the casting at rest. The staggered hinged weather caps have a short upper reflection '
            'and a dark lower edge. The right cap follows the left by two ticks.',
    collision=[('collision', '(1, 7, 0) -> (15, 14, 12)', 'original horns'),
               ('collision', '(1, 2, 12) -> (15, 15, 16)', 'original distributor'),
               ('selection', 'TruckAirhornPreviewBlock.OUTLINE', 'separate capped trumpets at rest')],
)

INTENT['new_diesel_train_horn'] = dict(
    INTENT['diesel_train_horn'],
    title='NEW 5-Chime Train Horn (`new_diesel_train_horn`) - Tier 3',
    summary='Three forward bells and two rear bells on an iron manifold. The rear flares incorporate '
            'their ferrules. Both risers extend 0.25 px into the manifold. Brass lips with one bright streak per side surround five '
            'recessed mouths. Command-only preview.',
    collision=[('collision', '(1, 0, 0) -> (15, 14, 16)', 'unchanged from diesel_train_horn'),
               ('outline', 'rest pose', 'five open rims, flares, tubes, risers, manifold, bracket, inlet and plate')],
)

INTENT['new_steam_chime_whistle'] = dict(
    INTENT['steam_chime_whistle'],
    title='NEW Multi-Tone Steam Whistle (`new_steam_chime_whistle`) - Tier 3',
    summary='Three brass pipes with copper caps and slit mouths. Recessed seats and the centre rod '
            'extend 0.5 px into the bowl to keep contact during pressure lift. Command-only preview.',
    collision=[('collision', '(4, 4, 0) -> (15, 12, 16)', 'unchanged from steam_chime_whistle'),
               ('outline', 'rest pose', 'staggered pipes, caps, rod, bowl, chest, flange, valve arm and spring')],
)

INTENT['new_klaxon_horn'] = dict(
    INTENT['klaxon_horn'],
    title='NEW Classic Klaxon (`new_klaxon_horn`) - Tier 2',
    summary='Command-only preview. Four copper blades span 6.5 px inside a 2.5 px window. '
            'The hub and bars reach the rear plate at Z 13.5. One reflection runs along the brass cone and another crosses the drum. '
            'Uses the original sound, animator and mounting dimensions.',
    collision=[
        ('collision', '(3, 2, 2) -> (13, 14, 16)', 'unchanged from klaxon_horn'),
        ('outline', 'rest pose', 'open mouth, flare, collar, motor envelope, strap, terminal and wall plate'),
    ],
)

INTENT['new_scooter_beep'] = dict(
    INTENT['scooter_beep'],
    title='NEW Scooter Horn (`new_scooter_beep`) - Tier 1',
    summary='Command-only preview with a recessed two-slot grille and a continuous chrome highlight. '
            'The internal coil seat overlaps the disc by 0.5 px at rest. Uses the original Scooter Horn animator.',
    collision=[
        ('collision', '(5, 3, 7) -> (11, 12, 16)', 'unchanged from scooter_beep'),
        ('outline', 'rest mesh', 'disc, recessed grille, cap, coil, nut, L-stem and plate'),
    ],
)

INTENT['new_car_dual_horn'] = dict(
    INTENT['car_dual_horn'],
    title='NEW Dual Snail Horn (`new_car_dual_horn`) - Tier 2',
    summary='Command-only preview with stepped iron scrolls, painted inner hubs and two recessed copper mouths. '
            'A fixed axle seats both arms. Uses the original Dual Snail Horn animator and sound.',
    collision=[
        ('collision', '(0, 3, 4) -> (15, 12, 16)', 'unchanged from car_dual_horn'),
        ('outline', 'rest mesh', 'open rims, necks, scrolls, brass hubs, arms, stem, relay and plate'),
    ],
)

INTENT['new_bike_bell'] = dict(
    INTENT['bike_bell'],
    title='NEW Bike Bell (`new_bike_bell`) - Tier 1',
    summary='Command-only handheld preview. A single chrome wall sits above the rim. The dark collar '
            'separates the stationary mount from the rotating thumb lever. Uses the original Bike Bell animator.',
    collision=[
        ('collision', '(5, 5, 8) -> (14, 11, 16)', 'unchanged from bike_bell'),
        ('outline: plate', '(5.5, 5.5, 15) -> (10.5, 10.5, 16)', 'mount'),
        ('outline: hub', '(6.5, 6.5, 13) -> (9.5, 9.5, 15)', 'includes collar'),
        ('outline: rim', '(5, 5, 12) -> (11, 11, 13)', 'lip'),
        ('outline: shell', '(5.5, 5.5, 10) -> (10.5, 10.5, 12)', 'chrome wall'),
        ('outline: cap', '(7, 7, 9) -> (9, 9, 10)', 'chrome cap'),
        ('outline: bolt', '(7.5, 7.5, 8) -> (8.5, 8.5, 9)', 'brass bolt'),
        ('outline: arm', '(9.5, 7.5, 13) -> (12.5, 8.5, 14)', 'rest pose'),
        ('outline: paddle', '(12.5, 7, 12.5) -> (13.5, 10, 14.5)', 'rest pose'),
    ])

INTENT['new_bulb_horn'] = dict(
    INTENT['bulb_horn'],
    title='NEW Bulb Horn (`new_bulb_horn`) - Tier 1',
    summary='Copper flare between a brass collar and rim that share one reflection, rigid ferrule and a matte rubber bulb. '
            'The recessed spigot keeps the neck connected throughout the rebound.',
    collision=[('Selection and collision', 'Union of rest-pose cubes in item.json',
                'Includes the recessed mouth, narrow support and stepped bulb.')],
)

INTENT['new_airship_tyfon'] = dict(
    INTENT['airship_tyfon'],
    title='NEW Airship Tyfon (`new_airship_tyfon`) - Tier 4',
    summary='Twin brass resonators, each with one long reflection, sit on short andesite saddles. A copper band and a copper throat frame the brass. A sliding '
            'iron neck enters a fixed socket on the pressure tank. The outline follows the two mouths and the '
            'instruments at rest. The collision volumes below are unchanged. The saddles reach Y 6.25 '
            'at local Z 6..8. Each 3 px neck engages its socket by 0.75 px at rest. Recoil is staggered '
            'by two ticks. The second condensation ring starts on attack tick 4.',
)

INTENT['new_submarine_klaxon'] = dict(
    INTENT['submarine_klaxon'],
    title='NEW Submarine Klaxon (`new_submarine_klaxon`) - Tier 4', size='14 x 15 x 16 px',
    summary='Forward iron grille tied to a brass bezel, three hinged louvers and a rotating crimson beacon '
            'under a full-width cap. The outline follows the grille, closed louvers and beacon cage. '
            'The grille spans X 2..14, Y 2..11, Z 0..1. Four ties reach Z 3. The 10 x 2 x 1 px blades pivot '
            'at Z 3.5 and pulse between 12 and 50 degrees at 1.25 Hz, with spring overshoot. Even the full '
            'sweep stays behind Z 1.43. The beacon cap measures 6 x 1 x 6 px.',
    collision=[('collision', '(1, 1, 1) -> (15, 16, 16)', 'unchanged from submarine_klaxon'),
               ('outline', 'rest pose', 'flange, casing, ribs, closed louvers, grille with ties and beacon cage')],
)


INTENT['new_ship_foghorn'] = dict(
    INTENT['ship_foghorn'],
    title='NEW Freighter Foghorn (`new_ship_foghorn`) - Tier 4', size='16 x 16 x 30 px (2 blocks)',
    summary='Back block: dark iron chamber with two brass bands, painted centre hoop, brass diaphragm cover '
            'with raised copper boss and painted radial ribs, side pneumatic piston (copper cylinder, chrome rod) '
            'on the east side and copper exhaust port on the west side. Front block: flared copper bell with '
            'three recessed iron bars inside a brass rim. The neck extends 1 px into the fixed socket at rest. '
            'A single saddle supports the bell above a continuous two-block iron plinth. The rod travels through '
            'a slot in the front band. ShipFoghornPreviewBlock uses separate outlines for the bell, saddle, '
            'chamber and actuator, including the piston head in the front block. Collision matches the original.',
    collision=[('back collision', '(0, 0, 0) -> (16, 16, 16)', 'full block'),
               ('front collision', '(1, 0, 0) -> (15, 16, 16)', 'local to the front block'),
               ('selection', 'ShipFoghornPreviewBlock.FRONT / BACK', 'rotated unions in local coordinates')],
)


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
    if hid == 'new_submarine_klaxon':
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
                    if hid in ('new_car_dual_horn', 'new_klaxon_horn', 'new_brass_bugle', 'new_truck_airhorn',
                               'new_diesel_train_horn', 'new_steam_chime_whistle',
                               'new_airship_tyfon', 'new_submarine_klaxon')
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
    if hid == 'new_bike_bell':
        L += ['## Item display (handheld)', '',
              'The inventory icon uses the floor orientation. Hand transforms are neutral in the JSON. '
              'BikeBellPose anchors the plate to the carrying palm and guides the other hand to the paddle. '
              'BikeBellCycle schedules a four-tick reach and a two-tick pull before the first strike. '
              'Holding use repeats the pull every nine ticks by default, with both arms raised.', '']
    elif hid == 'new_bulb_horn':
        L += ['## Item display (handheld)', '',
              'Both hands use `grip.json` for the clamp, ferrule and spigot. The wall bracket appears only '
              'on the mounted assembly and inventory model. BulbHornPose anchors the rubber in the palm.', '']
    elif hid in HANDHELD_HORNS:
        L += ['## Item display (handheld)', '',
              'Display transforms are computed so the visible silhouette is centred for each context '
              '(left-hand values account for Minecraft mirroring the Y/Z rotation and X translation). '
              'First/third person hold the bell with the dome toward the player and the lever on the thumb side. '
              'Verify in game and tweak `translation` only if needed.', '']
    (OUT / f'{hid}.md').write_text('\n'.join(L).rstrip() + '\n', encoding='utf8')
    print('wrote', OUT / f'{hid}.md')


if __name__ == '__main__':
    OUT.mkdir(parents=True, exist_ok=True)
    for hid in HORNS:
        doc(hid)
