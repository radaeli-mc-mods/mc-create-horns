# NEW Dual Truck Air Horn (`new_truck_airhorn`) - Tier 3 - model rig

Two chrome trumpets enter fixed brass sockets on the iron distributor. Each tube extends 0.25 px into the casting at rest. The staggered hinged weather caps have a short upper reflection and a dark lower edge. The right cap follows the left by two ticks.

- Overall size: 14 x 13 x 16 px; bounds in rig space (1, 2, 0) -> (15, 15, 16) px.
- Textures: `textures/block/new_truck_airhorn/atlas*.png` (32x32, Create-style palette: brass, copper, andesite, dark iron, chrome).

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
| `models/block/new_truck_airhorn/block.json` | static, baked: groups `root`, `body` |
| `models/block/new_truck_airhorn/horn_left.json` | moving part (partial): groups `horn_left` |
| `models/block/new_truck_airhorn/cap_left.json` | moving part (partial): groups `cap_left` |
| `models/block/new_truck_airhorn/horn_right.json` | moving part (partial): groups `horn_right` |
| `models/block/new_truck_airhorn/cap_right.json` | moving part (partial): groups `cap_right` |
| `models/block/new_truck_airhorn/item.json` | full assembly at rest + display transforms |
| `models/item/new_truck_airhorn.json` | parent `create_horns:block/new_truck_airhorn/item` |

## Parts (hierarchy root -> body -> bell(s) -> actuator(s))

| Part | Role | File | Parent | Pivot (px, rig space) | Main motion axis | Suggested range |
| :-- | :-- | :-- | :-- | :-- | :-- | :-- |
| `root` | root | `block.json` | - | (8, 8, 16) | static | - |
| `body` | body | `block.json` | `root` | (8, 9, 13.5) | static | - |
| `horn_left` | bell | `horn_left.json` | `body` | (4, 10, 12) | jitter: translation X/Y and tiny rotation about X/Y (pivot = tube root) | translate +-0.15 px, rotate +-0.6 deg; left = lower/slower, right = higher/faster |
| `cap_left` | actuator | `cap_left.json` | `horn_left` | (4, 13.5, 0.5) | rotation about X through the hinge (positive = cap swings out and up) | 0 deg closed -> +75 deg open (overshoot +88 deg), flutter +-4 deg in loop, bounce on close |
| `horn_right` | bell | `horn_right.json` | `body` | (12, 10, 12) | jitter: translation X/Y and tiny rotation about X/Y (pivot = tube root) | translate +-0.15 px, rotate +-0.6 deg; left = lower/slower, right = higher/faster |
| `cap_right` | actuator | `cap_right.json` | `horn_right` | (12, 13.5, 3.5) | rotation about X through the hinge (positive = cap swings out and up) | 0 deg closed -> +75 deg open (overshoot +88 deg), flutter +-4 deg in loop, bounce on close |

## Emitter points

Locators in the `.bbmodel`; positions in rig space at rest. The particle renderer rotates the rest positions with the block facing only.

| Name | Parent part | Position (px) | Direction | Use |
| :-- | :-- | :-- | :-- | :-- |
| `emitter_left` | `horn_left` | (4, 10, 1) | (0, 0, -1) | left horn mouth (air jet) |
| `emitter_right` | `horn_right` | (12, 10, 4) | (0, 0, -1) | right horn mouth (air jet) |

## Collision / selection box suggestions (facing north, px)

| Shape | Box | Note |
| :-- | :-- | :-- |
| collision | (1, 7, 0) -> (15, 14, 12) | original horns |
| collision | (1, 2, 12) -> (15, 15, 16) | original distributor |
| selection | TruckAirhornPreviewBlock.OUTLINE | separate capped trumpets at rest |

Rotate these with the same facing rotation as the model.

## Animation intent (base doc section 4) mapped to parts

| Base doc | Parts and motion |
| :-- | :-- |
| Caps open to 75 deg (overshoot 88 deg) with a compressed-air jet | `cap_left` / `cap_right`: rotate about X to **+75 deg** via `SpringDamper` (peak ~+88 deg). Stagger the right cap 1-2 ticks. Jets at `emitter_left` / `emitter_right`. |
| Caps tremble in the flow during the loop | caps: `HarmonicJitter` +-4 deg around +75; `horn_left` / `horn_right`: jitter (+-0.15 px, +-0.6 deg), different frequencies per horn. |
| Caps fall with physical bounce when released | caps: drop to 0 with an underdamped spring that clamps at 0 (bounce = reflect velocity x 0.35 on hitting 0, 2-3 bounces). |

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

![new_truck_airhorn preview](previews/new_truck_airhorn.png)

`previews/new_truck_airhorn.png` is rendered by `blockbench/tools/render_preview.py`. It is an **offline QA rasterizer**
(orthographic, no perspective, simple Minecraft-like face shading) that reads the same cubes, UVs and textures
as the exported models and applies the pivots/rotations documented here. It is **not in-game evidence**: verify
in the client once the renderer exists. Cyan dots are the emitter points. The "item GUI" cell applies
`display.gui` from `item.json` inside a 16 px slot outline.

## Rebuilding

Sources: `blockbench/new_truck_airhorn.bbmodel` (Generic Model format so it can carry locators; groups = parts with pivots).
The `.bbmodel`, the Java models, the textures, this doc and the preview are generated from
`blockbench/tools/build_horns.py` (+ `horn_kit.py`). Edit the Python description, then run:

```
python blockbench/tools/build_horns.py
python blockbench/tools/build_docs.py
python blockbench/tools/render_preview.py
```

If you hand-edit in Blockbench instead, re-export each group to its own JSON keeping block-space coordinates and
keep the pivots in this table in sync.
