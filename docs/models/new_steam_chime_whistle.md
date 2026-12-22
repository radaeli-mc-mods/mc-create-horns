# NEW Multi-Tone Steam Whistle (`new_steam_chime_whistle`) - Tier 3 - model rig

Three brass pipes with copper caps and slit mouths. Recessed seats and the centre rod extend 0.5 px into the bowl to keep contact during pressure lift. Command-only preview.

- Overall size: ~11 x 8 x 16 px; bounds in rig space (4, 4, 0) -> (15, 12, 16) px.
- Textures: `textures/block/new_steam_chime_whistle/atlas*.png` (32x32, Create-style palette: brass, copper, andesite, dark iron, chrome).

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
| `models/block/new_steam_chime_whistle/block.json` | static, baked: groups `root`, `body` |
| `models/block/new_steam_chime_whistle/chimes.json` | moving part (partial): groups `chimes` |
| `models/block/new_steam_chime_whistle/valve_arm.json` | moving part (partial): groups `valve_arm` |
| `models/block/new_steam_chime_whistle/valve_spring.json` | moving part (partial): groups `valve_spring` |
| `models/block/new_steam_chime_whistle/item.json` | full assembly at rest + display transforms |
| `models/item/new_steam_chime_whistle.json` | parent `create_horns:block/new_steam_chime_whistle/item` |

## Parts (hierarchy root -> body -> bell(s) -> actuator(s))

| Part | Role | File | Parent | Pivot (px, rig space) | Main motion axis | Suggested range |
| :-- | :-- | :-- | :-- | :-- | :-- | :-- |
| `root` | root | `block.json` | - | (8, 8, 16) | static | - |
| `body` | body | `block.json` | `root` | (8, 8, 13) | static | - |
| `chimes` | bell | `chimes.json` | `body` | (8, 8, 10) | steam resonance vibration: micro scale pulse + axial pressure lift (-Z) | move -Z 0.25 px under steam pressure, scale X/Y 1.00..1.03, wobble +-0.7 deg |
| `valve_arm` | actuator | `valve_arm.json` | `body` | (13.5, 8, 13) | rotation about X under tension (lever pulls down/back) | 0 deg closed -> -32 deg pulled under steam tension, shudders +-1.5 deg, snaps back on release |
| `valve_spring` | actuator | `valve_spring.json` | `body` | (13.5, 11, 11.5) | scale Y stretching as the valve arm pulls down | scale Y 1.00..1.35 synced to valve_arm angle |

## Emitter points

Locators in the `.bbmodel`; positions in rig space at rest. The particle renderer rotates the rest positions with the block facing only.

| Name | Parent part | Position (px) | Direction | Use |
| :-- | :-- | :-- | :-- | :-- |
| `emitter_relief` | `body` | (13, 8, 13.5) | (1, 0, 0) | side valve chest (final relief steam puff) |
| `emitter_chime_1` | `chimes` | (8, 11, 9) | (0, 0.35, -0.94) | top chamber labium slit (dense steam column) |
| `emitter_chime_2` | `chimes` | (4.5, 6.5, 9) | (-0.35, -0.2, -0.91) | left chamber labium slit (dense steam column) |
| `emitter_chime_3` | `chimes` | (11.5, 6.5, 9) | (0.35, -0.2, -0.91) | right chamber labium slit (dense steam column) |

## Collision / selection box suggestions (facing north, px)

| Shape | Box | Note |
| :-- | :-- | :-- |
| collision | (4, 4, 0) -> (15, 12, 16) | unchanged from steam_chime_whistle |
| outline | rest pose | staggered pipes, caps, rod, bowl, chest, flange, valve arm and spring |

Rotate these with the same facing rotation as the model.

## Animation intent (base doc section 4) mapped to parts

| Base doc | Parts and motion |
| :-- | :-- |
| Valve arm pulls under tension | `valve_arm` rotates -32 deg about X under steam tension with shudder; `valve_spring` stretches along Y in sync. |
| Dense steam columns from the 3 labium slits | steam jets emit from `emitter_chime_1..3` matching train/vehicle motion. |
| Final relief puff on close | steam relief puff at `emitter_relief` as the valve snaps shut. |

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

![new_steam_chime_whistle preview](previews/new_steam_chime_whistle.png)

`previews/new_steam_chime_whistle.png` is rendered by `blockbench/tools/render_preview.py`. It is an **offline QA rasterizer**
(orthographic, no perspective, simple Minecraft-like face shading) that reads the same cubes, UVs and textures
as the exported models and applies the pivots/rotations documented here. It is **not in-game evidence**: verify
in the client once the renderer exists. Cyan dots are the emitter points. The "item GUI" cell applies
`display.gui` from `item.json` inside a 16 px slot outline.

## Rebuilding

Sources: `blockbench/new_steam_chime_whistle.bbmodel` (Generic Model format so it can carry locators; groups = parts with pivots).
The `.bbmodel`, the Java models, the textures, this doc and the preview are generated from
`blockbench/tools/build_horns.py` (+ `horn_kit.py`). Edit the Python description, then run:

```
python blockbench/tools/build_horns.py
python blockbench/tools/build_docs.py
python blockbench/tools/render_preview.py
```

If you hand-edit in Blockbench instead, re-export each group to its own JSON keeping block-space coordinates and
keep the pivots in this table in sync.
