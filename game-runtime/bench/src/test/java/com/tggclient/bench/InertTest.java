package com.tggclient.bench;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

/** Without -Dtggclientbench.out (as in this test JVM) the probe must do nothing at all. */
class InertTest {
	@Test
	void allocatesAndStartsNothingWhenTheOutputPathIsUnset() {
		assertNull(System.getProperty("tggclientbench.out"));
		assertFalse(TGGBench.ENABLED);
		assertNull(TGGBench.FRAMES);
		assertNull(TGGBench.SAMPLES);
		assertNull(TGGBench.GC);

		new TGGBench().onInitializeClient();
		boolean watchdogStarted = Thread.getAllStackTraces().keySet().stream()
			.anyMatch(thread -> thread.getName().startsWith("tggclientbench"));
		assertFalse(watchdogStarted);
	}
}
