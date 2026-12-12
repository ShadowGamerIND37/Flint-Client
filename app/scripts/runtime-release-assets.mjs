#!/usr/bin/env node
// Build the per-Minecraft-line TGGClient runtime jars and a hash-pinned manifest for GitHub Releases.
// Usage: node app/scripts/runtime-release-assets.mjs <version>
import { createHash } from "node:crypto";
import { copyFileSync, mkdirSync, readFileSync, rmSync, statSync, writeFileSync } from "node:fs";
import { join, resolve } from "node:path";
import { spawnSync } from "node:child_process";

const root = resolve(import.meta.dirname, "../..");
const gameRuntime = join(root, "game-runtime");
const version = process.argv[2];
if (!/^\d+\.\d+\.\d+$/.test(version ?? "")) throw new Error("Supply a plain release version, for example 1.0.6.");
const packageVersion = JSON.parse(readFileSync(join(root, "app/package.json"), "utf8")).version;
if (version !== packageVersion) throw new Error(`Tag version ${version} does not match app/package.json (${packageVersion}).`);

const lines = [
  ["26.3", "26.3", "main"],
  ["26.2", "26.2", "main"],
  ["26.1", "26.1.2", "main"],
  ["1.21.11", "1.21.11", "legacy"],
  ["1.21.10", "1.21.10", "legacy"],
  ["1.21.1", "1.21.1", "legacy"],
  ["1.19.2", "1.19.2", "legacy"],
  ["1.19", "1.19", "legacy"],
  ["1.8.9", "1.8.9", "legacy189"],
];
const out = join(root, "app/src-tauri/target.noindex/runtime-release-assets");
rmSync(out, { recursive: true, force: true });
mkdirSync(out, { recursive: true });
const manifest = { schema: 1, version, runtimes: {} };
const windows = process.platform === "win32";

for (const [line, minecraft, project] of lines) {
  const gradle = ["clean", "build", "--no-daemon", "--console=plain", ...(project === "main" || project === "legacy189" ? [] : [`-Pminecraft_version=${minecraft}`])];
  const args = [...(project === "legacy" ? ["-p", "legacy"] : project === "legacy189" ? ["-p", "legacy189"] : []), ...gradle];
  const result = spawnSync(windows ? ".\\gradlew.bat" : "./gradlew", args, { cwd: gameRuntime, stdio: "inherit", shell: windows });
  if (result.status !== 0) throw new Error(`Gradle build failed for Minecraft ${line} (exit ${result.status}).`);

  const source = project === "main"
    ? join(gameRuntime, `build/libs/tgglauncher-game-runtime-${version}.jar`)
    : join(gameRuntime, `build/mc-${line}/libs/tgglauncher-game-runtime-${version}+${line}.jar`);
  const asset = `tggclient-runtime-${line}.jar`;
  const target = join(out, asset);
  copyFileSync(source, target);
  const bytes = readFileSync(target);
  manifest.runtimes[line] = {
    asset,
    size: statSync(target).size,
    sha256: createHash("sha256").update(bytes).digest("hex"),
  };
  console.log(`Prepared ${asset} (${bytes.length} bytes).`);
}

writeFileSync(join(out, "tggclient-runtimes.json"), `${JSON.stringify(manifest, null, 2)}\n`);
console.log(`Runtime assets and manifest are ready in ${out}.`);
