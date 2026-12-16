// Forwards prepare-assets and render to the shared engine with this mod's manifest.
import path from "node:path";
import { fileURLToPath, pathToFileURL } from "node:url";
import { findKitRoot } from "./shared.mjs";

if (!process.argv.includes("--manifest"))
  process.argv.push(
    "--manifest",
    fileURLToPath(new URL("./manifests/media-kit.json", import.meta.url)),
  );
try {
  await import(pathToFileURL(path.join(findKitRoot(), "cli.mjs")).href);
} catch (error) {
  console.error(`Media kit: ${error.message}`);
  process.exitCode = 1;
}
