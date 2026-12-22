# NEW 5-Chime Train Horn (`new_diesel_train_horn`) - Tier 3 - model rig

Three forward bells and two rear bells on an iron manifold. The rear flares incorporate their ferrules. Both risers extend 0.25 px into the manifold. Brass lips with one bright streak per side surround five recessed mouths. Command-only preview.

- Overall size: ~14 x 14 x 16 px; bounds in rig space (1, 0, 0) -> (15, 14, 16) px.
- Textures: `textures/block/new_diesel_train_horn/atlas*.png` (32x32, Create-style palette: brass, copper, andesite, dark iron, chrome).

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
| `models/block/new_diesel_train_horn/block.json` | static, baked: groups `root`, `body` |
| `models/block/new_diesel_train_horn/manifold.json` | moving part (partial): groups `manifold` |
| `models/block/new_diesel_train_horn/chime_1.json` | moving part (partial): groups `chime_1` |
| `models/block/new_diesel_train_horn/chime_2.json` | moving part (partial): groups `chime_2` |
| `models/block/new_diesel_train_horn/chime_3.json` | moving part (partial): groups `chime_3` |
| `models/block/new_diesel_train_horn/chime_4.json` | moving part (partial): groups `chime_4` |
| `models/block/new_diesel_train_horn/chime_5.json` | moving part (partial): groups `chime_5` |
| `models/block/new_diesel_train_horn/item.json` | full assembly at rest + display transforms |
| `models/item/new_diesel_train_horn.json` | parent `create_horns:block/new_diesel_train_horn/item` |

## Parts (hierarchy root -> body -> bell(s) -> actuator(s))

| Part | Role | File | Parent | Pivot (px, rig space) | Main motion axis | Suggested range |
| :-- | :-- | :-- | :-- | :-- | :-- | :-- |
| `root` | root | `block.json` | - | (8, 4, 16) | static | - |
| `body` | body | `block.json` | `root` | (8, 4, 12) | static | - |
| `manifold` | body | `manifold.json` | `body` | (8, 7.5, 10) | solid structural recoil along +Z on attack (carries all 5 chimes) | move +Z 1.5 px on attack, settles with heavy damped spring |
| `chime_1` | bell | `chime_1.json` | `manifold` | (3, 8, 8) | individual resonance jitter proportional to bell length (rotX/Y + micro move) | rot +-0.8 deg, move +-0.12 px; chime 1 slowest -> chime 5 fastest |
| `chime_2` | bell | `chime_2.json` | `manifold` | (8, 8, 8) | individual resonance jitter proportional to bell length (rotX/Y + micro move) | rot +-0.8 deg, move +-0.12 px; chime 1 slowest -> chime 5 fastest |
| `chime_3` | bell | `chime_3.json` | `manifold` | (13, 8, 8) | individual resonance jitter proportional to bell length (rotX/Y + micro move) | rot +-0.8 deg, move +-0.12 px; chime 1 slowest -> chime 5 fastest |
| `chime_4` | bell | `chime_4.json` | `manifold` | (5, 12, 10) | individual resonance jitter proportional to bell length (rotX/Y + micro move) | rot +-0.8 deg, move +-0.12 px; chime 1 slowest -> chime 5 fastest |
| `chime_5` | bell | `chime_5.json` | `manifold` | (11, 12, 10) | individual resonance jitter proportional to bell length (rotX/Y + micro move) | rot +-0.8 deg, move +-0.12 px; chime 1 slowest -> chime 5 fastest |

## Emitter points

Locators in the `.bbmodel`; positions in rig space at rest. The particle renderer rotates the rest positions with the block facing only.

| Name | Parent part | Position (px) | Direction | Use |
| :-- | :-- | :-- | :-- | :-- |
| `emitter_1` | `chime_1` | (3, 8, 0) | (0, 0, -1) | front chime 1 mouth (forward blast) |
| `emitter_2` | `chime_2` | (8, 8, 1) | (0, 0, -1) | front chime 2 mouth (forward blast) |
| `emitter_3` | `chime_3` | (13, 8, 3) | (0, 0, -1) | front chime 3 mouth (forward blast) |
| `emitter_4` | `chime_4` | (5, 12, 14) | (0, 0, 1) | rear chime 4 mouth (backward blast) |
| `emitter_5` | `chime_5` | (11, 12, 13) | (0, 0, 1) | rear chime 5 mouth (backward blast) |

## Collision / selection box suggestions (facing north, px)

| Shape | Box | Note |
| :-- | :-- | :-- |
| collision | (1, 0, 0) -> (15, 14, 16) | unchanged from diesel_train_horn |
| outline | rest pose | five open rims, flares, tubes, risers, manifold, bracket, inlet and plate |

Rotate these with the same facing rotation as the model.

## Animation intent (base doc section 4) mapped to parts

| Base doc | Parts and motion |
| :-- | :-- |
| Solid structural recoil (1.5 px) of the assembly | `manifold`: kicks +1.5 px along +Z on attack (carrying all 5 child chimes), settling with a heavy damped spring. |
| Bidirectional air blast | compressed-air jets from `emitter_1..3` (-Z) and `emitter_4..5` (+Z). |
| Each of the 5 chimes vibrates at its own frequency/phase proportional to length | `chime_1` (longest) vibrates lowest/slowest through `chime_5` (shortest) highest/fastest. |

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

![new_diesel_train_horn preview](previews/new_diesel_train_horn.png)

`previews/new_diesel_train_horn.png` is rendered by `blockbench/tools/render_preview.py`. It is an **offline QA rasterizer**
(orthographic, no perspective, simple Minecraft-like face shading) that reads the same cubes, UVs and textures
as the exported models and applies the pivots/rotations documented here. It is **not in-game evidence**: verify
in the client once the renderer exists. Cyan dots are the emitter points. The "item GUI" cell applies
`display.gui` from `item.json` inside a 16 px slot outline.

## Rebuilding

Sources: `blockbench/new_diesel_train_horn.bbmodel` (Generic Model format so it can carry locators; groups = parts with pivots).
The `.bbmodel`, the Java models, the textures, this doc and the preview are generated from
`blockbench/tools/build_horns.py` (+ `horn_kit.py`). Edit the Python description, then run:

```
python blockbench/tools/build_horns.py
python blockbench/tools/build_docs.py
python blockbench/tools/render_preview.py
```

If you hand-edit in Blockbench instead, re-export each group to its own JSON keeping block-space coordinates and
keep the pivots in this table in sync.
