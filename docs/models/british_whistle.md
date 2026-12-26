# British Twin Whistle (`british_whistle`) - Tier 3 - model rig

A 6 px low bell and a 4 px high bell share one copper plate, 3 px apart, each with its own bowl and crown nut.

- Overall size: 14 x 8 x 16 px; bounds in rig space (1, 4, 0) -> (15, 12, 16) px.
- Textures: `textures/block/british_whistle/atlas*.png` (32x32, Create-style palette: brass, copper, andesite, dark iron, chrome).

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


## Files

| File | Content |
| :-- | :-- |
| `models/block/british_whistle/block.json` | static, baked: groups `root`, `body` |
| `models/block/british_whistle/lever.json` | moving part (partial): groups `lever` |
| `models/block/british_whistle/bell_low.json` | moving part (partial): groups `bell_low` |
| `models/block/british_whistle/bell_high.json` | moving part (partial): groups `bell_high` |
| `models/block/british_whistle/item.json` | full assembly at rest + display transforms |
| `models/item/british_whistle.json` | parent `create_horns:block/british_whistle/item` |

## Parts (hierarchy root -> body -> bell(s) -> actuator(s))

| Part | Role | File | Parent | Pivot (px, rig space) | Main motion axis | Suggested range |
| :-- | :-- | :-- | :-- | :-- | :-- | :-- |
| `root` | root | `block.json` | - | (8, 8, 16) | static | - |
| `body` | body | `block.json` | `root` | (8, 8, 14) | static | - |
| `lever` | actuator | `lever.json` | `body` | (9.5, 8, 14) | rotation about X (grip pulled back along the boiler) | 0 deg closed -> 24 deg while sounding, spring return |
| `bell_low` | bell | `bell_low.json` | `body` | (5, 8, 11) | steam resonance: tremble about X and Y, swell and axial lift (-Z) | 0.25 px of lift, tremble +-0.8 deg, scale X/Y 1.00..1.03 |
| `bell_high` | bell | `bell_high.json` | `body` | (13, 8, 12) | steam resonance: tremble about X and Y, swell and axial lift (-Z) | 0.25 px of lift, tremble +-1.1 deg, scale X/Y 1.00..1.03 |

## Emitter points

Locators in the `.bbmodel`; positions in rig space at rest. The particle renderer rotates the rest positions with the block facing only.

| Name | Parent part | Position (px) | Direction | Use |
| :-- | :-- | :-- | :-- | :-- |
| `emitter_low_front` | `body` | (5, 5, 10) | (0, -0.9, -0.44) | front of the low whistle gap (steam) |
| `emitter_low_back` | `body` | (5, 11, 10) | (0, 0.9, -0.44) | back of the low whistle gap (steam) |
| `emitter_high_front` | `body` | (13, 6, 11) | (0, -0.9, -0.44) | front of the high whistle gap (steam) |
| `emitter_high_back` | `body` | (13, 10, 11) | (0, 0.9, -0.44) | back of the high whistle gap (steam) |

## Collision / selection box suggestions (facing north, px)

| Shape | Box | Note |
| :-- | :-- | :-- |
| collision | (1, 4, 14) -> (15, 12, 16) | plate and chest |
| collision | (2, 5, 0) -> (8, 11, 14) | low whistle |
| collision | (11, 6, 3) -> (15, 10, 14) | high whistle |
| outline | rest pose | equal to the item mesh |

Rotate these with the same facing rotation as the model.

## Animation intent (base doc section 4) mapped to parts

| Base doc | Parts and motion |
| :-- | :-- |
| Valve lever pulled while steam flows | `lever`: rotates to +24 deg about X with a slight tremor, then springs back against the closed stop. |
| Bells tremble under steam | `bell_*`: each lifts 0.25 px off its seat, trembles and swells around the foot of its rod at its own pace, slower the larger it is. It follows the envelope and, in Expressive, the pressure, and drops back with a small bounce. |
| Steam from both gaps | jets alternate between the front and back of each gap. |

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

## Preview (offline QA)

![british_whistle preview](previews/british_whistle.png)

`previews/british_whistle.png` is rendered by `blockbench/tools/render_preview.py`. It is an **offline QA rasterizer**
(orthographic, no perspective, simple Minecraft-like face shading) that reads the same cubes, UVs and textures
as the exported models and applies the pivots/rotations documented here. It is **not in-game evidence**: verify
in the client once the renderer exists. Cyan dots are the emitter points. The "item GUI" cell applies
`display.gui` from `item.json` inside a 16 px slot outline.

## Rebuilding

Sources: `blockbench/british_whistle.bbmodel` (Generic Model format so it can carry locators; groups = parts with pivots).
The `.bbmodel`, the Java models, the textures, this doc and the preview are generated from
`blockbench/tools/build_horns.py` (+ `horn_kit.py`). Edit the Python description, then run:

```
python blockbench/tools/build_horns.py
python blockbench/tools/build_docs.py
python blockbench/tools/render_preview.py
```

If you hand-edit in Blockbench instead, re-export each group to its own JSON keeping block-space coordinates and
keep the pivots in this table in sync.
