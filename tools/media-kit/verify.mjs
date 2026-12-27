// Acceptance checks for the generated media kit: K-C1 to K-C5 and K-C7.
import { readFile } from "node:fs/promises";
import { createRequire } from "node:module";
import path from "node:path";
import { fileURLToPath } from "node:url";
import { findKitRoot } from "./shared.mjs";

const SECTIONS = {
  hero: { height: 520, tolerance: 0 },
  light: { height: 703, tolerance: 2 },
  medium: { height: 703, tolerance: 2 },
  heavy: { height: 1394, tolerance: 2 },
  colossal: { height: 1279, tolerance: 2 },
};
const PANELS = [3, 3, 5, 4];
const FORBIDDEN = ["tier", "blocks", "range", "hearing"];

const here = path.dirname(fileURLToPath(import.meta.url));
const renders = path.join(here, "assets/renders");
const gallery = path.resolve(here, "../../docs/gallery/media-kit");

const failures = [];
const check = (ok, message) => {
  if (!ok) failures.push(message);
};

async function renderedAssets(sharp, manifest) {
  check(manifest.blockAssets.length === 16, "K-C1: expected 16 recipes");
  const provenance = JSON.parse(
    await readFile(path.join(renders, "provenance.json"), "utf8"),
  );
  for (const { id } of manifest.blockAssets) {
    const file = path.join(renders, `${id}.png`);
    const { width, height, channels, space } = await sharp(file).metadata();
    check(
      width === 1024 && height === 1024 && channels === 4 && space === "srgb",
      `K-C1: ${id} is ${width}x${height}, ${channels} channels`,
    );
    const alpha = await sharp(file).extractChannel("alpha").raw().toBuffer();
    let minX = width,
      minY = height,
      maxX = -1,
      maxY = -1;
    for (let i = 0; i < alpha.length; i++) {
      if (!alpha[i]) continue;
      const x = i % width,
        y = Math.floor(i / width);
      minX = Math.min(minX, x);
      maxX = Math.max(maxX, x);
      minY = Math.min(minY, y);
      maxY = Math.max(maxY, y);
    }
    const side = Math.max(maxX - minX, maxY - minY) + 1;
    check(side >= 899 && side <= 903, `K-C1: ${id} visible side is ${side}px`);
    console.log(`${id}: ${width}x${height}, visible side ${side}px`);
    const record = provenance.find((entry) => entry.id === id);
    check(
      record?.files?.length &&
        record.files.every((f) => /^[0-9a-f]{64}$/.test(f.sha256)),
      `K-C1: ${id} has no files[].sha256 in provenance.json`,
    );
    check(
      /^[0-9a-f]{40}$/.test(record?.engine),
      `K-C1: ${id} has no engine commit in provenance.json`,
    );
  }
}

async function dimensions(sharp) {
  for (const [id, { height, tolerance }] of Object.entries(SECTIONS)) {
    const size = await sharp(path.join(gallery, `${id}.png`)).metadata();
    check(
      size.width === 1600 && Math.abs(size.height - height) <= tolerance,
      `K-C3: ${id} is ${size.width}x${size.height}, expected 1600x${height}`,
    );
    console.log(`${id}.png: ${size.width}x${size.height}`);
  }
}

function structure(html) {
  const sections = html.match(/<section\b[\s\S]*?<\/section>/g) ?? [];
  check(sections.length === 5, `K-C2: preview.html has ${sections.length} sections`);
  const hero = sections.filter((s) => /class="card hero-group"/.test(s));
  const showcases = sections.filter((s) => /class="card showcase"/.test(s));
  check(hero.length === 1, "K-C4: expected one hero section");
  const art = hero[0]?.split('<div class="art">')[1] ?? "";
  const images = art.match(/<img\b/g)?.length ?? 0;
  check(images === 6, `K-C4: hero has ${images} .art img, expected 6`);
  check(showcases.length === 4, "K-C4: expected four showcase sections");
  showcases.forEach((section, i) => {
    const panels = section.match(/<article class="panel"/g)?.length ?? 0;
    check(
      panels === PANELS[i],
      `K-C4: showcase ${i + 1} has ${panels} panels, expected ${PANELS[i]}`,
    );
  });
}

// Text a reader or screen reader gets: CSS, markup and embedded files are not copy.
function visibleText(html) {
  const alts = [...html.matchAll(/\balt="([^"]*)"/g)].map((m) => m[1]);
  const text = html
    .replace(/<style[\s\S]*?<\/style>/g, " ")
    .replace(/<[^>]*>/g, " ");
  return [text, ...alts].join(" ");
}

function forbiddenTerms(sources) {
  for (const [name, text] of Object.entries(sources))
    for (const term of FORBIDDEN)
      check(
        !text.toLowerCase().includes(term),
        `K-C5: "${term}" found in ${name}`,
      );
}

function luminance(hex) {
  const [r, g, b] = [1, 3, 5].map((at) => {
    const c = parseInt(hex.slice(at, at + 2), 16) / 255;
    return c <= 0.04045 ? c / 12.92 : ((c + 0.055) / 1.055) ** 2.4;
  });
  return 0.2126 * r + 0.7152 * g + 0.0722 * b;
}

function contrast(manifest, theme) {
  for (const [id, section] of Object.entries(manifest.sections)) {
    const tokens = { ...theme.tokens, ...section.tokens };
    // Every section is painted with the same cream vignette.
    const edge = tokens["cream-edge"];
    const [light, dark] = [luminance(edge), luminance(tokens["ink-soft"])].sort(
      (a, b) => b - a,
    );
    const ratio = (light + 0.05) / (dark + 0.05);
    check(ratio >= 4.5, `K-C7: ${id} contrast is ${ratio.toFixed(2)}:1`);
    console.log(`${id}: ink-soft on ${edge} = ${ratio.toFixed(2)}:1`);
  }
}

try {
  const kitRoot = findKitRoot();
  const sharp = createRequire(path.join(kitRoot, "package.json"))("sharp");
  const manifestText = await readFile(
    path.join(here, "manifests/media-kit.json"),
    "utf8",
  );
  const manifest = JSON.parse(manifestText);
  const theme = JSON.parse(
    await readFile(
      path.resolve(here, "manifests", manifest.theme, "theme.json"),
      "utf8",
    ),
  );
  const html = await readFile(path.join(gallery, "preview.html"), "utf8");

  await renderedAssets(sharp, manifest);
  await dimensions(sharp);
  structure(html);
  forbiddenTerms({
    "manifests/media-kit.json": manifestText,
    "preview.html": visibleText(html),
  });
  contrast(manifest, theme);
} catch (error) {
  failures.push(error.message);
}

if (failures.length) {
  console.error(failures.join("\n"));
  process.exitCode = 1;
} else console.log("Media kit verified: K-C1 to K-C5 and K-C7.");
