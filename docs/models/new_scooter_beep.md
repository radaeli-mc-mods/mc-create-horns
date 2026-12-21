# NEW Scooter Horn (`new_scooter_beep`) - Tier 1 - model rig

Command-only preview with a recessed two-slot grille and a continuous chrome highlight. The internal coil seat overlaps the disc by 0.5 px at rest. Uses the original Scooter Horn animator.

- Overall size: ~6 x 9 x 9 px (disc 6 x 6 x 3 px); bounds in rig space (5, 3, 7) -> (11, 12, 16) px.
- Textures: `textures/block/new_scooter_beep/atlas*.png` (32x32, Create-style palette: brass, copper, andesite, dark iron, chrome).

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
| `models/block/new_scooter_beep/block.json` | static, baked: groups `root`, `body` |
| `models/block/new_scooter_beep/disc.json` | moving part (partial): groups `disc` |
| `models/block/new_scooter_beep/grille.json` | moving part (partial): groups `grille` |
| `models/block/new_scooter_beep/item.json` | full assembly at rest + display transforms |
| `models/item/new_scooter_beep.json` | parent `create_horns:block/new_scooter_beep/item` |

## Parts (hierarchy root -> body -> bell(s) -> actuator(s))

| Part | Role | File | Parent | Pivot (px, rig space) | Main motion axis | Suggested range |
| :-- | :-- | :-- | :-- | :-- | :-- | :-- |
| `root` | root | `block.json` | - | (8, 5, 16) | static | - |
| `body` | body | `block.json` | `root` | (8, 7, 13) | static | - |
| `disc` | bell | `disc.json` | `body` | (8, 9, 11) | crisp forward push along -Z on attack | move -Z 0.4 px on attack, holds slightly forward in loop, snaps back dry on release |
| `grille` | actuator | `grille.json` | `disc` | (8, 9, 8.5) | ultra-high-frequency vibration along Z + X/Y micro-buzz, dry stop | move Z +-0.12 px, scale X/Y 1.00..1.03 at ~38 Hz; dry snap to 0 on release |

## Emitter points

Locators in the `.bbmodel`; positions in rig space at rest. They move with their parent part (apply its transform).

| Name | Parent part | Position (px) | Direction | Use |
| :-- | :-- | :-- | :-- | :-- |
| `emitter_grille` | `grille` | (8, 9, 7) | (0, 0, -1) | front grille centre (high-freq buzz arcs) |

## Collision / selection box suggestions (facing north, px)

| Shape | Box | Note |
| :-- | :-- | :-- |
| collision | (5, 3, 7) -> (11, 12, 16) | unchanged from scooter_beep |
| outline | rest mesh | disc, recessed grille, cap, coil, nut, L-stem and plate |

Rotate these with the same facing rotation as the model.

## Animation intent (base doc section 4) mapped to parts

| Base doc | Parts and motion |
| :-- | :-- |
| Initial forward push (0.4 px) | `disc`: crisp spring push -0.4 px along Z on attack. |
| Continuous ultra-high-frequency vibration on the grille | `grille`: high-frequency buzz (~38 Hz) along Z (+-0.12 px) and subtle radial scale pulse while sounding. |
| Dry stop | both `disc` and `grille` snap back crisply with heavy damping on release. |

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

![new_scooter_beep preview](previews/new_scooter_beep.png)

`previews/new_scooter_beep.png` is rendered by `blockbench/tools/render_preview.py`. It is an **offline QA rasterizer**
(orthographic, no perspective, simple Minecraft-like face shading) that reads the same cubes, UVs and textures
as the exported models and applies the pivots/rotations documented here. It is **not in-game evidence**: verify
in the client once the renderer exists. Cyan dots are the emitter points. The "item GUI" cell applies
`display.gui` from `item.json` inside a 16 px slot outline.

## Rebuilding

Sources: `blockbench/new_scooter_beep.bbmodel` (Generic Model format so it can carry locators; groups = parts with pivots).
The `.bbmodel`, the Java models, the textures, this doc and the preview are generated from
`blockbench/tools/build_horns.py` (+ `horn_kit.py`). Edit the Python description, then run:

```
python blockbench/tools/build_horns.py
python blockbench/tools/build_docs.py
python blockbench/tools/render_preview.py
```

If you hand-edit in Blockbench instead, re-export each group to its own JSON keeping block-space coordinates and
keep the pivots in this table in sync.
