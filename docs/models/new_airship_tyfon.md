# NEW Airship Tyfon (`new_airship_tyfon`) - Tier 4 - model rig

Twin brass resonators, each with one long reflection, sit on short andesite saddles. A copper band and a copper throat frame the brass. A sliding iron neck enters a fixed socket on the pressure tank. The outline follows the two mouths and the instruments at rest. The collision volumes below are unchanged. The saddles reach Y 6.25 at local Z 6..8. Each 3 px neck engages its socket by 0.75 px at rest. Recoil is staggered by two ticks. The second condensation ring starts on attack tick 4.

- Overall size: 16 x 16 x 32 px (2 blocks); bounds in rig space (0, 0, -16) -> (16, 16, 16) px.
- Textures: `textures/block/new_airship_tyfon/atlas*.png` (32x32, Create-style palette: brass, copper, andesite, dark iron, chrome).

## Facing and multiblock convention

- Modeled for **`horizontal_facing=north`**: the mouth points to **-Z (north)**.
- Two blocks in line with the facing: **`part=back`** (diaphragm chamber, origin block) and **`part=front`**
  (bell / mouth) at `back.relative(facing)`, i.e. one block toward the mouth.
- The horn **stands on the floor** of its block spaces (plinth / cradle at y = 0). It is not wall-mounted.
- **Rig space = BACK block space.** The front block occupies **z = -16..0** in that space.
  `block_back.json` is in back-block space (0..16); `block_front.json` is exported in **its own** block space
  (0..16, i.e. rig z + 16). Partials (`bell.json`, `piston.json`) are in **back-block space**, so render them
  from the back block's block entity / Visual (the assembly reaches z = -16 at rest).
  The block entity render bounding box must therefore cover both blocks.
- Blockstate rotations (both parts): north none, east `y: 90`, south `y: 180`, west `y: 270`.


## Files

| File | Content |
| :-- | :-- |
| `models/block/new_airship_tyfon/block_back.json` | static, baked: groups `root`, `body` |
| `models/block/new_airship_tyfon/bell_left.json` | moving part (partial): groups `bell_left` |
| `models/block/new_airship_tyfon/bell_right.json` | moving part (partial): groups `bell_right` |
| `models/block/new_airship_tyfon/needle.json` | moving part (partial): groups `needle` |
| `models/block/new_airship_tyfon/valve.json` | moving part (partial): groups `valve` |
| `models/block/new_airship_tyfon/block_front.json` | static, baked: groups `cradle` |
| `models/block/new_airship_tyfon/item.json` | full assembly at rest + display transforms |
| `models/item/new_airship_tyfon.json` | parent `create_horns:block/new_airship_tyfon/item` |

## Parts (hierarchy root -> body -> bell(s) -> actuator(s))

| Part | Role | File | Parent | Pivot (px, rig space) | Main motion axis | Suggested range |
| :-- | :-- | :-- | :-- | :-- | :-- | :-- |
| `root` | root | `block_back.json` | - | (8, 0, 8) | static | - |
| `body` | body | `block_back.json` | `root` | (8, 9, 8) | static | - |
| `bell_left` | bell | `bell_left.json` | `body` | (4, 9, 0) | heavy alternating acoustic recoil + slow resonance breathing | recoil +0.4 px Z on attack, scale X/Y 1.00..1.025 out-of-phase between bells |
| `bell_right` | bell | `bell_right.json` | `body` | (12, 9, 0) | heavy alternating acoustic recoil + slow resonance breathing | recoil +0.4 px Z on attack, scale X/Y 1.00..1.025 out-of-phase between bells |
| `needle` | actuator | `needle.json` | `body` | (15.5, 9, 8) | rotation about X across the east manometer dial (negative = clockwise into red zone) | 0 deg rest (bottom-left) -> -175 deg red zone (overshoot -190), trembles +-8 deg in loop |
| `valve` | actuator | `valve.json` | `body` | (1, 9, 8) | translation along -X (side pressure-relief pop on release) | 0 rest -> -1.2 px outward on pressure drop, damped spring return |
| `cradle` | body | `block_front.json` | `root` | (8, 0, -8) | static | - |

## Emitter points

Locators in the `.bbmodel`; positions in rig space at rest. The particle renderer rotates the rest positions with the block facing only.

| Name | Parent part | Position (px) | Direction | Use |
| :-- | :-- | :-- | :-- | :-- |
| `emitter_bleed` | `body` | (0, 9, 8) | (-1, 0, 0) | west bleed valve (fine jet on pressure drop) |
| `emitter_left` | `bell_left` | (4, 9, -16) | (0, 0, -1) | left giant resonator mouth (alternating condensation rings) |
| `emitter_right` | `bell_right` | (12, 9, -16) | (0, 0, -1) | right giant resonator mouth (alternating condensation rings) |

## Collision / selection box suggestions (facing north, px)

| Shape | Box | Note |
| :-- | :-- | :-- |
| part=back (back space) | (0, 0, 0) -> (16, 16, 16) | full block |
| part=front (its own space) | (0, 0, 0) -> (16, 14, 16) | twin resonators + cradle |

Rotate these with the same facing rotation as the model.

## Animation intent (base doc section 4) mapped to parts

| Base doc | Parts and motion |
| :-- | :-- |
| Manometer needle jumps to the red zone and trembles | `needle`: sweeps -175 deg (clockwise into crimson danger zone, overshoot -190) on attack and trembles +-8 deg during loop. |
| Alternating condensation rings from the two mouths | rings alternate between `emitter_left` and `emitter_right`; `bell_left` and `bell_right` recoil and breathe out of phase. |
| Fine lateral bleed jet on pressure drop | `valve` pops -1.2 px along -X and emits a fine steam jet at `emitter_bleed` on release. |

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

![new_airship_tyfon preview](previews/new_airship_tyfon.png)

`previews/new_airship_tyfon.png` is rendered by `blockbench/tools/render_preview.py`. It is an **offline QA rasterizer**
(orthographic, no perspective, simple Minecraft-like face shading) that reads the same cubes, UVs and textures
as the exported models and applies the pivots/rotations documented here. It is **not in-game evidence**: verify
in the client once the renderer exists. Cyan dots are the emitter points. The "item GUI" cell applies
`display.gui` from `item.json` inside a 16 px slot outline.

## Rebuilding

Sources: `blockbench/new_airship_tyfon.bbmodel` (Generic Model format so it can carry locators; groups = parts with pivots).
The `.bbmodel`, the Java models, the textures, this doc and the preview are generated from
`blockbench/tools/build_horns.py` (+ `horn_kit.py`). Edit the Python description, then run:

```
python blockbench/tools/build_horns.py
python blockbench/tools/build_docs.py
python blockbench/tools/render_preview.py
```

If you hand-edit in Blockbench instead, re-export each group to its own JSON keeping block-space coordinates and
keep the pivots in this table in sync.
