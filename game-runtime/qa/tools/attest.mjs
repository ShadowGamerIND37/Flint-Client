// The TGG Client launcher's launch attestation for a QA game (anti-tamper is enforced: a game the TGG Client launcher didn't start runs
// with TGG Client's features off, see game-runtime/.../integrity/Integrity.java). The QA runners call attestEnv() right before
// they start the game — after game.lock is taken, because a signature is only accepted for 10 minutes — and pass what it
// returns as the game's environment, exactly as the launcher does (app/src-tauri/src/integrity.rs: companions in
// <game>/support, TGGCLIENT_ATTEST* in the environment).
//
// The signer is the launcher's own code: the app's test binary (built with the dev launch key baked in, as every local build
// bakes it), whose ignored test `integrity::tests::emit_attestation_for_qa` writes the companions and the signed props.
//   TGGCLIENTQA_ATTEST unset: that binary at DEFAULT_EMITTER, when it exists (otherwise no attestation, with a warning)
//   TGGCLIENTQA_ATTEST=<exe>: that test binary instead
//   TGGCLIENTQA_ATTEST=off:   no attestation and no companions — a copied jar in a foreign launcher (TGG Client stays off)
// Refresh the binary after the key or integrity.rs changes: cargo test --no-default-features --no-run in app/src-tauri, then
// copy the printed "unittests src/lib.rs" executable to DEFAULT_EMITTER.
import { spawnSync } from "node:child_process";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";

export const DEFAULT_EMITTER = path.join(os.homedir(), "TGGQA", "scripts", "attest", "tggclient-attest-emit.exe");
const KEYS = ["TGGCLIENT_ATTEST", "TGGCLIENT_ATTEST_NONCE", "TGGCLIENT_ATTEST_BIND", "TGGCLIENT_ATTEST_DIR"];

/** The game's environment for this launch: process.env without any inherited attestation, plus a fresh one (unless off). */
export function attestEnv(game, mc) {
	const env = { ...process.env };
	for (const k of KEYS) delete env[k];
	delete env.TGGCLIENT_ATTEST_SK;
	const mode = process.env.TGGCLIENTQA_ATTEST || "";
	if (mode === "off") {
		fs.rmSync(path.join(game, "support"), { recursive: true, force: true });
		console.log("[qa] attestation: off (a foreign launch: TGG Client's features stay off)");
		return env;
	}
	const exe = mode || DEFAULT_EMITTER;
	if (!fs.existsSync(exe)) {
		console.log(`[qa] attestation: none (no signer at ${exe}); with enforcement on, TGG Client's features stay off`);
		return env;
	}
	const out = path.join(os.tmpdir(), `tggclientqa-attest-${process.pid}.txt`);
	const r = spawnSync(exe, ["integrity::tests::emit_attestation_for_qa", "--exact", "--ignored", "--nocapture"], {
		env: { ...env, TGGCLIENT_EMIT_DIR: game, TGGCLIENT_EMIT_PROFILE: "qa", TGGCLIENT_EMIT_VERSION: mc, TGGCLIENT_EMIT_OUT: out },
		encoding: "utf8",
		windowsHide: true,
	});
	let props = "";
	try {
		props = fs.readFileSync(out, "utf8");
		fs.rmSync(out, { force: true });
	} catch {
		// Reported below.
	}
	const found = [...props.matchAll(/-D(TGGCLIENT_ATTEST\w*)=(\S+)/g)];
	if (r.status !== 0 || !found.some(([, k]) => k === "TGGCLIENT_ATTEST")) {
		console.log(`[qa] attestation FAILED (signer exit ${r.status}): ${(r.stderr || "").trim().slice(-300)}`);
		return env;
	}
	for (const [, k, v] of found) env[k] = v;
	console.log("[qa] attestation: signed by the launcher's code (a genuine TGG Client launch)");
	return env;
}
