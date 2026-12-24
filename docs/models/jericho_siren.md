# Jericho Siren (`jericho_siren`) - Tier 3 - model rig

Two pitched blades with brass tips drive a copper impeller through one shaft. Four corner posts leave the 3 px window behind the brass ring open on every side.

- Overall size: ~8 x 14 x 16 px; bounds in rig space (4, 1, 0) -> (12, 15, 16) px.
- Textures: `textures/block/jericho_siren/atlas*.png` (32x32, Create-style palette: brass, copper, andesite, dark iron, chrome).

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
| `models/block/jericho_siren/block.json` | static, baked: groups `root`, `body` |
| `models/block/jericho_siren/propeller.json` | moving part (partial): groups `propeller` |
| `models/block/jericho_siren/item.json` | full assembly at rest + display transforms |
| `models/item/jericho_siren.json` | parent `create_horns:block/jericho_siren/item` |

## Parts (hierarchy root -> body -> bell(s) -> actuator(s))

| Part | Role | File | Parent | Pivot (px, rig space) | Main motion axis | Suggested range |
| :-- | :-- | :-- | :-- | :-- | :-- | :-- |
| `root` | root | `block.json` | - | (8, 8, 16) | static | - |
| `body` | body | `block.json` | `root` | (8, 8, 10) | static | - |
| `propeller` | actuator | `propeller.json` | `body` | (8, 8, 2) | continuous rotation about Z | 0 -> 256 RPM with the pitch of the clip (times the pressure in Expressive), stops with the sound on a half turn |

## Emitter points

Locators in the `.bbmodel`; positions in rig space at rest. The particle renderer rotates the rest positions with the block facing only.

| Name | Parent part | Position (px) | Direction | Use |
| :-- | :-- | :-- | :-- | :-- |
| `emitter_west` | `body` | (4, 8, 9.5) | (-1, 0, 0) | west window (air thrown out by the impeller) |
| `emitter_east` | `body` | (12, 8, 9.5) | (1, 0, 0) | east window (air thrown out by the impeller) |

## Collision / selection box suggestions (facing north, px)

| Shape | Box | Note |
| :-- | :-- | :-- |
| collision | (4, 4, 5) -> (12, 12, 16) | drum, the blades do not collide |
| collision | (5.5, 5.5, 0) -> (10.5, 10.5, 5) | hub |
| outline | rest pose | plate, neck, drum, ring, nose, hub and blades stepped along their slope; without the blades while they turn. Drawn along the propeller itself, and without it while it turns |

Rotate these with the same facing rotation as the model.

## Animation intent (base doc section 4) mapped to parts

| Base doc | Parts and motion |
| :-- | :-- |
| Propeller spins up with the wind and coasts | `propeller`: turns about Z as fast as the siren sounds, up to 256 RPM, and in Expressive in proportion to the redstone signal. It stops with the sound on a half turn and stays there: the outline is that of the rest pose, the pixels of the hub are not. The rest slope of 22.5 deg is baked into the geometry, so the animator starts at 0. |
| Air thrown out of the side windows | fans of air alternate between `emitter_west` and `emitter_east`, growing with the spin. |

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

![jericho_siren preview](previews/jericho_siren.png)

`previews/jericho_siren.png` is rendered by `blockbench/tools/render_preview.py`. It is an **offline QA rasterizer**
(orthographic, no perspective, simple Minecraft-like face shading) that reads the same cubes, UVs and textures
as the exported models and applies the pivots/rotations documented here. It is **not in-game evidence**: verify
in the client once the renderer exists. Cyan dots are the emitter points. The "item GUI" cell applies
`display.gui` from `item.json` inside a 16 px slot outline.

## Rebuilding

Sources: `blockbench/jericho_siren.bbmodel` (Generic Model format so it can carry locators; groups = parts with pivots).
The `.bbmodel`, the Java models, the textures, this doc and the preview are generated from
`blockbench/tools/build_horns.py` (+ `horn_kit.py`). Edit the Python description, then run:

```
python blockbench/tools/build_horns.py
python blockbench/tools/build_docs.py
python blockbench/tools/render_preview.py
```

If you hand-edit in Blockbench instead, re-export each group to its own JSON keeping block-space coordinates and
keep the pivots in this table in sync.
