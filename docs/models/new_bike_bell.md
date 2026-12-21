# NEW Bike Bell (`new_bike_bell`) - Tier 1 - model rig

Command-only handheld preview. A single chrome wall sits above the rim. The dark collar separates the stationary mount from the rotating thumb lever. Uses the original Bike Bell animator.

- Overall size: ~9 x 6 x 8 px (dome 6 x 6 x 5 incl. bolt); bounds in rig space (5, 5, 8) -> (13.5, 11, 16) px.
- Textures: `textures/block/new_bike_bell/atlas*.png` (32x32, Create-style palette: brass, copper, andesite, dark iron, chrome).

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
| `models/block/new_bike_bell/block.json` | static, baked: groups `root`, `body` |
| `models/block/new_bike_bell/dome.json` | moving part (partial): groups `dome` |
| `models/block/new_bike_bell/lever.json` | moving part (partial): groups `lever` |
| `models/block/new_bike_bell/item.json` | full assembly at rest + display transforms |
| `models/item/new_bike_bell.json` | parent `create_horns:block/new_bike_bell/item` |

## Parts (hierarchy root -> body -> bell(s) -> actuator(s))

| Part | Role | File | Parent | Pivot (px, rig space) | Main motion axis | Suggested range |
| :-- | :-- | :-- | :-- | :-- | :-- | :-- |
| `root` | root | `block.json` | - | (8, 8, 16) | static | - |
| `body` | body | `block.json` | `root` | (8, 8, 15) | static | - |
| `dome` | bell | `dome.json` | `body` | (8, 8, 13) | radial pulse and wobble | scale X/Y 1.00..1.04, wobble about X/Y +-1.5 deg |
| `lever` | actuator | `lever.json` | `body` | (8, 8, 13.5) | rotation about Z | 0 deg rest -> -45 deg pressed, spring return |

## Emitter points

Locators in the `.bbmodel`; positions in rig space at rest. They move with their parent part (apply its transform).

| Name | Parent part | Position (px) | Direction | Use |
| :-- | :-- | :-- | :-- | :-- |
| `emitter_dome` | `dome` | (8, 8, 8) | (0, 0, -1) | spark at the brass bolt |

## Collision / selection box suggestions (facing north, px)

| Shape | Box | Note |
| :-- | :-- | :-- |
| collision | (5, 5, 8) -> (14, 11, 16) | unchanged from bike_bell |
| outline: plate | (5.5, 5.5, 15) -> (10.5, 10.5, 16) | mount |
| outline: hub | (6.5, 6.5, 13) -> (9.5, 9.5, 15) | includes collar |
| outline: rim | (5, 5, 12) -> (11, 11, 13) | lip |
| outline: shell | (5.5, 5.5, 10) -> (10.5, 10.5, 12) | chrome wall |
| outline: cap | (7, 7, 9) -> (9, 9, 10) | chrome cap |
| outline: bolt | (7.5, 7.5, 8) -> (8.5, 8.5, 9) | brass bolt |
| outline: arm | (9.5, 7.5, 13) -> (12.5, 8.5, 14) | rest pose |
| outline: paddle | (12.5, 7, 12.5) -> (13.5, 10, 14.5) | rest pose |

Rotate these with the same facing rotation as the model.

## Animation intent (base doc section 4) mapped to parts

| Base doc | Parts and motion |
| :-- | :-- |
| Lever "rotates 45 deg with snap and spring return" | `lever`: rotate about Z to **-45 deg** (paddle swings down) in ~2 ticks, then `SpringDamper` back to 0 (light overshoot ~+6 deg). |
| Dome "radial micro-oscillation with subtle metallic glint" | `dome`: scale X/Y 1.00..1.04 around (8, 8, 13) with a decaying `HarmonicJitter` (~12-18 Hz), plus +-1.5 deg wobble about X/Y. Glint = particle at `emitter_dome` (no emissive texture). |
| One-shot audio | Both motions are triggered per ring; no loop state. |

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

![new_bike_bell preview](previews/new_bike_bell.png)

`previews/new_bike_bell.png` is rendered by `blockbench/tools/render_preview.py`. It is an **offline QA rasterizer**
(orthographic, no perspective, simple Minecraft-like face shading) that reads the same cubes, UVs and textures
as the exported models and applies the pivots/rotations documented here. It is **not in-game evidence**: verify
in the client once the renderer exists. Cyan dots are the emitter points. The "item GUI" cell applies
`display.gui` from `item.json` inside a 16 px slot outline.

## Rebuilding

Sources: `blockbench/new_bike_bell.bbmodel` (Generic Model format so it can carry locators; groups = parts with pivots).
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

The inventory icon uses the floor orientation. Hand transforms are neutral in the JSON. BikeBellPose anchors the plate to the carrying palm and guides the other hand to the paddle. BikeBellCycle schedules a four-tick reach and a two-tick pull before the first strike. Holding use repeats the pull every nine ticks by default, with both arms raised.
