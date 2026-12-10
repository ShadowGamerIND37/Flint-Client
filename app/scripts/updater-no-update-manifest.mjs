#!/usr/bin/env node
// Publish a valid GitHub updater response when this release has no signed artifacts for any platform.
// This prevents a missing latest.json (404) from appearing as an update-server failure. It intentionally
// advertises no platforms, so the signed-only updater offers nothing until a signed artifact is configured.
import { readFileSync, writeFileSync } from "node:fs";

const out = process.argv[2];
if (!out) throw new Error("Supply the output path for latest.json.");

const packageJson = JSON.parse(readFileSync(new URL("../package.json", import.meta.url), "utf8"));
const notes = JSON.parse(readFileSync(new URL("../src/data/releaseNotes.json", import.meta.url), "utf8"));
const release = notes.find((entry) => entry.version === packageJson.version);
if (!release) throw new Error(`No release notes found for TGGClient ${packageJson.version}.`);

const manifest = {
  version: packageJson.version,
  notes: [release.title, release.summary, ...release.points.map((point) => `• ${point}`)].join("\n\n"),
  pub_date: new Date().toISOString(),
  platforms: {},
};
writeFileSync(out, `${JSON.stringify(manifest, null, 2)}\n`);
console.log(`Wrote a valid no-platform updater manifest for TGGClient ${packageJson.version}.`);
