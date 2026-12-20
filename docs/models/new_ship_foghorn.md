# NEW Freighter Foghorn (`new_ship_foghorn`) - Tier 4 - model rig

Back block: dark iron chamber with two brass bands, painted centre hoop, brass diaphragm cover with raised copper boss and painted radial ribs, side pneumatic piston (copper cylinder, chrome rod) on the east side and copper exhaust port on the west side. Front block: flared copper bell with three recessed iron bars inside a brass rim. The neck extends 1 px into the fixed socket at rest. A single saddle supports the bell above a continuous two-block iron plinth. The rod travels through a slot in the front band. ShipFoghornPreviewBlock uses separate outlines for the bell, saddle, chamber and actuator, including the piston head in the front block. Collision matches the original.

- Overall size: 16 x 16 x 30 px (2 blocks); bounds in rig space (0, 0, -14) -> (16, 16, 16) px.
- Textures: `textures/block/new_ship_foghorn/atlas*.png` (32x32, Create-style palette: brass, copper, andesite, dark iron, chrome).

## Facing and multiblock convention

- Modeled for **`horizontal_facing=north`**: the mouth points to **-Z (north)**.
- Two blocks in line with the facing: **`part=back`** (diaphragm chamber, origin block) and **`part=front`**
  (bell / mouth) at `back.relative(facing)`, i.e. one block toward the mouth.
- The horn **stands on the floor** of its block spaces (plinth / cradle at y = 0). It is not wall-mounted.
- **Rig space = BACK block space.** The front block occupies **z = -16..0** in that space.
  `block_back.json` is in back-block space (0..16); `block_front.json` is exported in **its own** block space
  (0..16, i.e. rig z + 16). Partials (`bell.json`, `piston.json`) are in **back-block space**, so render them
  from the back block's block entity / Visual (the assembly reaches z = -14 at rest).
  The block entity render bounding box must therefore cover both blocks.
- Blockstate rotations (both parts): north none, east `y: 90`, south `y: 180`, west `y: 270`.


## Files

| File | Content |
| :-- | :-- |
| `models/block/new_ship_foghorn/block_back.json` | static, baked: groups `root`, `body` |
| `models/block/new_ship_foghorn/bell.json` | moving part (partial): groups `bell` |
| `models/block/new_ship_foghorn/piston.json` | moving part (partial): groups `piston` |
| `models/block/new_ship_foghorn/block_front.json` | static, baked: groups `cradle` |
| `models/block/new_ship_foghorn/item.json` | full assembly at rest + display transforms |
| `models/item/new_ship_foghorn.json` | parent `create_horns:block/new_ship_foghorn/item` |

## Parts (hierarchy root -> body -> bell(s) -> actuator(s))

| Part | Role | File | Parent | Pivot (px, rig space) | Main motion axis | Suggested range |
| :-- | :-- | :-- | :-- | :-- | :-- | :-- |
| `root` | root | `block_back.json` | - | (8, 0, 8) | static | - |
| `body` | body | `block_back.json` | `root` | (8, 9, 8) | static | - |
| `bell` | bell | `bell.json` | `body` | (8, 9, 0) | heavy slow vibration: rotation about X/Y + recoil translation +Z (pivot = neck joint, block seam) | recoil +0.5 px on attack; wobble +-0.6 deg at 4-6 Hz; scale 1.00..1.02 |
| `piston` | actuator | `piston.json` | `body` | (15, 10, 5) | translation along +Z (recoil into the cylinder) | 0 rest -> +2 px recoiled (snap), return with damped spring |
| `cradle` | body | `block_front.json` | `root` | (8, 0, -8) | static | - |

## Emitter points

Locators in the `.bbmodel`; positions in rig space at rest. They move with their parent part (apply its transform).

| Name | Parent part | Position (px) | Direction | Use |
| :-- | :-- | :-- | :-- | :-- |
| `emitter_exhaust` | `body` | (0, 11, 10.5) | (-1, 0, 0) | side exhaust port (release puff, west side) |
| `emitter_mouth` | `bell` | (8, 9, -16) | (0, 0, -1) | 2 px ahead of the rim, front face of the front block (condensation ring / shock wave) |

## Collision / selection box suggestions (facing north, px)

| Shape | Box | Note |
| :-- | :-- | :-- |
| back collision | (0, 0, 0) -> (16, 16, 16) | full block |
| front collision | (1, 0, 0) -> (15, 16, 16) | local to the front block |
| selection | ShipFoghornPreviewBlock.FRONT / BACK | rotated unions in local coordinates |

Rotate these with the same facing rotation as the model.

## Animation intent (base doc section 4) mapped to parts

| Base doc | Parts and motion |
| :-- | :-- |
| Piston recoils 2 px with a structural jolt | `piston`: translate **+Z 2 px** in 1-2 ticks, hold during the loop, damped spring back on release. Jolt: `bell` translate +Z 0.5 px with a fast spring. |
| Fires a condensation ring / shock wave | ring particle at `emitter_mouth` on attack (direction -Z). |
| Heavy, slow vibration during the loop | `bell`: `HarmonicJitter` +-0.6 deg about X and Y at 4-6 Hz, scale 1.00..1.02. Camera shake (<= 10 blocks) is handled elsewhere. |
| Lateral exhaust puff on release | puff at `emitter_exhaust` (direction -X, west side of the back block). |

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

![new_ship_foghorn preview](previews/new_ship_foghorn.png)

`previews/new_ship_foghorn.png` is rendered by `blockbench/tools/render_preview.py`. It is an **offline QA rasterizer**
(orthographic, no perspective, simple Minecraft-like face shading) that reads the same cubes, UVs and textures
as the exported models and applies the pivots/rotations documented here. It is **not in-game evidence**: verify
in the client once the renderer exists. Cyan dots are the emitter points. The "item GUI" cell applies
`display.gui` from `item.json` inside a 16 px slot outline.

## Rebuilding

Sources: `blockbench/new_ship_foghorn.bbmodel` (Generic Model format so it can carry locators; groups = parts with pivots).
The `.bbmodel`, the Java models, the textures, this doc and the preview are generated from
`blockbench/tools/build_horns.py` (+ `horn_kit.py`). Edit the Python description, then run:

```
python blockbench/tools/build_horns.py
python blockbench/tools/build_docs.py
python blockbench/tools/render_preview.py
```

If you hand-edit in Blockbench instead, re-export each group to its own JSON keeping block-space coordinates and
keep the pivots in this table in sync.
