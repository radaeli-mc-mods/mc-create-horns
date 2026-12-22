# NEW Submarine Klaxon (`new_submarine_klaxon`) - Tier 4 - model rig

Forward iron grille tied to a brass bezel, three hinged louvers and a rotating crimson beacon under a full-width cap. The outline follows the grille, closed louvers and beacon cage. The grille spans X 2..14, Y 2..11, Z 0..1. Four ties reach Z 3. The 10 x 2 x 1 px blades pivot at Z 3.5 and pulse between 12 and 50 degrees at 1.25 Hz, with spring overshoot. Even the full sweep stays behind Z 1.43. The beacon cap measures 6 x 1 x 6 px.

- Overall size: 14 x 15 x 16 px; bounds in rig space (1, 1, 0) -> (15, 16, 16) px.
- Textures: `textures/block/new_submarine_klaxon/atlas*.png` (32x32, Create-style palette: brass, copper, andesite, dark iron, chrome).

## Facing and mounting convention

- Everything is modeled for **`facing=north`**: the horn mouth points to **-Z (north)**.
- The submarine klaxon is **mounted on the SOUTH face of their block space** (the mounting plate sits at z = 14..16).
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
| `models/block/new_submarine_klaxon/block.json` | static, baked: groups `root`, `body` |
| `models/block/new_submarine_klaxon/lamp.json` | moving part (partial): groups `lamp` |
| `models/block/new_submarine_klaxon/louver_top.json` | moving part (partial): groups `louver_top` |
| `models/block/new_submarine_klaxon/louver_mid.json` | moving part (partial): groups `louver_mid` |
| `models/block/new_submarine_klaxon/louver_bot.json` | moving part (partial): groups `louver_bot` |
| `models/block/new_submarine_klaxon/item.json` | full assembly at rest + display transforms |
| `models/item/new_submarine_klaxon.json` | parent `create_horns:block/new_submarine_klaxon/item` |

## Parts (hierarchy root -> body -> bell(s) -> actuator(s))

| Part | Role | File | Parent | Pivot (px, rig space) | Main motion axis | Suggested range |
| :-- | :-- | :-- | :-- | :-- | :-- | :-- |
| `root` | root | `block.json` | - | (8, 6.5, 16) | static | - |
| `body` | body | `block.json` | `root` | (8, 6.5, 9) | static | - |
| `lamp` | actuator | `lamp.json` | `body` | (8, 13.5, 9) | continuous Y rotation + fullbright emissive when sounding | rotY 420 deg/s while active (decelerates on release); fullbright light override when active |
| `louver_top` | actuator | `louver_top.json` | `body` | (8, 9.5, 3.5) | rotation about X (top hinge; positive swings louver open) | 0 deg closed -> +50 deg open synced to rhythmic dive pulse |
| `louver_mid` | actuator | `louver_mid.json` | `body` | (8, 7.5, 3.5) | rotation about X (top hinge; positive swings louver open) | 0 deg closed -> +50 deg open synced to rhythmic dive pulse |
| `louver_bot` | actuator | `louver_bot.json` | `body` | (8, 5.5, 3.5) | rotation about X (top hinge; positive swings louver open) | 0 deg closed -> +50 deg open synced to rhythmic dive pulse |

## Emitter points

Locators in the `.bbmodel`; positions in rig space at rest. The particle renderer rotates the rest positions with the block facing only.

| Name | Parent part | Position (px) | Direction | Use |
| :-- | :-- | :-- | :-- | :-- |
| `emitter_mouth` | `body` | (8, 6.5, 1) | (0, 0, -1) | front louvered mouth (dive sound pulse / underwater bubble bursts) |

## Collision / selection box suggestions (facing north, px)

| Shape | Box | Note |
| :-- | :-- | :-- |
| collision | (1, 1, 1) -> (15, 16, 16) | unchanged from submarine_klaxon |
| outline | rest pose | flange, casing, ribs, closed louvers, grille with ties and beacon cage |

Rotate these with the same facing rotation as the model.

## Animation intent (base doc section 4) mapped to parts

| Base doc | Parts and motion |
| :-- | :-- |
| Beacon lights up (fullbright) and rotates continuously | `lamp`: spins continuously around Y (~420 deg/s) and switches to fullbright light override while active. |
| Front louvers open and close synced to the rhythmic dive pulse | `louver_top/mid/bot` swing +50 deg open about X on each rhythmic dive pulse and snap shut on release. |
| Underwater muffled audio + bubble bursts | when waterlogged, plays `_muffled` to listeners above water and expels bursts of underwater bubbles from `emitter_mouth` on each louver opening. |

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

![new_submarine_klaxon preview](previews/new_submarine_klaxon.png)

`previews/new_submarine_klaxon.png` is rendered by `blockbench/tools/render_preview.py`. It is an **offline QA rasterizer**
(orthographic, no perspective, simple Minecraft-like face shading) that reads the same cubes, UVs and textures
as the exported models and applies the pivots/rotations documented here. It is **not in-game evidence**: verify
in the client once the renderer exists. Cyan dots are the emitter points. The "item GUI" cell applies
`display.gui` from `item.json` inside a 16 px slot outline.

## Rebuilding

Sources: `blockbench/new_submarine_klaxon.bbmodel` (Generic Model format so it can carry locators; groups = parts with pivots).
The `.bbmodel`, the Java models, the textures, this doc and the preview are generated from
`blockbench/tools/build_horns.py` (+ `horn_kit.py`). Edit the Python description, then run:

```
python blockbench/tools/build_horns.py
python blockbench/tools/build_docs.py
python blockbench/tools/render_preview.py
```

If you hand-edit in Blockbench instead, re-export each group to its own JSON keeping block-space coordinates and
keep the pivots in this table in sync.
