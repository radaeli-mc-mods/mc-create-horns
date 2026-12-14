"""Writes docs/models/<id>.md (rig contract) from the same horn descriptions used for the models.

Run: python blockbench/tools/build_docs.py
"""
import numpy as np

from build_horns import HORNS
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
  from the back block's block entity / Visual (the bell geometry reaches z = -16, the piston head z = -1).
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
    L += [FACING_T4 if hid == 'ship_foghorn' else FACING_T13, '']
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
    L += ['## Emitter points', '', 'Locators in the `.bbmodel`; positions in rig space at rest. They move with '
          'their parent part (apply its transform).', '',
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
