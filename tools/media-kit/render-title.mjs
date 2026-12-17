// Renders the title artwork with the Scooter Horn and Bulb Horn peeking out from behind it, placed exactly as
// at rest in the video intro (videos/src/components/TitleIntroStage.tsx, layoutFor):
//   docs/gallery/horns_&_whistles_horns.png   full size, trimmed, transparent
//   tools/media-kit/assets/title.png          the same, 1400 px wide, for the media kit hero
//
// The horns are frame 0 of the Blockbench frame sequences, exported with:
//   python blockbench/tools/render_anim.py --export
//
// Usage (repository root): node tools/media-kit/render-title.mjs
import { existsSync, readFileSync } from "node:fs";
import { createRequire } from "node:module";
import path from "node:path";
import { fileURLToPath } from "node:url";
import { findKitRoot } from "./shared.mjs";

const here = path.dirname(fileURLToPath(import.meta.url));
const repo = path.resolve(here, "../..");
const anim = path.join(repo, "videos/public/anim");
const TITLE = path.join(repo, "docs/gallery/horns_&_whistles.png");
const OUT_FULL = path.join(repo, "docs/gallery/horns_&_whistles_horns.png");
const OUT_KIT = path.join(here, "assets/title.png");
const KIT_WIDTH = 1400;

// Video layout constants (videos/src/data/clips.ts and intro.ts): the horns are fitted against the
// 1080 px frame there, so the same fit is reproduced here to keep their exact size and offset.
const VIDEO_WIDTH = 1080;
const VIDEO_TITLE_WIDTH = 760;
const GROUP_MARGIN_X = 24;
// Back to front; both are on the "behind" layer, under the title.
const SHOTS = ["scooter_beep_title", "bulb_horn_title"];

const sharp = createRequire(path.join(findKitRoot(), "package.json"))("sharp");

function loadShot(id) {
  const metaFile = path.join(anim, `${id}.json`);
  const frame = path.join(anim, id, "0000.png");
  if (!existsSync(metaFile) || !existsSync(frame))
    throw Error(
      `Missing frame sequence ${id}. Run from the repository root:\n  python blockbench/tools/render_anim.py --export`,
    );
  const meta = JSON.parse(readFileSync(metaFile, "utf8"));
  if (!meta.placement) throw Error(`${id}: not a title-scene shot (no placement)`);
  return { meta, frame };
}

// Same maths as layoutFor().boxOf in TitleIntroStage, in video pixels, returned as fractions of the title.
function placement(meta) {
  const title = { left: (VIDEO_WIDTH - VIDEO_TITLE_WIDTH) / 2, width: VIDEO_TITLE_WIDTH };
  const titleHeight = VIDEO_TITLE_WIDTH * TITLE_ASPECT;
  const pl = meta.placement;
  const box = {
    left: title.left + pl.x * title.width,
    top: pl.y * titleHeight,
    width: pl.w * title.width,
    height: pl.h * titleHeight,
  };
  const root = {
    x: box.left + (meta.anchors.root[0] / meta.width) * box.width,
    y: box.top + (meta.anchors.root[1] / meta.height) * box.height,
  };
  const maxRight = VIDEO_WIDTH - GROUP_MARGIN_X;
  const right = box.left + box.width;
  const k = Math.min(
    1,
    right > maxRight ? (maxRight - root.x) / (right - root.x) : 1,
    box.left < GROUP_MARGIN_X ? (root.x - GROUP_MARGIN_X) / (root.x - box.left) : 1,
  );
  return {
    x: (root.x - (root.x - box.left) * k - title.left) / title.width,
    y: (root.y - (root.y - box.top) * k) / titleHeight,
    w: (box.width * k) / title.width,
    h: (box.height * k) / titleHeight,
  };
}

const titleMeta = await sharp(TITLE).metadata();
const TITLE_ASPECT = titleMeta.height / titleMeta.width;
const shots = SHOTS.map(loadShot);

// Size the title so the sprites keep their exported pixels (the scene's scale, before the video fit).
const first = shots[0].meta;
const titleWidth = Math.round(first.width / first.placement.w);
const titleHeight = Math.round(titleWidth * TITLE_ASPECT);

const layers = shots.map(({ meta, frame }) => {
  const p = placement(meta);
  return {
    left: Math.round(p.x * titleWidth),
    top: Math.round(p.y * titleHeight),
    width: Math.round(p.w * titleWidth),
    height: Math.round(p.h * titleHeight),
    frame,
  };
});
const titleInput = await sharp(TITLE).resize(titleWidth, titleHeight).png().toBuffer();

// Canvas covering the title and every horn, shifted so nothing has negative coordinates.
const minX = Math.min(0, ...layers.map((l) => l.left));
const minY = Math.min(0, ...layers.map((l) => l.top));
const maxX = Math.max(titleWidth, ...layers.map((l) => l.left + l.width));
const maxY = Math.max(titleHeight, ...layers.map((l) => l.top + l.height));

const composites = [];
for (const l of layers)
  composites.push({
    input: await sharp(l.frame).resize(l.width, l.height, { fit: "fill" }).png().toBuffer(),
    left: l.left - minX,
    top: l.top - minY,
  });
composites.push({ input: titleInput, left: -minX, top: -minY });

const full = await sharp({
  create: {
    width: maxX - minX,
    height: maxY - minY,
    channels: 4,
    background: { r: 0, g: 0, b: 0, alpha: 0 },
  },
})
  .composite(composites)
  .png()
  .toBuffer();
const trimmed = await sharp(full).trim({ threshold: 0 }).png().toBuffer();

await sharp(trimmed).png({ compressionLevel: 9 }).toFile(OUT_FULL);
const info = await sharp(trimmed)
  .resize(KIT_WIDTH)
  .png({ compressionLevel: 9 })
  .toFile(OUT_KIT);
const { width, height } = await sharp(trimmed).metadata();
console.log(`${path.relative(repo, OUT_FULL)}: ${width}x${height}`);
console.log(`${path.relative(repo, OUT_KIT)}: ${info.width}x${info.height}`);
