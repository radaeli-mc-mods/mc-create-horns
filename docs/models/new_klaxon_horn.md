# NEW Classic Klaxon (`new_klaxon_horn`) - Tier 2 - model rig

Command-only preview. Four copper blades span 6.5 px inside a 2.5 px window. The hub and bars reach the rear plate at Z 13.5. One reflection runs along the brass cone and another crosses the drum. Uses the original sound, animator and mounting dimensions.

- Overall size: 9 x 12 x 14 px; bounds in rig space (3.5, 2, 2) -> (12.5, 14, 16) px.
- Textures: `textures/block/new_klaxon_horn/atlas*.png` (32x32, Create-style palette: brass, copper, andesite, dark iron, chrome).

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
| `models/block/new_klaxon_horn/block.json` | static, baked: groups `root`, `body` |
| `models/block/new_klaxon_horn/rotor.json` | moving part (partial): groups `rotor` |
| `models/block/new_klaxon_horn/cone.json` | moving part (partial): groups `cone` |
| `models/block/new_klaxon_horn/item.json` | full assembly at rest + display transforms |
| `models/item/new_klaxon_horn.json` | parent `create_horns:block/new_klaxon_horn/item` |

## Parts (hierarchy root -> body -> bell(s) -> actuator(s))

| Part | Role | File | Parent | Pivot (px, rig space) | Main motion axis | Suggested range |
| :-- | :-- | :-- | :-- | :-- | :-- | :-- |
| `root` | root | `block.json` | - | (8, 8, 16) | static | - |
| `body` | body | `block.json` | `root` | (8, 8, 15) | static | - |
| `rotor` | actuator | `rotor.json` | `body` | (8, 8, 12) | continuous rotation about Z | 0 -> ~720 deg/s at full loop; spin-up on attack, spin-down synced to end.ogg pitch drop |
| `cone` | bell | `cone.json` | `body` | (8, 8, 10) | scale pulse along Z + slight wobble about X/Y (pivot = throat on the drum) | scale Z 1.00..1.06, X/Y 1.00..1.03; wobble +-1 deg |

## Emitter points

Locators in the `.bbmodel`; positions in rig space at rest. The particle renderer rotates the rest positions with the block facing only.

| Name | Parent part | Position (px) | Direction | Use |
| :-- | :-- | :-- | :-- | :-- |
| `emitter_mouth` | `cone` | (8, 8, 2) | (0, 0, -1) | horn mouth (sound arcs) |

## Collision / selection box suggestions (facing north, px)

| Shape | Box | Note |
| :-- | :-- | :-- |
| collision | (3, 2, 2) -> (13, 14, 16) | unchanged from klaxon_horn |
| outline | rest pose | open mouth, flare, collar, motor envelope, strap, terminal and wall plate |

Rotate these with the same facing rotation as the model.

## Animation intent (base doc section 4) mapped to parts

| Base doc | Parts and motion |
| :-- | :-- |
| Rotor accelerates on attack | `rotor`: angular speed ramps 0 -> max (~720 deg/s) with `EnvelopeProgress` during `start`. |
| Max spin in loop with cone oscillation and sound arcs | `rotor` at max speed; `cone`: scale Z 1.00..1.06 and X/Y 1.00..1.03 pulse (~8-10 Hz) + +-1 deg wobble; arcs spawn at `emitter_mouth`. |
| Decelerates synced with the pitch drop of `end.ogg` | `rotor` speed follows the `end` envelope down to 0 (keep accumulated angle; do not snap back). Cone pulse fades with it. |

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

![new_klaxon_horn preview](previews/new_klaxon_horn.png)

`previews/new_klaxon_horn.png` is rendered by `blockbench/tools/render_preview.py`. It is an **offline QA rasterizer**
(orthographic, no perspective, simple Minecraft-like face shading) that reads the same cubes, UVs and textures
as the exported models and applies the pivots/rotations documented here. It is **not in-game evidence**: verify
in the client once the renderer exists. Cyan dots are the emitter points. The "item GUI" cell applies
`display.gui` from `item.json` inside a 16 px slot outline.

## Rebuilding

Sources: `blockbench/new_klaxon_horn.bbmodel` (Generic Model format so it can carry locators; groups = parts with pivots).
The `.bbmodel`, the Java models, the textures, this doc and the preview are generated from
`blockbench/tools/build_horns.py` (+ `horn_kit.py`). Edit the Python description, then run:

```
python blockbench/tools/build_horns.py
python blockbench/tools/build_docs.py
python blockbench/tools/render_preview.py
```

If you hand-edit in Blockbench instead, re-export each group to its own JSON keeping block-space coordinates and
keep the pivots in this table in sync.
