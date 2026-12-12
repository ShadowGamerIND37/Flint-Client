package com.tggclient.client.integrity;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The game side of the launch attestation. The golden nonce/bind/token here were produced by signing the exact message the
 * launcher builds (see app/src-tauri/src/integrity.rs, same golden vector) with a test-only private key, so a pass proves
 * the embedded public key, the message shape and the companion reading all agree with the launcher.
 */
class IntegrityTest {
	// Public half of the test-only key that produced TOKEN below. Never the production launch key.
	private static final String TEST_PUBLIC_KEY_B64 =
		"MIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8AMIIBCgKCAQEAqed5mnLB1cx4Sm2cRjGcU6CZL9UVY2eEmmdYg9VMe+TzpQ6FIGoeFveUPeqgW8kF"
			+ "U6QPT1/chh2ziNHYytg4tW14AqEvWsITut+ORWvGMJaTFxtMRyPx5cnodkgBPLNZgK1XuUraV3CEypb1zccnqlNqx/DqEqMLXFth/1+ltBkMBDB"
			+ "aXFW6o8klcPWdtvphYjaIzFGoHb6NffJqNGvXbj1EwDUJd8WI5VeBi1K+ODfwmYCXlPOql2xyirriKXnXiUjO0NPakCAKO54xfHexBe3OZ3mRAN"
			+ "modUm2CvGOQx/XFDDCB6CfbqXa29u/3cM+iyeyKYQlm90sRS5G8tmU9wIDAQAB";

	// Golden vector shared with integrity.rs's tests.
	private static final String NONCE = "ssS/ynUuXmNyfmG+beTbIA==";
	private static final String BIND = "demo|1.21.11|1";
	private static final String TOKEN =
		"QD3dhKFio/jwbmGQQEpFHiRyKvj7MblSzdOQKGDgpg/doEXUFbTorApt2jShUMfL"
		+ "88Dn84kyOBq24AOkd17byQ1NPGAE8u5+FUdrvsNvfLnx8apiwpKTsFYNAD6132jb"
		+ "UwMAFywrmNX0CiR+LvlAPkz9xDI/EJfY7ppyw87VwvR5kZupVT0rrL96Ive1J70U"
		+ "owQkafkFQmXcOSsClSX3WjxOnmjkbyMmhtscGxIw74YUx6ixyWYKdGXNyZMyuWSd"
		+ "/+30DozMzHEg62nPO8lFcNt50ww8t9uSsFU8pJ8scp6KfB5Lo0sCSUMIEkNazMOh"
		+ "JF4cSx8K7hibd6RwtuJTVQ==";
	// The 5 companion shares (hex), matching integrity.rs's SHARES.
	private static final String[] SHARES_HEX = {
		"340d54ebfc189737375ac8c1b799f0476da25929461c88f7366ad49032f5f54c",
		"5310e4f7a2b2de38baf4cc3a9da30d16394d099140fca91492ac5a1534f4eff5",
		"efda79cb5aa92d22a199e7a93c003ebca313c01c612443ee2ed5d0a5c58ffd5c",
		"94d1eb692a7158b3db84dc21e9bffb93e4dfb12c140ffcb5a7760f1eefc5bbbf",
		"e76094f40fadb57d899176b80a2685cc0e49d7adf0cfd506baa5d22a64968f47",
	};

	@AfterEach
	void clear() {
		Integrity.resetForTests();
		for (String p : new String[] {Integrity.ENV_TOKEN, Integrity.ENV_NONCE, Integrity.ENV_BIND, Integrity.ENV_DIR}) {
			System.clearProperty(p);
		}
	}

	@Test
	void noAttestationInTheEnvironmentIsNotATGGLaunch() {
		assertEquals(Integrity.Verdict.NO_LAUNCHER, Integrity.evaluateForTests(TEST_PUBLIC_KEY_B64));
	}

	@Test
	void aGenuineLauncherSignatureVerifies(@TempDir Path dir) throws Exception {
		writeAllCompanions(dir, SHARES_HEX);
		setLaunch(dir, NONCE, BIND, TOKEN);
		Integrity.setNowForTests(1L); // the golden binding's own timestamp, so the freshness check sees a just-made launch
		assertEquals(Integrity.Verdict.GENUINE, Integrity.evaluateForTests(TEST_PUBLIC_KEY_B64));
	}

	@Test
	void aCapturedLaunchReplayedLaterIsRejected(@TempDir Path dir) throws Exception {
		// The exact same valid signature and companions, checked long after the launch it was made for.
		writeAllCompanions(dir, SHARES_HEX);
		setLaunch(dir, NONCE, BIND, TOKEN);
		Integrity.setNowForTests(1L + Integrity.MAX_AGE_MS + 1000L);
		assertEquals(Integrity.Verdict.TAMPERED, Integrity.evaluateForTests(TEST_PUBLIC_KEY_B64));
	}

	@Test
	void aWrongSignatureIsRejected(@TempDir Path dir) throws Exception {
		writeAllCompanions(dir, SHARES_HEX);
		// Flip one companion's bytes: the rebuilt digest no longer matches what the signature covered.
		Path tampered = dir.resolve(Integrity.COMPANION_FILES[2]);
		writeCompanion(tampered, Integrity.COMPANION_ENTRIES[2], new byte[32]);
		setLaunch(dir, NONCE, BIND, TOKEN);
		assertEquals(Integrity.Verdict.TAMPERED, Integrity.evaluateForTests(TEST_PUBLIC_KEY_B64));
	}

	@Test
	void aMissingCompanionIsRejected(@TempDir Path dir) throws Exception {
		writeAllCompanions(dir, SHARES_HEX);
		Files.delete(dir.resolve(Integrity.COMPANION_FILES[4]));
		setLaunch(dir, NONCE, BIND, TOKEN);
		assertEquals(Integrity.Verdict.TAMPERED, Integrity.evaluateForTests(TEST_PUBLIC_KEY_B64));
	}

	@Test
	void enforcementTurnsFeaturesOffWithoutAGenuineLaunch() {
		// Enforcement is on: with no attestation (a copy run from another launcher) features must stand down.
		assertEquals(true, Integrity.ENFORCE);
		assertEquals(Integrity.Verdict.NO_LAUNCHER, Integrity.evaluateForTests(TEST_PUBLIC_KEY_B64));
		assertEquals(false, Integrity.active());
	}

	@Test
	void aGenuineLaunchKeepsFeaturesOn(@TempDir Path dir) throws Exception {
		writeAllCompanions(dir, SHARES_HEX);
		setLaunch(dir, NONCE, BIND, TOKEN);
		Integrity.setNowForTests(1L);
		assertEquals(Integrity.Verdict.GENUINE, Integrity.evaluateForTests(TEST_PUBLIC_KEY_B64));
		assertEquals(true, Integrity.active());
	}

	private void setLaunch(Path dir, String nonce, String bind, String token) {
		System.setProperty(Integrity.ENV_DIR, dir.toString());
		System.setProperty(Integrity.ENV_NONCE, nonce);
		System.setProperty(Integrity.ENV_BIND, bind);
		System.setProperty(Integrity.ENV_TOKEN, token);
	}

	private void writeAllCompanions(Path dir, String[] sharesHex) throws Exception {
		for (int i = 0; i < Integrity.COMPANION_FILES.length; i++) {
			writeCompanion(dir.resolve(Integrity.COMPANION_FILES[i]), Integrity.COMPANION_ENTRIES[i], unhex(sharesHex[i]));
		}
	}

	private void writeCompanion(Path jar, String entry, byte[] bytes) throws Exception {
		try (OutputStream out = Files.newOutputStream(jar); ZipOutputStream zip = new ZipOutputStream(out)) {
			zip.putNextEntry(new ZipEntry(entry));
			zip.write(bytes);
			zip.closeEntry();
		}
	}

	private static byte[] unhex(String hex) {
		byte[] out = new byte[hex.length() / 2];
		for (int i = 0; i < out.length; i++) {
			out[i] = (byte) Integer.parseInt(hex.substring(i * 2, i * 2 + 2), 16);
		}
		return out;
	}
}
