# NEW Coiled Brass Bugle (`new_brass_bugle`) - Tier 2 - model rig

The top copper ferrule is painted into the brass loop, leaving the rotary cross handle proud. One reflection runs along the brass bell from throat to lip and lights the floor of the mouth. The lower ferrule stays raised.

- Overall size: 8.5 x 14 x 15 px; bounds in rig space (4, 0, 1) -> (12.5, 14, 16) px.
- Textures: `textures/block/new_brass_bugle/atlas*.png` (32x32, Create-style palette: brass, copper, andesite, dark iron, chrome).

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
| `models/block/new_brass_bugle/block.json` | static, baked: groups `root`, `body` |
| `models/block/new_brass_bugle/loop.json` | moving part (partial): groups `loop` |
| `models/block/new_brass_bugle/bell.json` | moving part (partial): groups `bell` |
| `models/block/new_brass_bugle/valve.json` | moving part (partial): groups `valve` |
| `models/block/new_brass_bugle/item.json` | full assembly at rest + display transforms |
| `models/item/new_brass_bugle.json` | parent `create_horns:block/new_brass_bugle/item` |

## Parts (hierarchy root -> body -> bell(s) -> actuator(s))

| Part | Role | File | Parent | Pivot (px, rig space) | Main motion axis | Suggested range |
| :-- | :-- | :-- | :-- | :-- | :-- | :-- |
| `root` | root | `block.json` | - | (8, 8, 16) | static | - |
| `body` | body | `block.json` | `root` | (8, 8, 14) | static | - |
| `loop` | bell | `loop.json` | `body` | (8, 8, 12) | expansion wave (+3% scale) starting from valve through the coil | scale 1.00..1.03 on attack wave + subtle harmonic pulse in loop |
| `bell` | bell | `bell.json` | `loop` | (8, 10, 6) | delayed expansion wave arriving from loop (+3% scale) + loop pulse | scale X/Y/Z 1.00..1.045 lagged ~2 ticks behind loop, continuous pulse in sustain |
| `valve` | actuator | `valve.json` | `body` | (10.5, 10, 12) | rotation about X (side rotary valve opens +35 deg) | 0 deg closed -> +35 deg open on attack, trembles in loop, fast snap close on release |

## Emitter points

Locators in the `.bbmodel`; positions in rig space at rest. The particle renderer rotates the rest positions with the block facing only.

| Name | Parent part | Position (px) | Direction | Use |
| :-- | :-- | :-- | :-- | :-- |
| `emitter_mouth` | `bell` | (8, 10, 1) | (0, 0, -1) | wide brass bugle mouth |

## Collision / selection box suggestions (facing north, px)

| Shape | Box | Note |
| :-- | :-- | :-- |
| collision | (4, 0, 1) -> (13, 14, 16) | original solid volume |
| selection | BrassBuglePreviewBlock.OUTLINE | open loop and recessed mouth at rest |

Rotate these with the same facing rotation as the model.

## Animation intent (base doc section 4) mapped to parts

| Base doc | Parts and motion |
| :-- | :-- |
| Valve opens 35 deg | `valve`: rotates +35 deg about X on attack, holds with fine tremor in loop, snaps closed quickly on release. |
| Expansion wave (+3%) travels along the loop to the mouth | `loop` pulses +3% scale first on attack; `bell` receives a lagged +4.5% wave ~2 ticks later, followed by continuous pulsation in loop. |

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

![new_brass_bugle preview](previews/new_brass_bugle.png)

`previews/new_brass_bugle.png` is rendered by `blockbench/tools/render_preview.py`. It is an **offline QA rasterizer**
(orthographic, no perspective, simple Minecraft-like face shading) that reads the same cubes, UVs and textures
as the exported models and applies the pivots/rotations documented here. It is **not in-game evidence**: verify
in the client once the renderer exists. Cyan dots are the emitter points. The "item GUI" cell applies
`display.gui` from `item.json` inside a 16 px slot outline.

## Rebuilding

Sources: `blockbench/new_brass_bugle.bbmodel` (Generic Model format so it can carry locators; groups = parts with pivots).
The `.bbmodel`, the Java models, the textures, this doc and the preview are generated from
`blockbench/tools/build_horns.py` (+ `horn_kit.py`). Edit the Python description, then run:

```
python blockbench/tools/build_horns.py
python blockbench/tools/build_docs.py
python blockbench/tools/render_preview.py
```

If you hand-edit in Blockbench instead, re-export each group to its own JSON keeping block-space coordinates and
keep the pivots in this table in sync.
