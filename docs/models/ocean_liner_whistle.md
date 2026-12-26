# Ocean Liner Whistle (`ocean_liner_whistle`) - Tier 3 - model rig

Three brass bells of different heights stand on one dark manifold, each over its own bowl. The centre bell is 6 px wide and the outer ones 3 px.

- Overall size: 16 x 11 x 16 px; bounds in rig space (0, 1, 0) -> (16, 12, 16) px.
- Textures: `textures/block/ocean_liner_whistle/atlas*.png` (32x32, Create-style palette: brass, copper, andesite, dark iron, chrome).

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
| `models/block/ocean_liner_whistle/block.json` | static, baked: groups `root`, `body` |
| `models/block/ocean_liner_whistle/lever.json` | moving part (partial): groups `lever` |
| `models/block/ocean_liner_whistle/bell_mid.json` | moving part (partial): groups `bell_mid` |
| `models/block/ocean_liner_whistle/bell_low.json` | moving part (partial): groups `bell_low` |
| `models/block/ocean_liner_whistle/bell_high.json` | moving part (partial): groups `bell_high` |
| `models/block/ocean_liner_whistle/item.json` | full assembly at rest + display transforms |
| `models/item/ocean_liner_whistle.json` | parent `create_horns:block/ocean_liner_whistle/item` |

## Parts (hierarchy root -> body -> bell(s) -> actuator(s))

| Part | Role | File | Parent | Pivot (px, rig space) | Main motion axis | Suggested range |
| :-- | :-- | :-- | :-- | :-- | :-- | :-- |
| `root` | root | `block.json` | - | (8, 8, 16) | static | - |
| `body` | body | `block.json` | `root` | (8, 8, 13) | static | - |
| `lever` | actuator | `lever.json` | `body` | (8, 5.5, 13) | rotation about X (grip pulled toward the deck) | 0 deg closed -> -20 deg while sounding, spring return |
| `bell_mid` | bell | `bell_mid.json` | `body` | (1.5, 8, 11) | steam resonance: tremble about X and Y, swell and axial lift (-Z) | 0.25 px of lift, tremble +-1 deg, scale X/Y 1.00..1.03 |
| `bell_low` | bell | `bell_low.json` | `body` | (8, 8, 11) | steam resonance: tremble about X and Y, swell and axial lift (-Z) | 0.25 px of lift, tremble +-0.75 deg, scale X/Y 1.00..1.03 |
| `bell_high` | bell | `bell_high.json` | `body` | (14.5, 8, 11) | steam resonance: tremble about X and Y, swell and axial lift (-Z) | 0.25 px of lift, tremble +-1.3 deg, scale X/Y 1.00..1.03 |

## Emitter points

Locators in the `.bbmodel`; positions in rig space at rest. The particle renderer rotates the rest positions with the block facing only.

| Name | Parent part | Position (px) | Direction | Use |
| :-- | :-- | :-- | :-- | :-- |
| `emitter_low_front` | `body` | (8, 5, 10) | (0, -0.9, -0.44) | front of the low whistle gap (steam) |
| `emitter_low_back` | `body` | (8, 11, 10) | (0, 0.9, -0.44) | back of the low whistle gap (steam) |
| `emitter_mid` | `body` | (0, 8, 10) | (-0.9, 0, -0.44) | outer side of the mid whistle gap (steam) |
| `emitter_high` | `body` | (16, 8, 10) | (0.9, 0, -0.44) | outer side of the high whistle gap (steam) |

## Collision / selection box suggestions (facing north, px)

| Shape | Box | Note |
| :-- | :-- | :-- |
| collision | (4, 4, 15) -> (12, 12, 16) | deck flange |
| collision | (5, 5, 0) -> (11, 11, 15) | centre whistle |
| collision | (0, 6.5, 3) -> (3, 9.5, 14) | middle whistle |
| collision | (13, 6.5, 5) -> (16, 9.5, 14) | high whistle |
| collision | (3, 7, 12) -> (13, 9, 14) | manifold |
| outline | rest pose | equal to the item mesh |

Rotate these with the same facing rotation as the model.

## Animation intent (base doc section 4) mapped to parts

| Base doc | Parts and motion |
| :-- | :-- |
| Valve lever pulled while steam flows | `lever`: rotates to -20 deg about X with a slight tremor, then springs back against the closed stop. |
| Bells tremble under steam | `bell_*`: each lifts 0.25 px off its seat, trembles and swells around the foot of its rod at its own pace, slower the larger it is. It follows the envelope and, in Expressive, the pressure, and drops back with a small bounce. |
| Steam from the three gaps | jets alternate between the four emitters and leave the bells visible. |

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

![ocean_liner_whistle preview](previews/ocean_liner_whistle.png)

`previews/ocean_liner_whistle.png` is rendered by `blockbench/tools/render_preview.py`. It is an **offline QA rasterizer**
(orthographic, no perspective, simple Minecraft-like face shading) that reads the same cubes, UVs and textures
as the exported models and applies the pivots/rotations documented here. It is **not in-game evidence**: verify
in the client once the renderer exists. Cyan dots are the emitter points. The "item GUI" cell applies
`display.gui` from `item.json` inside a 16 px slot outline.

## Rebuilding

Sources: `blockbench/ocean_liner_whistle.bbmodel` (Generic Model format so it can carry locators; groups = parts with pivots).
The `.bbmodel`, the Java models, the textures, this doc and the preview are generated from
`blockbench/tools/build_horns.py` (+ `horn_kit.py`). Edit the Python description, then run:

```
python blockbench/tools/build_horns.py
python blockbench/tools/build_docs.py
python blockbench/tools/render_preview.py
```

If you hand-edit in Blockbench instead, re-export each group to its own JSON keeping block-space coordinates and
keep the pivots in this table in sync.
