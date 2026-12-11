package com.tggclient.client.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** The credits page names every licence file TGGClient ships, and only those. */
class TGGCreditsTest {
	@Test
	void everyShippedLicenceIsCreditedExactlyOnce() throws Exception {
		java.net.URL folder = TGGCreditsTest.class.getClassLoader().getResource("META-INF/licenses");
		assertTrue(folder != null, "META-INF/licenses on the classpath");
		Set<String> shipped = new TreeSet<>();
		try (Stream<Path> files = Files.list(Path.of(folder.toURI()))) {
			files.forEach(f -> shipped.add(f.getFileName().toString()));
		}
		Set<String> credited = new TreeSet<>();
		for (TGGCredits.Section section : TGGCredits.SECTIONS) {
			for (TGGCredits.Entry entry : section.entries()) {
				if (entry.licenseFile() != null) {
					assertTrue(credited.add(entry.licenseFile()), "credited twice: " + entry.licenseFile());
				}
			}
		}
		assertEquals(shipped, credited);
	}

	@Test
	void theNoticeIsMojangsWording() {
		assertEquals("TGGClient is not an official Minecraft product. Not approved by or associated with Mojang or Microsoft.",
			TGGCredits.NOT_OFFICIAL);
	}
}
