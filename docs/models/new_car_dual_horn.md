# NEW Dual Snail Horn (`new_car_dual_horn`) - Tier 2 - model rig

Command-only preview with stepped iron scrolls, painted inner hubs and two recessed copper mouths. A fixed axle seats both arms. Uses the original Dual Snail Horn animator and sound.

- Overall size: ~15 x 9 x 12 px; bounds in rig space (0, 3, 4) -> (15, 12, 16) px.
- Textures: `textures/block/new_car_dual_horn/atlas*.png` (32x32, Create-style palette: brass, copper, andesite, dark iron, chrome).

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
| `models/block/new_car_dual_horn/block.json` | static, baked: groups `root`, `body` |
| `models/block/new_car_dual_horn/shell_low.json` | moving part (partial): groups `shell_low` |
| `models/block/new_car_dual_horn/shell_high.json` | moving part (partial): groups `shell_high` |
| `models/block/new_car_dual_horn/item.json` | full assembly at rest + display transforms |
| `models/item/new_car_dual_horn.json` | parent `create_horns:block/new_car_dual_horn/item` |

## Parts (hierarchy root -> body -> bell(s) -> actuator(s))

| Part | Role | File | Parent | Pivot (px, rig space) | Main motion axis | Suggested range |
| :-- | :-- | :-- | :-- | :-- | :-- | :-- |
| `root` | root | `block.json` | - | (8, 6, 16) | static | - |
| `body` | body | `block.json` | `root` | (8, 6, 14) | static | - |
| `shell_low` | bell | `shell_low.json` | `body` | (7, 6, 13) | Y-bracket outward splay (+2 deg about Y) + wide slow vibration | rotY +2 deg on attack; slow wide wobble +-1.2 deg at ~6-8 Hz |
| `shell_high` | bell | `shell_high.json` | `body` | (9, 6, 13) | Y-bracket outward splay (-2 deg about Y) + fast fine out-of-phase vibration | rotY -2 deg on attack; fast fine wobble +-0.7 deg at ~14-17 Hz |

## Emitter points

Locators in the `.bbmodel`; positions in rig space at rest. The particle renderer rotates the rest positions with the block facing only.

| Name | Parent part | Position (px) | Direction | Use |
| :-- | :-- | :-- | :-- | :-- |
| `emitter_low` | `shell_low` | (3.5, 7, 4) | (0, 0, -1) | low-tone snail mouth |
| `emitter_high` | `shell_high` | (12, 7.5, 5) | (0, 0, -1) | high-tone snail mouth |

## Collision / selection box suggestions (facing north, px)

| Shape | Box | Note |
| :-- | :-- | :-- |
| collision | (0, 3, 4) -> (15, 12, 16) | unchanged from car_dual_horn |
| outline | rest mesh | open rims, necks, scrolls, brass hubs, arms, stem, relay and plate |

Rotate these with the same facing rotation as the model.

## Animation intent (base doc section 4) mapped to parts

| Base doc | Parts and motion |
| :-- | :-- |
| 2 deg opening on the Y-bracket at attack | `shell_low` rotates +2 deg about Y and `shell_high` rotates -2 deg about Y around their Y-fork pivots on attack. |
| Out-of-phase vibration between low and high shells | `shell_low`: slow, wide wobble (~6-8 Hz, +-1.2 deg); `shell_high`: fast, fine wobble (~14-17 Hz, +-0.7 deg), out of phase. |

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

![new_car_dual_horn preview](previews/new_car_dual_horn.png)

`previews/new_car_dual_horn.png` is rendered by `blockbench/tools/render_preview.py`. It is an **offline QA rasterizer**
(orthographic, no perspective, simple Minecraft-like face shading) that reads the same cubes, UVs and textures
as the exported models and applies the pivots/rotations documented here. It is **not in-game evidence**: verify
in the client once the renderer exists. Cyan dots are the emitter points. The "item GUI" cell applies
`display.gui` from `item.json` inside a 16 px slot outline.

## Rebuilding

Sources: `blockbench/new_car_dual_horn.bbmodel` (Generic Model format so it can carry locators; groups = parts with pivots).
The `.bbmodel`, the Java models, the textures, this doc and the preview are generated from
`blockbench/tools/build_horns.py` (+ `horn_kit.py`). Edit the Python description, then run:

```
python blockbench/tools/build_horns.py
python blockbench/tools/build_docs.py
python blockbench/tools/render_preview.py
```

If you hand-edit in Blockbench instead, re-export each group to its own JSON keeping block-space coordinates and
keep the pivots in this table in sync.
