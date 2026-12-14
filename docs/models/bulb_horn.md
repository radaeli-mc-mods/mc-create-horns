# Bulb Horn (`bulb_horn`) - Tier 1 - model rig

Short copper/brass flared trumpet on an andesite clamp bracket with a matte dark rubber squeeze bulb at the rear. Also a handheld item: `item.json` has tuned display transforms for hand, GUI, ground and frame.

- Overall size: ~6 x 8 x 14 px (trumpet + rubber bulb); bounds in rig space (5, 4, 2) -> (11, 12, 16) px.
- Textures: `textures/block/bulb_horn/atlas*.png` (32x32, Create-style palette: brass, copper, andesite, dark iron, chrome).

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
| `models/block/bulb_horn/block.json` | static, baked: groups `root`, `body` |
| `models/block/bulb_horn/horn.json` | moving part (partial): groups `horn` |
| `models/block/bulb_horn/bulb.json` | moving part (partial): groups `bulb` |
| `models/block/bulb_horn/item.json` | full assembly at rest + display transforms |
| `models/item/bulb_horn.json` | parent `create_horns:block/bulb_horn/item` |

## Parts (hierarchy root -> body -> bell(s) -> actuator(s))

| Part | Role | File | Parent | Pivot (px, rig space) | Main motion axis | Suggested range |
| :-- | :-- | :-- | :-- | :-- | :-- | :-- |
| `root` | root | `block.json` | - | (8, 6, 16) | static | - |
| `body` | body | `block.json` | `root` | (8, 9, 12) | static | - |
| `horn` | bell | `horn.json` | `body` | (8, 9, 8) | mouth dilation: scale X/Y around throat + slight Z pulse | scale X/Y 1.00..1.10 on honk peak, elastic decay |
| `bulb` | actuator | `bulb.json` | `body` | (8, 9, 12.5) | aggressive squash & stretch (scale Y/X/Z around bulb centre) | squeeze scale Y 0.65, X/Z 1.20 -> damped elastic spring return |

## Emitter points

Locators in the `.bbmodel`; positions in rig space at rest. They move with their parent part (apply its transform).

| Name | Parent part | Position (px) | Direction | Use |
| :-- | :-- | :-- | :-- | :-- |
| `emitter_mouth` | `horn` | (8, 9, 2) | (0, 0, -1) | horn mouth (discrete air puff) |

## Collision / selection box suggestions (facing north, px)

| Shape | Box | Note |
| :-- | :-- | :-- |
| shape (facing north) | (5, 4, 2) -> (11, 12, 16) | covers trumpet, bulb and clamp |

Rotate these with the same facing rotation as the model.

## Animation intent (base doc section 4) mapped to parts

| Base doc | Parts and motion |
| :-- | :-- |
| Aggressive squash & stretch on the bulb (-35% Y, +20% X/Z) | `bulb`: spring squeeze to scale (1.20, 0.65, 1.20) around (8, 9, 12.5) on honk, then underdamped elastic return to (1, 1, 1). |
| Mouth dilation (+10%) | `horn`: scale X/Y 1.00..1.10 around throat (8, 9, 8) slightly lagged behind the squeeze. |
| Discrete puff of particles | small air/poof puff at `emitter_mouth` on honk. |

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

![bulb_horn preview](previews/bulb_horn.png)

`previews/bulb_horn.png` is rendered by `blockbench/tools/render_preview.py`. It is an **offline QA rasterizer**
(orthographic, no perspective, simple Minecraft-like face shading) that reads the same cubes, UVs and textures
as the exported models and applies the pivots/rotations documented here. It is **not in-game evidence**: verify
in the client once the renderer exists. Cyan dots are the emitter points. The "item GUI" cell applies
`display.gui` from `item.json` inside a 16 px slot outline.

## Rebuilding

Sources: `blockbench/bulb_horn.bbmodel` (Generic Model format so it can carry locators; groups = parts with pivots).
The `.bbmodel`, the Java models, the textures, this doc and the preview are generated from
`blockbench/tools/build_horns.py` (+ `horn_kit.py`). Edit the Python description, then run:

```
python blockbench/tools/build_horns.py
python blockbench/tools/build_docs.py
python blockbench/tools/render_preview.py
```

If you hand-edit in Blockbench instead, re-export each group to its own JSON keeping block-space coordinates and
keep the pivots in this table in sync.

## Item display (handheld)

Display transforms are computed so the visible silhouette is centred for each context (left-hand values account for Minecraft mirroring the Y/Z rotation and X translation). First/third person hold the bell with the dome toward the player and the lever on the thumb side. Verify in game and tweak `translation` only if needed.
